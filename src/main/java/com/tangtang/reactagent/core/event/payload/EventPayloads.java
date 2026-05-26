package com.tangtang.reactagent.core.event.payload;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

/**
 * SSE 事件 data 字段的强类型 payload 定义。
 * 全部定义为 record，与前端 TypeScript 接口对齐。
 */
public final class EventPayloads {

    public record Meta(String sessionId, String messageId, boolean enableThinking) {}

    /** 模型流式思考增量 */
    public record Thinking(String text) {}

    /** 工具调用事件：模型决定调用某工具的瞬间 */
    public record ToolCall(String id, String tool, String arguments) {}

    /**
     * 工具执行完毕：含工具产出的结构化 sources。
     * sources 字段直接放 JsonNode，避免上层做复杂泛型处理。
     */
    public record ToolResult(String id, String tool, JsonNode sources) {}

    /** 最终回答的流式 token 增量 */
    public record Token(String delta) {}

    /** 单个数据来源（统一 web / kb 两类） */
    public record Source(
            String type,        // "web" | "kb"
            String tool,        // 触发工具名（searchWeb / searchKnowledgeBase）
            String title,       // web 标题 或 kb 文件名
            String url,         // web url（kb 为 null）
            String snippet,     // 摘要 / chunk 内容
            String docId,       // kb 文档 id（web 为 null）
            Integer chunkIndex, // kb 块号（web 为 null）
            Double score
    ) {}

    /** 整个回答中所有引用来源汇总 */
    public record Sources(List<Source> items) {}

    /** 完成事件，含 token 用量等元信息 */
    public record Done(Long inputTokens, Long outputTokens, Long totalTokens) {}

    public record Error(String code, String message) {}

    private EventPayloads() {}
}
