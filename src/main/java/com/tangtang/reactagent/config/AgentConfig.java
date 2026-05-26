package com.tangtang.reactagent.config;

import com.tangtang.reactagent.config.properties.ReactAgentProperties;
import com.tangtang.reactagent.core.agent.AgentService;
import com.tangtang.reactagent.infra.rag.RagTool;
import com.tangtang.reactagent.infra.search.WebSearchTool;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import dev.langchain4j.store.memory.chat.InMemoryChatMemoryStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * Agent 装配。
 * <ul>
 *     <li>把 {@link WebSearchTool} 与 {@link RagTool} 注册为 LLM 可调用工具</li>
 *     <li>挂载会话级 {@link MessageWindowChatMemory}（窗口大小由配置控制）</li>
 *     <li>动态注入 systemMessage（来自配置文件，便于运维改 prompt 不发版）</li>
 * </ul>
 * <p>
 * P5 阶段会把 {@link InMemoryChatMemoryStore} 替换为 MySQL 持久化实现，
 * 这里通过暴露 {@link ChatMemoryStore} Bean 让覆盖更平滑。
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class AgentConfig {

    public static final String AGENT_DEFAULT = "agentServiceDefault";
    public static final String AGENT_THINKING = "agentServiceThinking";

    private final ReactAgentProperties properties;

    /**
     * 默认 ChatMemoryStore（内存版），P5 引入持久化实现后会被 @Primary Bean 覆盖。
     */
    @Bean
    @org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
    public ChatMemoryStore chatMemoryStore() {
        log.info("[AgentConfig] using InMemoryChatMemoryStore (P5 will replace with MySQL)");
        return new InMemoryChatMemoryStore();
    }

    @Bean
    public ChatMemoryProvider chatMemoryProvider(ChatMemoryStore chatMemoryStore) {
        int maxMessages = properties.getMemory().getMaxMessages();
        return memoryId -> MessageWindowChatMemory.builder()
                .id(memoryId)
                .maxMessages(maxMessages)
                .chatMemoryStore(chatMemoryStore)
                .build();
    }

    @Bean(name = AGENT_DEFAULT)
    @Primary
    public AgentService agentServiceDefault(
            @Qualifier(QwenConfig.STREAMING_DEFAULT) StreamingChatModel model,
            ChatMemoryProvider chatMemoryProvider,
            WebSearchTool webSearchTool,
            RagTool ragTool) {
        return buildAgent(model, chatMemoryProvider, webSearchTool, ragTool, false);
    }

    @Bean(name = AGENT_THINKING)
    public AgentService agentServiceThinking(
            @Qualifier(QwenConfig.STREAMING_THINKING) StreamingChatModel model,
            ChatMemoryProvider chatMemoryProvider,
            WebSearchTool webSearchTool,
            RagTool ragTool) {
        return buildAgent(model, chatMemoryProvider, webSearchTool, ragTool, true);
    }

    private AgentService buildAgent(StreamingChatModel model,
                                    ChatMemoryProvider chatMemoryProvider,
                                    WebSearchTool webSearchTool,
                                    RagTool ragTool,
                                    boolean thinking) {
        String systemMessage = properties.getAgent().getSystemMessage();
        log.info("[AgentConfig] build AgentService thinking={}, tools=[webSearchTool, ragTool]",
                thinking);

        return AiServices.builder(AgentService.class)
                .streamingChatModel(model)
                .chatMemoryProvider(chatMemoryProvider)
                .systemMessageProvider(memoryId -> systemMessage)
                .tools(webSearchTool, ragTool)
                .maxSequentialToolsInvocations(8)
                .build();
    }
}
