-- ============================================================
-- React Agent 初始库表结构
-- ============================================================

CREATE DATABASE IF NOT EXISTS react_agent
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE react_agent;

-- ------------------------------------------------------------
-- 会话表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS chat_session (
    id           VARCHAR(64)   NOT NULL COMMENT '会话ID（即 ChatMemory 的 memoryId）',
    user_id      VARCHAR(64)   DEFAULT NULL COMMENT '用户ID（预留多用户）',
    title        VARCHAR(255)  DEFAULT NULL COMMENT '会话标题（首条用户消息截取）',
    deleted      TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除：0=正常 1=已删',
    created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_user (user_id),
    KEY idx_updated (updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天会话';

-- ------------------------------------------------------------
-- 消息表（直接存 LangChain4j 序列化后的 ChatMessage JSON）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS chat_message (
    id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    session_id   VARCHAR(64)   NOT NULL COMMENT '会话ID',
    seq          INT           NOT NULL COMMENT '会话内顺序（自增）',
    role         VARCHAR(32)   NOT NULL COMMENT 'system | user | assistant | tool | custom',
    content      MEDIUMTEXT    NOT NULL COMMENT 'LangChain4j ChatMessage 序列化 JSON',
    created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_session_seq (session_id, seq),
    KEY idx_session_created (session_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='聊天消息';

-- ------------------------------------------------------------
-- 知识库文档元数据表（向量本身存在 Milvus）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS kb_document (
    id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    doc_id       VARCHAR(64)   NOT NULL COMMENT '文档唯一标识（UUID）',
    file_name    VARCHAR(512)  NOT NULL COMMENT '原始文件名',
    file_size    BIGINT        NOT NULL DEFAULT 0 COMMENT '文件字节数',
    mime_type    VARCHAR(128)  DEFAULT NULL,
    chunk_count  INT           NOT NULL DEFAULT 0 COMMENT '切分块数',
    status       VARCHAR(16)   NOT NULL DEFAULT 'PROCESSING' COMMENT 'PROCESSING | READY | FAILED',
    error_msg    TEXT          DEFAULT NULL COMMENT '失败原因',
    deleted      TINYINT(1)    NOT NULL DEFAULT 0,
    created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_doc_id (doc_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库文档元数据';
