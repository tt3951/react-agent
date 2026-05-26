package com.tangtang.reactagent.app.web.dto;

import com.tangtang.reactagent.infra.rag.entity.KbDocumentEntity;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识库文档视图对象（对外暴露，屏蔽内部字段）。
 */
@Data
public class KbDocumentVO {
    private String docId;
    private String fileName;
    private Long fileSize;
    private String mimeType;
    private Integer chunkCount;
    private String status;
    private String errorMsg;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static KbDocumentVO from(KbDocumentEntity e) {
        KbDocumentVO vo = new KbDocumentVO();
        vo.setDocId(e.getDocId());
        vo.setFileName(e.getFileName());
        vo.setFileSize(e.getFileSize());
        vo.setMimeType(e.getMimeType());
        vo.setChunkCount(e.getChunkCount());
        vo.setStatus(e.getStatus());
        vo.setErrorMsg(e.getErrorMsg());
        vo.setCreatedAt(e.getCreatedAt());
        vo.setUpdatedAt(e.getUpdatedAt());
        return vo;
    }
}
