package com.tangtang.reactagent.app.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 聊天流式请求体。
 */
@Data
public class ChatRequest {

    /** 会话 ID（即 ChatMemory 的 memoryId）。前端首条对话可不传，由后端生成并通过 meta 事件回传。 */
    private String sessionId;

    @NotBlank(message = "消息不能为空")
    @Size(max = 8000, message = "单条消息长度不能超过 8000 字符")
    private String message;

    /** 本次是否启用 qwen 深度思考（覆盖配置默认值），可空。 */
    private Boolean enableThinking;
}
