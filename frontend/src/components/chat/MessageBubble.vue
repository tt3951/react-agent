<template>
  <div class="msg-row" :class="message.role">
    <div class="avatar" :class="message.role">
      <el-icon v-if="message.role === 'user'"><User /></el-icon>
      <el-icon v-else><MagicStick /></el-icon>
    </div>

    <div class="bubble-wrap">
      <div class="bubble" :class="message.role">
        <!-- 思考过程（仅 assistant） -->
        <ThinkingPanel v-if="message.role === 'assistant' && message.thinking" :text="message.thinking" />

        <!-- 工具调用 -->
        <template v-if="message.role === 'assistant'">
          <ToolCallBlock v-for="inv in message.tools" :key="inv.id" :invocation="inv" />
        </template>

        <!-- 正文 -->
        <div v-if="message.role === 'user'" class="content text-only">{{ message.text }}</div>
        <div
          v-else-if="message.text"
          class="content md-body"
          v-html="renderedText"
        />

        <!-- 流式进行中但尚无任何内容时的占位 -->
        <div
          v-if="
            message.role === 'assistant' &&
            message.streaming &&
            !message.text &&
            !message.thinking &&
            message.tools.length === 0
          "
          class="placeholder"
        >
          <StreamingDot /> 思考中…
        </div>

        <!-- 流式 token 后的尾部小点 -->
        <StreamingDot v-if="message.role === 'assistant' && message.streaming && message.text" />

        <!-- 错误 -->
        <div v-if="message.error" class="error-box">
          <el-icon><Warning /></el-icon>
          {{ message.error }}
        </div>
      </div>

      <!-- 底部：数据来源聚合 + 元信息 -->
      <div v-if="message.role === 'assistant' && !message.streaming && message.sources.length > 0" class="footer-sources">
        <div class="sources-head">
          <el-icon><Link /></el-icon>
          <span>数据来源（{{ message.sources.length }}）</span>
        </div>
        <SourcesList :items="message.sources" />
      </div>

      <div v-if="message.role === 'assistant' && message.usage" class="meta">
        <span class="token-usage">
          输入 {{ message.usage.inputTokens ?? '-' }} · 输出 {{ message.usage.outputTokens ?? '-' }} · 合计
          {{ message.usage.totalTokens ?? '-' }} tokens
        </span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Link, MagicStick, User, Warning } from '@element-plus/icons-vue'
import ThinkingPanel from './ThinkingPanel.vue'
import ToolCallBlock from './ToolCallBlock.vue'
import SourcesList from './SourcesList.vue'
import StreamingDot from './StreamingDot.vue'
import { renderMarkdown } from '@/utils/markdown'
import type { UiMessage } from '@/types'

const props = defineProps<{ message: UiMessage }>()

const renderedText = computed(() => renderMarkdown(props.message.text))
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.msg-row {
  display: flex;
  gap: 14px;
  padding: 14px 0;
  width: 100%;

  &.user {
    flex-direction: row-reverse;
    .bubble-wrap {
      align-items: flex-end;
    }
  }
}

.avatar {
  flex: 0 0 auto;
  width: 36px;
  height: 36px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 16px;
  color: #fff;
  box-shadow: $shadow-sm;
  &.user {
    background: linear-gradient(135deg, #2563eb, #0ea5e9);
  }
  &.assistant {
    background: linear-gradient(135deg, #0f172a, #334155);
  }
  &.system,
  &.tool {
    background: #94a3b8;
  }
}

.bubble-wrap {
  min-width: 0;
  max-width: min(820px, calc(100% - 60px));
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.bubble {
  border-radius: $radius-lg;
  padding: 12px 16px;
  word-break: break-word;
  box-shadow: $shadow-sm;
  width: 100%;
  &.user {
    background: $color-user-bubble;
    color: $color-user-fg;
    border-top-right-radius: 4px;
  }
  &.assistant {
    background: $color-bot-bubble;
    color: $color-bot-fg;
    border: 1px solid $color-border;
    border-top-left-radius: 4px;
  }
}

.content {
  font-size: 14px;
  line-height: 1.7;
  &.text-only {
    white-space: pre-wrap;
  }
}

.placeholder {
  color: $color-text-muted;
  font-size: 13px;
  display: flex;
  align-items: center;
  gap: 4px;
}

.error-box {
  margin-top: 10px;
  padding: 8px 12px;
  background: #fee2e2;
  color: $color-danger;
  border: 1px solid #fecaca;
  border-radius: $radius-md;
  font-size: 13px;
  display: flex;
  align-items: center;
  gap: 6px;
}

.footer-sources {
  margin-top: 10px;
  width: 100%;
  .sources-head {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: 12px;
    color: $color-text-muted;
    margin-bottom: 6px;
    font-weight: 500;
  }
}

.meta {
  margin-top: 6px;
  font-size: 11px;
  color: $color-text-subtle;
}
</style>
