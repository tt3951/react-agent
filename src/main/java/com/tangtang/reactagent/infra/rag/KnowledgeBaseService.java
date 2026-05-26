package com.tangtang.reactagent.infra.rag;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tangtang.reactagent.config.properties.ReactAgentProperties;
import com.tangtang.reactagent.infra.rag.entity.KbDocumentEntity;
import com.tangtang.reactagent.infra.rag.entity.KbDocumentEntity.Status;
import com.tangtang.reactagent.infra.rag.mapper.KbDocumentMapper;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentParser;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.filter.MetadataFilterBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 知识库核心服务：上传 → 解析 → 切分 → 向量化 → 入 Milvus + 元数据入 MySQL。
 * <p>
 * Milvus 的每个向量 metadata 中保留 {@code docId / fileName / chunkIndex}，
 * 以便：
 * <ul>
 *     <li>检索时回显来源文件名与块号（前端"数据来源"展示）</li>
 *     <li>删除文档时按 docId 批量清理向量</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeBaseService {

    /** Milvus 向量 metadata 约定的 key */
    public static final String META_DOC_ID = "docId";
    public static final String META_FILE_NAME = "fileName";
    public static final String META_CHUNK_INDEX = "chunkIndex";

    private final KbDocumentMapper documentMapper;
    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;
    private final ReactAgentProperties properties;

    /**
     * 上传并处理一个文档：同步完成解析 + 向量化 + 入库。
     * <p>
     * 设计说明：
     * 1. 先落 MySQL 占位记录（PROCESSING），防止请求中断后元数据丢失；
     * 2. 所有步骤失败，状态回写 FAILED 并记录 errorMsg（非事务回滚，方便排查）；
     * 3. 同步模式便于前端 loading，文件过大可后续改为异步任务。
     */
    public KbDocumentEntity ingest(MultipartFile file) {
        String docId = UUID.randomUUID().toString();
        String fileName = file.getOriginalFilename() == null ? docId : file.getOriginalFilename();
        long fileSize = file.getSize();

        KbDocumentEntity entity = new KbDocumentEntity();
        entity.setDocId(docId);
        entity.setFileName(fileName);
        entity.setFileSize(fileSize);
        entity.setMimeType(file.getContentType());
        entity.setChunkCount(0);
        entity.setStatus(Status.PROCESSING.name());
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        documentMapper.insert(entity);

        try {
            int chunkCount = parseAndStore(docId, fileName, file);
            entity.setChunkCount(chunkCount);
            entity.setStatus(Status.READY.name());
            entity.setUpdatedAt(LocalDateTime.now());
            documentMapper.updateById(entity);
            log.info("[KB] ingest OK: docId={}, file={}, chunks={}", docId, fileName, chunkCount);
            return entity;
        } catch (Exception e) {
            log.error("[KB] ingest FAILED: docId={}, file={}", docId, fileName, e);
            entity.setStatus(Status.FAILED.name());
            entity.setErrorMsg(truncate(e.getMessage(), 500));
            entity.setUpdatedAt(LocalDateTime.now());
            documentMapper.updateById(entity);
            throw new IllegalStateException("文档处理失败: " + e.getMessage(), e);
        }
    }

    /**
     * 解析 + 切分 + 向量化 + 入 Milvus。
     *
     * @return 实际产生并入库的切片数量
     */
    private int parseAndStore(String docId, String fileName, MultipartFile file) throws IOException {
        DocumentParser parser = new ApacheTikaDocumentParser();
        Document document;
        try (InputStream in = file.getInputStream()) {
            document = parser.parse(in);
        }

        Map<String, Object> baseMeta = new HashMap<>();
        baseMeta.put(META_DOC_ID, docId);
        baseMeta.put(META_FILE_NAME, fileName);
        document.metadata().putAll(baseMeta);

        ReactAgentProperties.Rag rag = properties.getRag();
        DocumentSplitter splitter = DocumentSplitters.recursive(rag.getChunkSize(), rag.getChunkOverlap());
        List<TextSegment> segments = splitter.split(document);

        if (segments.isEmpty()) {
            log.warn("[KB] document produced no segments: docId={}", docId);
            return 0;
        }

        for (int i = 0; i < segments.size(); i++) {
            TextSegment original = segments.get(i);
            Metadata meta = original.metadata();
            meta.put(META_DOC_ID, docId);
            meta.put(META_FILE_NAME, fileName);
            meta.put(META_CHUNK_INDEX, i);
            segments.set(i, TextSegment.from(original.text(), meta));
        }

        Response<List<Embedding>> embeddings = embeddingModel.embedAll(segments);
        embeddingStore.addAll(embeddings.content(), segments);
        return segments.size();
    }

    /**
     * 按 docId 删除：Milvus 按 metadata 过滤批量删 + MySQL 逻辑删除。
     */
    @Transactional
    public void delete(String docId) {
        KbDocumentEntity entity = documentMapper.selectOne(
                new LambdaQueryWrapper<KbDocumentEntity>()
                        .eq(KbDocumentEntity::getDocId, docId));
        if (entity == null) {
            return;
        }
        try {
            embeddingStore.removeAll(
                    MetadataFilterBuilder.metadataKey(META_DOC_ID).isEqualTo(docId));
        } catch (Exception e) {
            log.warn("[KB] removeAll from Milvus failed (will still delete metadata): docId={}", docId, e);
        }
        documentMapper.deleteById(entity.getId());
    }

    /** 分页查询文档列表（按创建时间倒序） */
    public Page<KbDocumentEntity> listDocuments(int pageNo, int pageSize) {
        Page<KbDocumentEntity> page = new Page<>(pageNo, pageSize);
        LambdaQueryWrapper<KbDocumentEntity> qw = new LambdaQueryWrapper<KbDocumentEntity>()
                .orderByDesc(KbDocumentEntity::getCreatedAt);
        return documentMapper.selectPage(page, qw);
    }

    public KbDocumentEntity getByDocId(String docId) {
        return documentMapper.selectOne(
                new LambdaQueryWrapper<KbDocumentEntity>()
                        .eq(KbDocumentEntity::getDocId, docId));
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}
