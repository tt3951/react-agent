package com.tangtang.reactagent.infra.memory.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 聊天消息实体。
 * <p>
 * {@code content} 列存 LangChain4j 的 {@code ChatMessageSerializer} 序列化结果，
 * 反序列化时一行还原为一个 {@code dev.langchain4j.data.message.ChatMessage}。
 * <p>
 * {@code seq} 在每次会话内单调递增，配合 {@code (session_id, seq)} 索引实现按时间稳定排序。
 */
@Data
@TableName("chat_message")
public class ChatMessageEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String sessionId;

    private Integer seq;

    /** 消息角色：system / user / ai / tool_execution_result / custom */
    private String role;

    /** LangChain4j ChatMessage 序列化 JSON */
    private String content;

    private LocalDateTime createdAt;
}
