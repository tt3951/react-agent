package com.tangtang.reactagent.app.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tangtang.reactagent.app.web.dto.ChatRequest;
import com.tangtang.reactagent.config.properties.ReactAgentProperties;
import com.tangtang.reactagent.core.agent.ChatService;
import com.tangtang.reactagent.core.event.SseEventEmitter;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 流式聊天入口。
 * <pre>
 * POST /api/chat/stream
 * Content-Type: application/json
 *
 * { "sessionId": "可选", "message": "...", "enableThinking": false }
 *
 * 响应：text/event-stream，事件类型见 {@link com.tangtang.reactagent.core.event.AgentEventType}
 * </pre>
 */
@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    /** 单次 SSE 流的超时时间，应略大于 LLM 单轮最长响应时间。 */
    private static final long SSE_TIMEOUT_MS = 5 * 60 * 1000L;

    private final ChatService chatService;
    private final ObjectMapper objectMapper;
    private final ReactAgentProperties properties;

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@Valid @RequestBody ChatRequest request, HttpServletResponse response) {
        // === 关键：杜绝任何中间层（Vite dev proxy / Nginx / Spring 自带 gzip）对 SSE 做缓冲 ===
        // 1) Cache-Control 阻止浏览器与 CDN 缓存
        // 2) X-Accel-Buffering=no 是 Nginx 约定头，禁止反向代理缓冲
        // 3) Content-Encoding=identity 显式声明无压缩，避免任何压缩中间件介入
        // 4) Connection=keep-alive 维持长连接
        response.setHeader("Cache-Control", "no-cache, no-store, no-transform, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("X-Accel-Buffering", "no");
        response.setHeader("Content-Encoding", "identity");
        response.setHeader("Connection", "keep-alive");

        boolean enableThinking = request.getEnableThinking() != null
                ? request.getEnableThinking()
                : properties.getQwen().getEnableThinking();

        SseEmitter emitter = chatService.newEmitter(SSE_TIMEOUT_MS);
        SseEventEmitter wrapped = new SseEventEmitter(emitter, objectMapper);

        log.info("[ChatController] /stream sid={} thinking={} msgLen={}",
                request.getSessionId(), enableThinking, request.getMessage().length());

        chatService.chatStream(request.getSessionId(),
                request.getMessage(),
                wrapped,
                enableThinking);
        return emitter;
    }
}
