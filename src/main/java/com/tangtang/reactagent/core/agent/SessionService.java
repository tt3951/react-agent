package com.tangtang.reactagent.core.agent;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.tangtang.reactagent.app.web.dto.ChatMessageVO;
import com.tangtang.reactagent.app.web.dto.ChatSessionVO;
import com.tangtang.reactagent.app.web.dto.PageVO;
import com.tangtang.reactagent.infra.memory.MysqlChatMemoryStore;
import com.tangtang.reactagent.infra.memory.entity.ChatMessageEntity;
import com.tangtang.reactagent.infra.memory.entity.ChatSessionEntity;
import com.tangtang.reactagent.infra.memory.mapper.ChatMessageMapper;
import com.tangtang.reactagent.infra.memory.mapper.ChatSessionMapper;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * 会话生命周期与历史回放服务。
 * <ul>
 *   <li>{@link #ensureSession(String, String)}：流式对话发起前确保 chat_session 行存在，
 *       首条用户消息会被截取为标题。</li>
 *   <li>{@link #createSession(String)}：显式创建空会话（前端"新建对话"按钮）。</li>
 *   <li>{@link #listSessions(int, int)} / {@link #renameSession} / {@link #deleteSession}：标准 CRUD。</li>
 *   <li>{@link #listMessages(String)}：把 LangChain4j 序列化的 ChatMessage JSON 还原成
 *       前端友好的 {@link ChatMessageVO}。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SessionService {

    private static final int TITLE_MAX_LEN = 30;

    private final ChatSessionMapper sessionMapper;
    private final ChatMessageMapper messageMapper;
    private final MysqlChatMemoryStore memoryStore;

    /**
     * 发起对话前调用：会话不存在则创建并以首条 user message 截取作为标题。
     * 已存在则刷新 updated_at（让它在前端列表自然置顶）。
     *
     * @return 真正使用的 sessionId（若入参为空则返回新生成的 UUID）
     */
    @Transactional
    public String ensureSession(String sessionId, String firstUserMessage) {
        String sid = (sessionId == null || sessionId.isBlank())
                ? UUID.randomUUID().toString()
                : sessionId;

        ChatSessionEntity entity = sessionMapper.selectById(sid);
        if (entity == null) {
            entity = new ChatSessionEntity();
            entity.setId(sid);
            entity.setTitle(buildTitle(firstUserMessage));
            entity.setDeleted(0);
            sessionMapper.insert(entity);
            log.info("[SessionService] new session created: sid={}, title={}", sid, entity.getTitle());
        } else {
            entity.setUpdatedAt(LocalDateTime.now());
            sessionMapper.updateById(entity);
        }
        return sid;
    }

    @Transactional
    public ChatSessionVO createSession(String title) {
        String sid = UUID.randomUUID().toString();
        ChatSessionEntity entity = new ChatSessionEntity();
        entity.setId(sid);
        entity.setTitle(title == null || title.isBlank() ? "新会话" : title.trim());
        entity.setDeleted(0);
        sessionMapper.insert(entity);
        ChatSessionEntity saved = sessionMapper.selectById(sid);
        return toVO(saved);
    }

    public PageVO<ChatSessionVO> listSessions(int pageNo, int pageSize) {
        Page<ChatSessionEntity> page = Page.of(Math.max(1, pageNo), Math.min(100, Math.max(1, pageSize)));
        IPage<ChatSessionEntity> result = sessionMapper.selectPage(page,
                new LambdaQueryWrapper<ChatSessionEntity>()
                        .orderByDesc(ChatSessionEntity::getUpdatedAt));

        return new PageVO<>(
                result.getTotal(),
                result.getCurrent(),
                result.getSize(),
                result.getRecords().stream().map(this::toVO).toList()
        );
    }

    @Transactional
    public ChatSessionVO renameSession(String sessionId, String title) {
        ChatSessionEntity entity = sessionMapper.selectById(sessionId);
        if (entity == null) {
            throw new IllegalArgumentException("会话不存在: " + sessionId);
        }
        entity.setTitle(title.trim());
        sessionMapper.updateById(entity);
        return toVO(sessionMapper.selectById(sessionId));
    }

    /**
     * 删除会话：逻辑删 chat_session，物理清空 chat_message。
     * <p>
     * 物理清消息表是为了保证 ChatMemoryStore 下次同 sid 不会读到脏数据
     * （万一 sid 复用），且消息表的总行数不会因废弃会话无限膨胀。
     */
    @Transactional
    public void deleteSession(String sessionId) {
        sessionMapper.deleteById(sessionId);
        memoryStore.deleteMessages(sessionId);
        log.info("[SessionService] deleted session: sid={}", sessionId);
    }

    public List<ChatMessageVO> listMessages(String sessionId) {
        List<ChatMessageEntity> rows = messageMapper.selectList(
                new LambdaQueryWrapper<ChatMessageEntity>()
                        .eq(ChatMessageEntity::getSessionId, sessionId)
                        .orderByAsc(ChatMessageEntity::getSeq));
        return rows.stream().map(this::toVO).toList();
    }

    // ---------------------------------------------------------------------
    // helpers
    // ---------------------------------------------------------------------

    private ChatMessageVO toVO(ChatMessageEntity row) {
        String role = row.getRole();
        String content;
        String toolName = null;
        try {
            ChatMessage msg = ChatMessageDeserializer.messageFromJson(row.getContent());
            switch (msg) {
                case UserMessage u -> {
                    role = "user";
                    content = u.singleText();
                }
                case AiMessage ai -> {
                    role = "assistant";
                    content = ai.text() == null ? "" : ai.text();
                }
                case SystemMessage sm -> {
                    role = "system";
                    content = sm.text();
                }
                case ToolExecutionResultMessage te -> {
                    role = "tool";
                    toolName = te.toolName();
                    content = te.text();
                }
                default -> content = row.getContent();
            }
        } catch (Exception e) {
            log.warn("[SessionService] deserialize message failed: id={}", row.getId(), e);
            content = row.getContent();
        }
        return ChatMessageVO.builder()
                .id(row.getId())
                .seq(row.getSeq())
                .role(role)
                .content(content)
                .toolName(toolName)
                .createdAt(row.getCreatedAt())
                .build();
    }

    private ChatSessionVO toVO(ChatSessionEntity entity) {
        return ChatSessionVO.builder()
                .id(entity.getId())
                .title(entity.getTitle())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    private static String buildTitle(String firstMessage) {
        if (firstMessage == null || firstMessage.isBlank()) {
            return "新会话";
        }
        String s = firstMessage.strip().replaceAll("\\s+", " ");
        return s.length() <= TITLE_MAX_LEN ? s : s.substring(0, TITLE_MAX_LEN) + "…";
    }
}
