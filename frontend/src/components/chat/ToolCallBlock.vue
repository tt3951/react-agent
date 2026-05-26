<template>
  <div class="tool-call" :class="{ calling: invocation.status === 'calling' }">
    <div class="tool-head" @click="collapsed = !collapsed">
      <el-icon class="tool-icon">
        <Tools />
      </el-icon>
      <span class="tool-name">{{ displayName }}</span>
      <span class="badge" :class="statusClass">
        <template v-if="invocation.status === 'calling'">调用中</template>
        <template v-else>完成 · {{ invocation.sources?.length ?? 0 }} 条</template>
      </span>
      <el-icon class="arrow" :class="{ rotated: !collapsed }">
        <ArrowRightBold />
      </el-icon>
    </div>

    <transition name="slide">
      <div v-show="!collapsed" class="tool-body">
        <div class="args" v-if="prettyArgs">
          <div class="section-label">参数</div>
          <pre>{{ prettyArgs }}</pre>
        </div>
        <div class="sources" v-if="invocation.sources && invocation.sources.length > 0">
          <div class="section-label">结果</div>
          <SourcesList :items="invocation.sources" compact />
        </div>
        <div v-else-if="invocation.status === 'done'" class="empty">（无结果）</div>
      </div>
    </transition>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { ArrowRightBold, Tools } from '@element-plus/icons-vue'
import SourcesList from './SourcesList.vue'
import type { ToolInvocation } from '@/types'

const props = defineProps<{ invocation: ToolInvocation }>()

const collapsed = ref(false)

const displayName = computed(() => {
  switch (props.invocation.tool) {
    case 'searchWeb':
      return '联网搜索 (Tavily)'
    case 'searchKnowledgeBase':
      return '知识库检索'
    default:
      return props.invocation.tool
  }
})

const statusClass = computed(() => (props.invocation.status === 'calling' ? 'calling' : 'done'))

const prettyArgs = computed(() => {
  if (!props.invocation.arguments) return ''
  try {
    return JSON.stringify(JSON.parse(props.invocation.arguments), null, 2)
  } catch {
    return props.invocation.arguments
  }
})
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.tool-call {
  background: $color-tool-bg;
  border: 1px solid $color-tool-border;
  border-radius: $radius-md;
  margin-bottom: 10px;
  overflow: hidden;

  &.calling {
    border-style: dashed;
  }
}

.tool-head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  cursor: pointer;
  color: $color-tool-fg;
  font-size: 13px;
  user-select: none;

  .tool-icon {
    font-size: 14px;
  }
  .tool-name {
    font-weight: 600;
  }
  .badge {
    padding: 1px 8px;
    border-radius: 999px;
    font-size: 11px;
    font-weight: 500;
    &.calling {
      background: rgba(14, 116, 144, 0.15);
      color: #0e7490;
    }
    &.done {
      background: rgba(22, 163, 74, 0.12);
      color: #15803d;
    }
  }
  .arrow {
    margin-left: auto;
    font-size: 12px;
    transition: transform 0.2s ease;
    &.rotated {
      transform: rotate(90deg);
    }
  }
}

.tool-body {
  padding: 4px 12px 12px;
  .section-label {
    font-size: 11px;
    color: $color-tool-fg;
    font-weight: 600;
    letter-spacing: 0.5px;
    margin: 6px 0 4px;
    text-transform: uppercase;
  }
  pre {
    margin: 0;
    padding: 8px 10px;
    background: rgba(255, 255, 255, 0.5);
    border-radius: 6px;
    font-size: 12px;
    color: #075985;
    font-family: 'SF Mono', Menlo, Consolas, monospace;
    max-height: 180px;
    overflow: auto;
  }
  .empty {
    font-size: 12px;
    color: $color-tool-fg;
    opacity: 0.7;
  }
}

.slide-enter-active,
.slide-leave-active {
  transition: opacity 0.15s ease;
}
.slide-enter-from,
.slide-leave-to {
  opacity: 0;
}
</style>
