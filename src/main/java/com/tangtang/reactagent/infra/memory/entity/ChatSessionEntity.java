package com.tangtang.reactagent.infra.memory.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 聊天会话实体（即 ChatMemory 的 memoryId 维度）。
 */
@Data
@TableName("chat_session")
public class ChatSessionEntity {

    @TableId(type = IdType.INPUT)
    private String id;

    private String userId;

    private String title;

    @TableLogic
    private Integer deleted;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
