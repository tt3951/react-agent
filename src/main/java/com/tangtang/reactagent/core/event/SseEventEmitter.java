package com.tangtang.reactagent.core.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 对 Spring MVC {@link SseEmitter} 的薄封装：
 * <ul>
 *     <li>统一以 {@link AgentEventType} 命名事件</li>
 *     <li>data 自动 Jackson JSON 序列化</li>
 *     <li>失败时静默吞掉（前端断开属正常情况），并标记关闭</li>
 *     <li>线程安全的 complete / error，避免重复关闭抛异常</li>
 * </ul>
 */
@Slf4j
public class SseEventEmitter {

    private final SseEmitter emitter;
    private final ObjectMapper objectMapper;
    private final AtomicBoolean closed = new AtomicBoolean(false);

    public SseEventEmitter(SseEmitter emitter, ObjectMapper objectMapper) {
        this.emitter = emitter;
        this.objectMapper = objectMapper;
    }

    public SseEmitter raw() {
        return emitter;
    }

    public void send(AgentEventType type, Object data) {
        if (closed.get()) {
            return;
        }
        try {
            String json = data == null ? "{}" : objectMapper.writeValueAsString(data);
            emitter.send(SseEmitter.event()
                    .name(type.wireName())
                    .data(json));
        } catch (JsonProcessingException e) {
            log.warn("[SSE] serialize failed: type={}", type, e);
        } catch (IOException e) {
            log.debug("[SSE] send failed (client likely disconnected): type={}", type);
            complete();
        } catch (IllegalStateException e) {
            log.debug("[SSE] emitter already completed: type={}", type);
            complete();
        }
    }

    public void complete() {
        if (closed.compareAndSet(false, true)) {
            try {
                emitter.complete();
            } catch (Exception ignored) {
            }
        }
    }

    public void error(Throwable t) {
        if (closed.compareAndSet(false, true)) {
            try {
                emitter.completeWithError(t);
            } catch (Exception ignored) {
            }
        }
    }

    public boolean isClosed() {
        return closed.get();
    }
}
