package com.tangtang.reactagent.core.agent;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tangtang.reactagent.config.AgentConfig;
import com.tangtang.reactagent.core.event.AgentEventType;
import com.tangtang.reactagent.core.event.SseEventEmitter;
import com.tangtang.reactagent.core.event.payload.EventPayloads;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.tool.ToolExecution;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;


/**
 * 聊天编排服务。
 * <p>
 * 把 {@link AgentService} 的 {@link TokenStream} 上各类回调
 * 翻译成统一的 {@link AgentEventType} SSE 事件并推送到前端：
 * <ul>
 *     <li>{@code thinking}     → 模型流式深度思考增量</li>
 *     <li>{@code tool_call}    → 模型决定调工具的瞬间</li>
 *     <li>{@code tool_result}  → 工具执行完毕（含结构化 sources）</li>
 *     <li>{@code token}        → 最终回答 token 流</li>
 *     <li>{@code sources}      → 整轮回答的全部来源汇总</li>
 *     <li>{@code done / error} → 终止信号</li>
 * </ul>
 */
@Slf4j
@Service
public class ChatService {

    /** 工具名常量，与 {@code WebSearchTool / RagTool} @Tool 方法名保持一致。 */
    private static final String TOOL_WEB = "searchWeb";
    private static final String TOOL_KB = "searchKnowledgeBase";

    private final AgentService agentDefault;
    private final AgentService agentThinking;
    private final ObjectMapper objectMapper;
    private final SessionService sessionService;

    public ChatService(@Qualifier(AgentConfig.AGENT_DEFAULT) AgentService agentDefault,
                       @Qualifier(AgentConfig.AGENT_THINKING) AgentService agentThinking,
                       ObjectMapper objectMapper,
                       SessionService sessionService) {
        this.agentDefault = agentDefault;
        this.agentThinking = agentThinking;
        this.objectMapper = objectMapper;
        this.sessionService = sessionService;
    }

    /**
     * 发起一次流式对话。
     *
     * @param sessionId      会话 ID（空则自动生成）
     * @param userMessage    用户消息
     * @param emitter        已绑定到 HTTP 响应的 SSE 事件发射器
     * @param enableThinking 本轮是否启用深度思考（仅作为 meta 元信息回传，
     *                       真正生效需要后续在 QwenConfig 中按请求重建模型，P4 阶段先记录）
     */
    public void chatStream(String sessionId,
                           String userMessage,
                           SseEventEmitter emitter,
                           boolean enableThinking) {

        final String sid = sessionService.ensureSession(sessionId, userMessage);
        final String messageId = UUID.randomUUID().toString();

        emitter.send(AgentEventType.META,
                new EventPayloads.Meta(sid, messageId, enableThinking));

        // 一次回答中累积的所有 source（多轮工具调用都会汇入）
        final List<EventPayloads.Source> aggregated = new CopyOnWriteArrayList<>();

        AgentService agent = enableThinking ? agentThinking : agentDefault;
        try {
            TokenStream stream = agent.chat(sid, userMessage);

            stream
                    .onPartialThinking(pt ->
                            emitter.send(AgentEventType.THINKING,
                                    new EventPayloads.Thinking(pt.text())))

                    .beforeToolExecution(beforeExec -> {
                        ToolExecutionRequest req = beforeExec.request();
                        emitter.send(AgentEventType.TOOL_CALL,
                                new EventPayloads.ToolCall(req.id(), req.name(), req.arguments()));
                    })

                    .onToolExecuted(exec -> handleToolExecuted(exec, emitter, aggregated))

                    .onPartialResponse(token ->
                            emitter.send(AgentEventType.TOKEN, new EventPayloads.Token(token)))

                    .onCompleteResponse(complete ->
                            handleComplete(complete, emitter, aggregated))

                    .onError(error -> handleError(error, emitter))

                    .start();

        } catch (Exception e) {
            log.error("[ChatService] start TokenStream failed: sid={}", sid, e);
            handleError(e, emitter);
        }
    }

    /** 用户主动中断（关闭浏览器/取消请求）时由 SseEmitter 回调本方法。 */
    public SseEmitter newEmitter(long timeoutMs) {
        SseEmitter emitter = new SseEmitter(timeoutMs);
        emitter.onTimeout(() -> log.debug("[SSE] timeout"));
        emitter.onCompletion(() -> log.debug("[SSE] completed"));
        emitter.onError(t -> log.debug("[SSE] error: {}", t.getMessage()));
        return emitter;
    }

