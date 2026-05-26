<template>
  <div class="chat-input">
    <div class="toolbar">
      <el-switch
        v-model="chatStore.enableThinking"
        :active-text="'思考过程'"
        :inactive-text="''"
        active-color="#2563eb"
        size="small"
        :disabled="chatStore.streaming"
      />
      <span class="hint">开启后会输出模型的思考步骤（token 消耗更高）</span>
    </div>

    <div class="input-wrap">
      <el-input
        v-model="text"
        type="textarea"
        :autosize="{ minRows: 1, maxRows: 6 }"
        placeholder="向我提问（Shift+Enter 换行，Enter 发送）"
        resize="none"
        @keydown="onKey"
      />
      <div class="input-actions">
        <el-button
          v-if="chatStore.streaming"
          type="danger"
          :icon="CircleClose"
          circle
          @click="chatStore.stop"
          title="停止生成"
        />
        <el-button
          v-else
          type="primary"
          :icon="Promotion"
          circle
          :disabled="!canSend"
          @click="onSend"
          title="发送"
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { CircleClose, Promotion } from '@element-plus/icons-vue'
import { useChatStore } from '@/stores/chat'

const chatStore = useChatStore()

const text = ref('')

const canSend = computed(() => text.value.trim().length > 0 && !chatStore.streaming)

const onSend = () => {
  const v = text.value.trim()
  if (!v || chatStore.streaming) return
  chatStore.send(v)
  text.value = ''
}

const onKey = (e: KeyboardEvent) => {
  if (e.key === 'Enter' && !e.shiftKey && !e.isComposing) {
    e.preventDefault()
    onSend()
  }
}

defineExpose({ fill: (v: string) => (text.value = v) })
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.chat-input {
  border-top: 1px solid $color-border;
  background: #fff;
  padding: 14px 0 18px;
}

.toolbar {
  max-width: 920px;
  margin: 0 auto 10px;
  padding: 0 24px;
  display: flex;
  align-items: center;
  gap: 12px;

  .hint {
    font-size: 12px;
    color: $color-text-subtle;
  }
}

.input-wrap {
  max-width: 920px;
  margin: 0 auto;
  padding: 0 24px;
  display: flex;
  align-items: flex-end;
  gap: 10px;
}

.input-actions {
  flex: 0 0 auto;
  padding-bottom: 4px;
}

:deep(.el-textarea__inner) {
  border-radius: $radius-md;
  padding: 12px 14px;
  font-size: 14px;
  border-color: $color-border;
  box-shadow: $shadow-sm;
  &:hover,
  &:focus {
    border-color: $color-primary;
  }
}
</style>
