package com.tangtang.reactagent.config.properties;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * react-agent.* 全局配置。
 * <p>
 * 命名空间隔离自定义业务配置，避免与 langchain4j.* / spring.* 冲突。
 */
@Data
@Validated
@ConfigurationProperties(prefix = "react-agent")
public class ReactAgentProperties {

    private final Qwen qwen = new Qwen();
    private final Tavily tavily = new Tavily();
    private final Rag rag = new Rag();
    private final Memory memory = new Memory();
    private final Agent agent = new Agent();

    @Data
    public static class Qwen {
        @NotBlank(message = "通义千问 API Key 必须配置（环境变量 DASHSCOPE_API_KEY）")
        private String apiKey;
        private String baseUrl = "https://dashscope.aliyuncs.com/api/v1";
        private String chatModel = "qwen-plus";
        private String embeddingModel = "text-embedding-v3";
        private Double temperature = 0.3;
        private Double topP = 0.8;
        private Integer maxTokens = 2048;
        /** 是否启用 qwen 深度思考（reasoning）。默认 false，前端可按会话级开关覆盖。 */
        private Boolean enableThinking = Boolean.FALSE;
    }

    @Data
    public static class Tavily {
        @NotBlank(message = "Tavily API Key 必须配置（环境变量 TAVILY_API_KEY）")
        private String apiKey;
        private String baseUrl = "https://api.tavily.com";
        private Integer maxResults = 5;
        /** Tavily 搜索深度：ultra-fast | fast | basic | advanced（必须小写） */
        private String searchDepth = "advanced";
        private Boolean includeAnswer = Boolean.FALSE;
    }

    @Data
    public static class Rag {
        private Integer maxResults = 5;
        private Double minScore = 0.6;
        private Integer chunkSize = 500;
        private Integer chunkOverlap = 50;
    }

    @Data
    public static class Memory {
        private Integer maxMessages = 20;
    }

    @Data
    public static class Agent {
        private Integer maxToolExecutionRetries = 1;
        private String systemMessage;
    }
}
