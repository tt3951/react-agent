package com.tangtang.reactagent.infra.memory;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.tangtang.reactagent.infra.memory.entity.ChatMessageEntity;
import com.tangtang.reactagent.infra.memory.mapper.ChatMessageMapper;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.data.message.ChatMessageType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import dev.langchain4j.store.memory.chat.ChatMemoryStore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 基于 MySQL 的 {@link ChatMemoryStore} 实现。
 * <p>
 * <b>关键设计：增量追加 + 末尾对齐，永不删除历史。</b>
 * <ul>
 *   <li>{@link #getMessages(Object)}：按 (session_id, seq) 升序读取本会话<b>全部</b>消息，
 *       由上层 {@code MessageWindowChatMemory} 自行裁剪窗口。</li>
 *   <li>{@link #updateMessages(Object, List)}：LangChain4j 在窗口裁剪后会回传一个比 DB 短的列表，
 *       直接覆盖会丢历史。这里用「内容指纹末尾对齐」算法找出真正新增的尾部，仅追加这部分。
 *       这样 DB 永远是完整对话流水，可供前端历史回放。</li>
 *   <li>{@link #deleteMessages(Object)}：物理清空本会话消息，仅供「清空记忆」按钮等显式操作使用。</li>
 * </ul>
 * <p>
 * 兼容性约束：
 * 假设 LangChain4j 不会修改既有消息内容，只会在末尾追加。当前 1.13 的
 * {@code MessageWindowChatMemory} 满足此约束。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MysqlChatMemoryStore implements ChatMemoryStore {

    private final ChatMessageMapper chatMessageMapper;

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        String sessionId = String.valueOf(memoryId);
        List<ChatMessageEntity> rows = chatMessageMapper.selectList(
                new LambdaQueryWrapper<ChatMessageEntity>()
                        .eq(ChatMessageEntity::getSessionId, sessionId)
                        .orderByAsc(ChatMessageEntity::getSeq)
        );
        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }
        List<ChatMessage> result = new ArrayList<>(rows.size());
        for (ChatMessageEntity row : rows) {
            try {
                result.add(ChatMessageDeserializer.messageFromJson(row.getContent()));
            } catch (Exception e) {
                log.warn("[MysqlChatMemoryStore] deserialize failed: sid={}, seq={}",
                        sessionId, row.getSeq(), e);
            }
        }
        return result;
    }

    @Override
    @Transactional
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        String sessionId = String.valueOf(memoryId);
        if (messages == null || messages.isEmpty()) {
            return;
        }

        List<String> incoming = new ArrayList<>(messages.size());
        for (ChatMessage m : messages) {
            incoming.add(ChatMessageSerializer.messageToJson(m));
        }

        List<ChatMessageEntity> existingRows = chatMessageMapper.selectList(
                new LambdaQueryWrapper<ChatMessageEntity>()
                        .eq(ChatMessageEntity::getSessionId, sessionId)
                        .orderByAsc(ChatMessageEntity::getSeq)
        );
        List<String> existing = existingRows.stream().map(ChatMessageEntity::getContent).toList();

        int appendFromIndex = computeAppendStart(existing, incoming);
        if (appendFromIndex >= incoming.size()) {
            return;
        }

        Integer maxSeqObj = chatMessageMapper.selectMaxSeq(sessionId);
        int nextSeq = (maxSeqObj == null ? 0 : maxSeqObj) + 1;

        for (int i = appendFromIndex; i < incoming.size(); i++) {
            ChatMessage msg = messages.get(i);
            ChatMessageEntity row = new ChatMessageEntity();
            row.setSessionId(sessionId);
            row.setSeq(nextSeq++);
            row.setRole(toShortRole(msg.type()));
            row.setContent(incoming.get(i));
            chatMessageMapper.insert(row);
        }
        log.debug("[MysqlChatMemoryStore] sid={} appended {} message(s)",
                sessionId, incoming.size() - appendFromIndex);
    }

    @Override
    @Transactional
    public void deleteMessages(Object memoryId) {
        String sessionId = String.valueOf(memoryId);
        long deleted = chatMessageMapper.delete(
                new LambdaQueryWrapper<ChatMessageEntity>()
                        .eq(ChatMessageEntity::getSessionId, sessionId)
        );
        log.info("[MysqlChatMemoryStore] sid={} deleted {} row(s)", sessionId, deleted);
    }

    /**
     * 计算 incoming 中需要追加到 DB 的起始下标。
     * <p>
     * 核心思想：在 existing 末尾寻找最大长度 k 的后缀，使其等于 incoming 的前缀，
     * 那么 incoming 的 [k, end) 即为新增。
     * <p>
     * 例：existing=[A,B,C,D,E]，incoming=[D,E,F] → k=2 → 追加 [F]
     * <p>
     * 边界：
     * <ul>
     *   <li>existing 为空：从 0 开始全量追加（即新会话首次写入）。</li>
     *   <li>incoming 完全包含在 existing 末尾（k == incoming.size）：返回 incoming.size，不追加。</li>
     *   <li>无任何后缀匹配：保守起见全量追加，避免数据丢失（属异常场景）。</li>
     * </ul>
     */
    static int computeAppendStart(List<String> existing, List<String> incoming) {
        if (existing == null || existing.isEmpty()) {
            return 0;
        }
        int maxK = Math.min(existing.size(), incoming.size());
        for (int k = maxK; k >= 1; k--) {
            List<String> existingSuffix = existing.subList(existing.size() - k, existing.size());
            List<String> incomingPrefix = incoming.subList(0, k);
            if (existingSuffix.equals(incomingPrefix)) {
                return k;
            }
        }
        return 0;
    }

    /**
     * 把 LangChain4j 的 {@link ChatMessageType} 映射为 4 类短名，与前端 VO 对齐：
     * {@code system / user / assistant / tool / custom}。
     * <p>
     * 设计意图：role 列只承担"筛选 / 列表展示"用途，真正的语义还原依赖 content 列里的
     * LangChain4j 完整序列化 JSON。短名让 {@code VARCHAR(16)} 也能容纳，
     * 同时避免数据库里出现 {@code TOOL_EXECUTION_RESULT} 这种实现细节。
     */
    private static String toShortRole(ChatMessageType type) {
        return switch (type) {
            case SYSTEM -> "system";
            case USER -> "user";
            case AI -> "assistant";
            case TOOL_EXECUTION_RESULT -> "tool";
            case CUSTOM -> "custom";
        };
    }

    /** 暴露给单元测试用，正式调用走 LangChain4j 接口。 */
    static List<String> noOpForTestSafety() {
        return Collections.emptyList();
    }
}
