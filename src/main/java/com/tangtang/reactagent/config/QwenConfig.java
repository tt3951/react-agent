package com.tangtang.reactagent.config;

import com.tangtang.reactagent.config.properties.ReactAgentProperties;
import dev.langchain4j.community.model.dashscope.QwenChatModel;
import dev.langchain4j.community.model.dashscope.QwenChatRequestParameters;
import dev.langchain4j.community.model.dashscope.QwenEmbeddingModel;
import dev.langchain4j.community.model.dashscope.QwenStreamingChatModel;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.embedding.EmbeddingModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.List;

/**
 * 通义千问（DashScope）模型配置。
 * <p>
 * 由于官方目前未提供 langchain4j-community-dashscope-spring-boot-starter 的稳定版，
 * 这里手工注册四个核心 Bean：
 * <ul>
 *     <li>{@link StreamingChatModel} <b>streamingChatModelDefault</b> - 关闭深度思考</li>
 *     <li>{@link StreamingChatModel} <b>streamingChatModelThinking</b> - 开启深度思考</li>
 *     <li>{@link ChatModel}          - 非流式，用于生成会话标题等辅助任务</li>
 *     <li>{@link EmbeddingModel}     - 向量化，文档入库 + 用户 query 检索</li>
 * </ul>
 * <p>
 * 双例的目的：让 {@code AgentConfig} 能装配两个 {@code AgentService} bean，
 * 由 {@code ChatService} 按请求级 {@code enableThinking} 标志路由。这样既避免了
 * 每次请求重建模型的开销，也让两类用法的 Listener / 重试策略保持一致。
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(ReactAgentProperties.class)
public class QwenConfig {

    public static final String STREAMING_DEFAULT = "streamingChatModelDefault";
    public static final String STREAMING_THINKING = "streamingChatModelThinking";

    private final ReactAgentProperties properties;

    /**
     * 流式聊天模型（关闭深度思考），作为 {@link Primary} 默认注入目标。
     */
    @Bean(name = STREAMING_DEFAULT)
    @Primary
    public StreamingChatModel streamingChatModelDefault(List<ChatModelListener> listeners) {
        return buildStreamingModel(false, listeners);
    }

    /**
     * 流式聊天模型（开启深度思考）。
     */
    @Bean(name = STREAMING_THINKING)
    public StreamingChatModel streamingChatModelThinking(List<ChatModelListener> listeners) {
        return buildStreamingModel(true, listeners);
    }

    private StreamingChatModel buildStreamingModel(boolean enableThinking, List<ChatModelListener> listeners) {
        ReactAgentProperties.Qwen qwen = properties.getQwen();
        log.info("[QwenConfig] init StreamingChatModel: model={}, thinking={}, listeners={}",
                qwen.getChatModel(), enableThinking, listeners.size());

        QwenChatRequestParameters defaultParams = QwenChatRequestParameters.builder()
                .enableThinking(enableThinking)
                .build();

        return QwenStreamingChatModel.builder()
                .apiKey(qwen.getApiKey())
                .baseUrl(qwen.getBaseUrl())
                .modelName(qwen.getChatModel())
                .temperature(toFloat(qwen.getTemperature()))
                .topP(qwen.getTopP())
                .maxTokens(qwen.getMaxTokens())
                .listeners(listeners)
                .defaultRequestParameters(defaultParams)
                .build();
    }

    /**
     * 非流式聊天模型，用于生成会话标题、摘要等同步任务。
     */
    @Bean
    public ChatModel chatModel() {
        ReactAgentProperties.Qwen qwen = properties.getQwen();
        log.info("[QwenConfig] init ChatModel: model={}", qwen.getChatModel());

        return QwenChatModel.builder()
                .apiKey(qwen.getApiKey())
                .baseUrl(qwen.getBaseUrl())
                .modelName(qwen.getChatModel())
                .temperature(toFloat(qwen.getTemperature()))
                .topP(qwen.getTopP())
                .maxTokens(qwen.getMaxTokens())
                .build();
    }

    /**
     * 通义 Embedding 模型（text-embedding-v3，输出维度 1024）。
     */
    @Bean
    public EmbeddingModel embeddingModel() {
        ReactAgentProperties.Qwen qwen = properties.getQwen();
        log.info("[QwenConfig] init EmbeddingModel: model={}", qwen.getEmbeddingModel());

        return QwenEmbeddingModel.builder()
                .apiKey(qwen.getApiKey())
                .modelName(qwen.getEmbeddingModel())
                .build();
    }

    private static Float toFloat(Double d) {
        return d == null ? null : d.floatValue();
    }
}
