package com.tangtang.reactagent.config;

import com.tangtang.reactagent.config.properties.ReactAgentProperties;
import dev.langchain4j.web.search.WebSearchEngine;
import dev.langchain4j.web.search.tavily.TavilyWebSearchEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Tavily Web 搜索引擎配置。
 * 注册 {@link WebSearchEngine} Bean，供 {@code WebSearchTool} 使用。
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class TavilyConfig {

    private final ReactAgentProperties properties;

    @Bean
    public WebSearchEngine webSearchEngine() {
        ReactAgentProperties.Tavily tavily = properties.getTavily();
        // Tavily 服务端只接受小写枚举（ultra-fast / fast / basic / advanced），
        // 这里统一做归一化，避免配置写大写 / 混合大小写时报 400。
        String depth = tavily.getSearchDepth() == null ? "basic"
                : tavily.getSearchDepth().trim().toLowerCase();
        log.info("[TavilyConfig] init WebSearchEngine: baseUrl={}, depth={}, maxResults={}",
                tavily.getBaseUrl(), depth, tavily.getMaxResults());

        return TavilyWebSearchEngine.builder()
                .apiKey(tavily.getApiKey())
                .baseUrl(tavily.getBaseUrl())
                .searchDepth(depth)
                .includeAnswer(tavily.getIncludeAnswer())
                .timeout(Duration.ofSeconds(20))
                .build();
    }
}
