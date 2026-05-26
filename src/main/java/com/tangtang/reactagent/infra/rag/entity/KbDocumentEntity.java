package com.tangtang.reactagent.infra.rag.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 知识库文档元数据（向量本身存储在 Milvus，通过 {@code doc_id} 关联）。
 */
@Data
@TableName("kb_document")
public class KbDocumentEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 文档唯一标识 UUID，同时作为 Milvus 中每个向量 metadata 的 docId */
    private String docId;

    private String fileName;

    private Long fileSize;

    private String mimeType;

    /** 切分生成的向量块数 */
    private Integer chunkCount;

    /** PROCESSING | READY | FAILED */
    private String status;

    private String errorMsg;

    @TableLogic
    @TableField(select = false)
    private Integer deleted;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public enum Status {
        PROCESSING, READY, FAILED
    }
}
