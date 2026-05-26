package com.tangtang.reactagent.app.web;

import com.tangtang.reactagent.app.web.dto.ApiResponse;
import com.tangtang.reactagent.app.web.dto.ChatMessageVO;
import com.tangtang.reactagent.app.web.dto.ChatSessionVO;
import com.tangtang.reactagent.app.web.dto.PageVO;
import com.tangtang.reactagent.app.web.dto.RenameSessionRequest;
import com.tangtang.reactagent.core.agent.SessionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 会话与历史消息管理 REST 接口。
 * <pre>
 * POST   /api/sessions                  创建空会话
 * GET    /api/sessions?pageNo&pageSize  分页列表（按 updated_at DESC）
 * PATCH  /api/sessions/{id}             重命名
 * DELETE /api/sessions/{id}             删除（同步清空消息）
 * GET    /api/sessions/{id}/messages    历史消息
 * </pre>
 */
@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;

    @PostMapping
    public ApiResponse<ChatSessionVO> create(@RequestBody(required = false) Map<String, String> body) {
        String title = body == null ? null : body.get("title");
        return ApiResponse.ok(sessionService.createSession(title));
    }

    @GetMapping
    public ApiResponse<PageVO<ChatSessionVO>> list(
            @RequestParam(defaultValue = "1") int pageNo,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(sessionService.listSessions(pageNo, pageSize));
    }

    @PatchMapping("/{sessionId}")
    public ApiResponse<ChatSessionVO> rename(@PathVariable String sessionId,
                                             @Valid @RequestBody RenameSessionRequest req) {
        return ApiResponse.ok(sessionService.renameSession(sessionId, req.getTitle()));
    }

    @DeleteMapping("/{sessionId}")
    public ApiResponse<Void> delete(@PathVariable String sessionId) {
        sessionService.deleteSession(sessionId);
        return ApiResponse.ok(null);
    }

    @GetMapping("/{sessionId}/messages")
    public ApiResponse<List<ChatMessageVO>> messages(@PathVariable String sessionId) {
        return ApiResponse.ok(sessionService.listMessages(sessionId));
    }
}