    // ---------------------------------------------------------------------
    // 内部 handler
    // ---------------------------------------------------------------------

    private void handleToolExecuted(ToolExecution exec,
                                    SseEventEmitter emitter,
                                    List<EventPayloads.Source> aggregated) {
        ToolExecutionRequest req = exec.request();
        String toolName = req.name();
        String resultText = exec.result();

        JsonNode rawSources;
        try {
            rawSources = (resultText == null || resultText.isBlank())
                    ? objectMapper.createArrayNode()
                    : objectMapper.readTree(resultText);
        } catch (Exception e) {
            log.warn("[ChatService] parse tool result failed: tool={}", toolName, e);
            rawSources = objectMapper.createArrayNode();
        }

        emitter.send(AgentEventType.TOOL_RESULT,
                new EventPayloads.ToolResult(req.id(), toolName, rawSources));

        if (rawSources.isArray()) {
            for (JsonNode node : rawSources) {
                EventPayloads.Source s = mapToSource(toolName, node);
                if (s != null) {
                    aggregated.add(s);
                }
            }
        }
    }

    private EventPayloads.Source mapToSource(String toolName, JsonNode node) {
        if (node == null || node.isNull()) return null;
        return switch (toolName) {
            case TOOL_WEB -> new EventPayloads.Source(
                    "web", toolName,
                    text(node, "title"),
                    text(node, "url"),
                    text(node, "snippet"),
                    null, null,
                    asDouble(node.get("score"))
            );
            case TOOL_KB -> new EventPayloads.Source(
                    "kb", toolName,
                    text(node, "fileName"),
                    null,
                    text(node, "content"),
                    text(node, "docId"),
                    asInteger(node.get("chunkIndex")),
                    asDouble(node.get("score"))
            );
            default -> null;
        };
    }

    private void handleComplete(ChatResponse complete,
                                SseEventEmitter emitter,
                                List<EventPayloads.Source> aggregated) {
        // 去重：同 type + url(或 docId+chunkIndex)
        List<EventPayloads.Source> deduped = dedup(aggregated);
        emitter.send(AgentEventType.SOURCES, new EventPayloads.Sources(deduped));

        TokenUsage usage = complete == null ? null : complete.tokenUsage();
        emitter.send(AgentEventType.DONE,
                new EventPayloads.Done(
                        usage == null ? null : longOrNull(usage.inputTokenCount()),
                        usage == null ? null : longOrNull(usage.outputTokenCount()),
                        usage == null ? null : longOrNull(usage.totalTokenCount())
                ));
        emitter.complete();
    }

    private void handleError(Throwable error, SseEventEmitter emitter) {
        log.warn("[ChatService] agent error", error);
        emitter.send(AgentEventType.ERROR,
                new EventPayloads.Error("AGENT_ERROR",
                        error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage()));
        emitter.complete();
    }

    private static List<EventPayloads.Source> dedup(List<EventPayloads.Source> sources) {
        List<EventPayloads.Source> out = new ArrayList<>();
        for (EventPayloads.Source s : sources) {
            String key = s.type() + "|" + (s.url() != null ? s.url()
                    : (s.docId() == null ? "" : s.docId()) + "#" + s.chunkIndex());
            boolean dup = out.stream().anyMatch(o -> {
                String k = o.type() + "|" + (o.url() != null ? o.url()
                        : (o.docId() == null ? "" : o.docId()) + "#" + o.chunkIndex());
                return k.equals(key);
            });
            if (!dup) {
                out.add(s);
            }
        }
        return out;
    }

    private static String text(JsonNode node, String field) {
        if (node == null) return null;
        JsonNode v = node.get(field);
        return (v == null || v.isNull()) ? null : v.asText();
    }

    private static Double asDouble(JsonNode n) {
        return (n == null || n.isNull()) ? null : n.asDouble();
    }

    private static Integer asInteger(JsonNode n) {
        return (n == null || n.isNull()) ? null : n.asInt();
    }

    private static Long longOrNull(Integer i) {
        return i == null ? null : i.longValue();
    }
}
