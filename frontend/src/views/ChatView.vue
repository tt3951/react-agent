<template>
  <div class="chat-view">
    <header class="chat-header">
      <div class="title">
        <el-icon class="t-icon"><ChatDotSquare /></el-icon>
        {{ sessionStore.currentSession?.title || '新对话' }}
      </div>
      <div class="status">
        <span v-if="chatStore.streaming" class="status-pill running">
          <span class="dot" />
          正在生成…
        </span>
        <span v-else class="status-pill idle">就绪</span>
      </div>
    </header>

    <MessageList @suggest="onSuggest" />

    <ChatInput ref="inputRef" />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ChatDotSquare } from '@element-plus/icons-vue'
import MessageList from '@/components/chat/MessageList.vue'
import ChatInput from '@/components/chat/ChatInput.vue'
import { useChatStore } from '@/stores/chat'
import { useSessionStore } from '@/stores/session'

const chatStore = useChatStore()
const sessionStore = useSessionStore()

const inputRef = ref<InstanceType<typeof ChatInput> | null>(null)

const onSuggest = (text: string) => {
  inputRef.value?.fill(text)
}
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.chat-view {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.chat-header {
  height: $header-h;
  flex: 0 0 $header-h;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  background: #fff;
  border-bottom: 1px solid $color-border;

  .title {
    display: flex;
    align-items: center;
    gap: 8px;
    font-size: 15px;
    font-weight: 600;
    color: $color-text;
    max-width: 60%;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    .t-icon {
      font-size: 16px;
      color: $color-primary;
    }
  }
}

.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 500;

  &.idle {
    background: #f1f5f9;
    color: $color-text-muted;
  }
  &.running {
    background: #dbeafe;
    color: #1d4ed8;

    .dot {
      width: 6px;
      height: 6px;
      border-radius: 50%;
      background: #1d4ed8;
      animation: blink 1s infinite;
    }
  }
}

@keyframes blink {
  0%,
  100% {
    opacity: 1;
  }
  50% {
    opacity: 0.3;
  }
}
</style>
