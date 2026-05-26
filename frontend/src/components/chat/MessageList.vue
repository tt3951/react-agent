<template>
  <div ref="scrollerEl" class="msg-list">
    <div class="msg-inner">
      <template v-if="chatStore.messages.length === 0">
        <div class="welcome">
          <div class="welcome-card">
            <div class="hero">
              <el-icon class="hero-icon"><MagicStick /></el-icon>
            </div>
            <h2>今天想聊什么？</h2>
            <p>
              我会自动联网搜索、检索知识库，并在回答中展示 <b>思考过程</b> 与 <b>数据来源</b>。
            </p>
            <div class="suggestions">
              <div class="suggestion" @click="$emit('suggest', s)" v-for="s in suggestions" :key="s">
                {{ s }}
              </div>
            </div>
          </div>
        </div>
      </template>

      <MessageBubble v-for="m in chatStore.messages" :key="m.uid" :message="m" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref, watch } from 'vue'
import { MagicStick } from '@element-plus/icons-vue'
import MessageBubble from './MessageBubble.vue'
import { useChatStore } from '@/stores/chat'

defineEmits<{ (e: 'suggest', text: string): void }>()

const chatStore = useChatStore()

const scrollerEl = ref<HTMLElement | null>(null)

const suggestions = [
  '用一句话介绍下 LangChain4j',
  '今天上海天气怎么样？',
  '我们产品文档里关于部署有什么要求？',
  '帮我对比 RAG 与微调的适用场景'
]

const scrollToBottom = async (smooth = true) => {
  await nextTick()
  const el = scrollerEl.value
  if (!el) return
  el.scrollTo({ top: el.scrollHeight, behavior: smooth ? 'smooth' : 'auto' })
}

onMounted(() => scrollToBottom(false))

// 每次消息数组变化或流式内容增量时，尝试滚到底
watch(
  () => [
    chatStore.messages.length,
    chatStore.messages[chatStore.messages.length - 1]?.text.length,
    chatStore.messages[chatStore.messages.length - 1]?.thinking.length,
    chatStore.messages[chatStore.messages.length - 1]?.tools.length
  ],
  () => scrollToBottom()
)
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.msg-list {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 10px 0 30px;
}

.msg-inner {
  max-width: 920px;
  margin: 0 auto;
  padding: 0 24px;
}

.welcome {
  min-height: 55vh;
  display: flex;
  align-items: center;
  justify-content: center;
}

.welcome-card {
  text-align: center;
  max-width: 620px;
  padding: 40px 24px;

  .hero {
    width: 64px;
    height: 64px;
    border-radius: 18px;
    background: linear-gradient(135deg, #2563eb, #0ea5e9);
    color: #fff;
    display: flex;
    align-items: center;
    justify-content: center;
    margin: 0 auto 20px;
    box-shadow: 0 8px 24px rgba(37, 99, 235, 0.3);
    .hero-icon {
      font-size: 28px;
    }
  }

  h2 {
    font-size: 24px;
    font-weight: 600;
    color: $color-text;
    margin: 0 0 10px;
  }

  p {
    font-size: 14px;
    color: $color-text-muted;
    margin: 0 0 28px;
    line-height: 1.7;
  }
}

.suggestions {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  text-align: left;

  .suggestion {
    padding: 12px 14px;
    background: #fff;
    border: 1px solid $color-border;
    border-radius: $radius-md;
    cursor: pointer;
    font-size: 13px;
    color: $color-text;
    transition: all 0.15s ease;
    &:hover {
      border-color: $color-primary;
      box-shadow: $shadow-sm;
      transform: translateY(-1px);
    }
  }
}
</style>
