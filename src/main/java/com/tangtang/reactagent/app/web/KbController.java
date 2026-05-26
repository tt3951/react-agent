package com.tangtang.reactagent.app.web;

import com.tangtang.reactagent.app.web.dto.ApiResponse;
import com.tangtang.reactagent.app.web.dto.KbDocumentVO;
import com.tangtang.reactagent.app.web.dto.PageVO;
import com.tangtang.reactagent.infra.rag.KnowledgeBaseService;
import com.tangtang.reactagent.infra.rag.entity.KbDocumentEntity;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * 知识库管理 REST 接口。
 * <pre>
 *  POST   /api/kb/documents         上传并入库
 *  GET    /api/kb/documents         分页列表
 *  GET    /api/kb/documents/{docId} 详情
 *  DELETE /api/kb/documents/{docId} 删除（Milvus 向量 + MySQL 元数据）
 * </pre>
 */
@Validated
@RestController
@RequestMapping("/api/kb/documents")
@RequiredArgsConstructor
public class KbController {

    private final KnowledgeBaseService knowledgeBaseService;

    @PostMapping
    public ApiResponse<KbDocumentVO> upload(@RequestPart("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return ApiResponse.error(400, "file is required");
        }
        KbDocumentEntity entity = knowledgeBaseService.ingest(file);
        return ApiResponse.ok(KbDocumentVO.from(entity));
    }

    @GetMapping
    public ApiResponse<PageVO<KbDocumentVO>> list(
            @RequestParam(defaultValue = "1") @Min(1) int pageNo,
            @RequestParam(defaultValue = "20") @Min(1) @Max(200) int pageSize) {
        return ApiResponse.ok(PageVO.of(
                knowledgeBaseService.listDocuments(pageNo, pageSize),
                KbDocumentVO::from));
    }

    @GetMapping("/{docId}")
    public ApiResponse<KbDocumentVO> detail(@PathVariable @NotBlank String docId) {
        KbDocumentEntity entity = knowledgeBaseService.getByDocId(docId);
        if (entity == null) {
            return ApiResponse.error(404, "document not found");
        }
        return ApiResponse.ok(KbDocumentVO.from(entity));
    }

    @DeleteMapping("/{docId}")
    public ApiResponse<Void> delete(@PathVariable @NotBlank String docId) {
        knowledgeBaseService.delete(docId);
        return ApiResponse.ok();
    }
}
