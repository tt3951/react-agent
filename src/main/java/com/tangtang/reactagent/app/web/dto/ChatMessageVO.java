package com.tangtang.reactagent.app.web.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 历史消息（前端会话回放用）。
 * <p>
 * role 与前端 UI 对齐为 4 类：
 * <ul>
 *     <li>{@code user}：用户消息</li>
 *     <li>{@code assistant}：助手消息（来自 AiMessage 的文本部分）</li>
 *     <li>{@code system}：系统消息</li>
 *     <li>{@code tool}：工具执行结果（content 即 JSON 字符串，前端可折叠展示）</li>
 * </ul>
 */
@Data
@Builder
public class ChatMessageVO {
    private Long id;
    private Integer seq;
    private String role;
    private String content;
    /** 仅 role=tool 时有值 */
    private String toolName;
    private LocalDateTime createdAt;
}
