package com.tangtang.reactagent.infra.rag;

import com.tangtang.reactagent.config.properties.ReactAgentProperties;
import com.tangtang.reactagent.infra.rag.model.KbHit;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.EmbeddingStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

import static com.tangtang.reactagent.infra.rag.KnowledgeBaseService.META_CHUNK_INDEX;
import static com.tangtang.reactagent.infra.rag.KnowledgeBaseService.META_DOC_ID;
import static com.tangtang.reactagent.infra.rag.KnowledgeBaseService.META_FILE_NAME;

/**
 * 知识库检索工具（RAG）。
 * <p>
 * Agent 通过 function-call 调用本工具时：
 * <ol>
 *     <li>用 Qwen Embedding 把用户 query 向量化；</li>
 *     <li>在 Milvus 中执行 ANN 检索，按 minScore 与 maxResults 过滤；</li>
 *     <li>返回带源文档元数据的 {@link KbHit} 列表，便于前端展示来源。</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RagTool {

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;
    private final ReactAgentProperties properties;

    @Tool("当用户询问公司内部资料、产品文档、历史项目记录等知识库相关内容时使用。"
            + "该工具基于向量相似度从本地知识库检索最相关的文档片段。")
    public List<KbHit> searchKnowledgeBase(
            @P("用户的问题或检索关键词，建议保留完整语义而非仅关键字") String query) {

        ReactAgentProperties.Rag rag = properties.getRag();
        log.info("[RagTool] query='{}', maxResults={}, minScore={}", query, rag.getMaxResults(), rag.getMinScore());

        Embedding queryEmbedding;
        try {
            queryEmbedding = embeddingModel.embed(query).content();
        } catch (Exception e) {
            log.warn("[RagTool] embed query failed: '{}'", query, e);
            return Collections.emptyList();
        }

        EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(rag.getMaxResults())
                .minScore(rag.getMinScore())
                .build();

        EmbeddingSearchResult<TextSegment> result;
        try {
            result = embeddingStore.search(request);
        } catch (Exception e) {
            log.warn("[RagTool] embedding store search failed", e);
            return Collections.emptyList();
        }

        if (result == null || result.matches() == null) {
            return Collections.emptyList();
        }

        return result.matches().stream().map(this::toHit).toList();
    }

    private KbHit toHit(EmbeddingMatch<TextSegment> match) {
        TextSegment seg = match.embedded();
        String content = seg == null ? null : seg.text();
        String docId = null;
        String fileName = null;
        Integer chunkIndex = null;

        if (seg != null && seg.metadata() != null) {
            docId = seg.metadata().getString(META_DOC_ID);
            fileName = seg.metadata().getString(META_FILE_NAME);
            Integer idx = seg.metadata().getInteger(META_CHUNK_INDEX);
            chunkIndex = idx;
        }
        return new KbHit(content, docId, fileName, chunkIndex, match.score());
    }
}
