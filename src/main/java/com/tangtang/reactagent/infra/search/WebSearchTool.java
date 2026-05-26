package com.tangtang.reactagent.infra.search;

import com.tangtang.reactagent.config.properties.ReactAgentProperties;
import com.tangtang.reactagent.infra.search.model.WebHit;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.web.search.WebSearchEngine;
import dev.langchain4j.web.search.WebSearchOrganicResult;
import dev.langchain4j.web.search.WebSearchRequest;
import dev.langchain4j.web.search.WebSearchResults;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Web 搜索工具（基于 Tavily）。
 * <p>
 * 使用 LangChain4j 的 {@link Tool} 注解，{@code AiServices} 在装配 Agent 时
 * 会自动把它注册为可被 LLM function-call 调用的工具。
 * <p>
 * 返回 {@code List<WebHit>} 而非纯字符串，让 LangChain4j 自动用 Jackson
 * 序列化为 JSON 给 LLM；同时业务层（事件总线）能直接反序列化拿到结构化
 * 来源（url / title）推送到前端"数据来源"区域。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebSearchTool {

    private final WebSearchEngine webSearchEngine;
    private final ReactAgentProperties properties;

    @Tool("当用户询问实时信息、最新新闻、当前行情、或其它需要联网验证的事实性内容时使用。"
            + "该工具返回若干条 Web 搜索结果，每条包含标题、URL、摘要。")
    public List<WebHit> searchWeb(
            @P("搜索查询语句，使用清晰的关键词组合，避免整句问题") String query) {

        ReactAgentProperties.Tavily cfg = properties.getTavily();
        log.info("[WebSearchTool] query='{}', maxResults={}", query, cfg.getMaxResults());

        WebSearchRequest request = WebSearchRequest.builder()
                .searchTerms(query)
                .maxResults(cfg.getMaxResults())
                .build();

        WebSearchResults results;
        try {
            results = webSearchEngine.search(request);
        } catch (Exception e) {
            log.warn("[WebSearchTool] search failed: query='{}'", query, e);
            return Collections.emptyList();
        }

        if (results == null || results.results() == null) {
            return Collections.emptyList();
        }

        return results.results().stream().map(this::toHit).toList();
    }

    private WebHit toHit(WebSearchOrganicResult r) {
        URI uri = r.url();
        String snippet = r.snippet();
        if (snippet == null || snippet.isBlank()) {
            snippet = r.content();
        }
        Double score = extractScore(r.metadata());
        return new WebHit(
                r.title(),
                uri == null ? null : uri.toString(),
                snippet,
                score
        );
    }

    private static Double extractScore(Map<String, String> metadata) {
        if (metadata == null) return null;
        String s = metadata.get("score");
        if (s == null) return null;
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException ignore) {
            return null;
        }
    }
}
