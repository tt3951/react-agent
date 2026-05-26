package com.tangtang.reactagent.core.agent;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.UserMessage;

/**
 * Agent 接口。LangChain4j 的 {@code AiServices} 会在装配时根据本接口生成代理实现，
 * 自动完成「调模型 → 解析 tool_call → 执行工具 → 回灌结果 → 流式产出 token」全流程。
 * <p>
 * 返回 {@link TokenStream} 表明启用流式（必须配合 {@code StreamingChatModel}）。
 * <p>
 * 系统提示词通过 {@code AiServices.systemMessageProvider(...)} 动态提供，
 * 便于按 memoryId 或环境变量灵活定制（详见 {@code AgentConfig}）。
 */
public interface AgentService {

    TokenStream chat(@MemoryId String memoryId, @UserMessage String userMessage);
}
