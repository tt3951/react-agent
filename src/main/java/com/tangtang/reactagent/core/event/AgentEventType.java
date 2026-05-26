package com.tangtang.reactagent.core.event;

/**
 * Agent 事件类型枚举（与前端 SSE 事件名一一对应）。
 */
public enum AgentEventType {
    /** 会话元数据，每次流式响应开始时发一次（含 sessionId / messageId） */
    META("meta"),
    /** 模型深度思考（reasoning_content）增量 */
    THINKING("thinking"),
    /** 模型决定调用某工具（调用瞬间的事件） */
    TOOL_CALL("tool_call"),
    /** 工具执行完毕，含本工具产出的结构化 sources */
    TOOL_RESULT("tool_result"),
    /** 最终回答的流式 token 增量 */
    TOKEN("token"),
    /** 整个回答中所引用的所有来源汇总（展示在答案下方） */
    SOURCES("sources"),
    /** 整个流程完成 */
    DONE("done"),
    /** 发生错误 */
    ERROR("error");

    private final String wireName;

    AgentEventType(String wireName) {
        this.wireName = wireName;
    }

    public String wireName() {
        return wireName;
    }
}
