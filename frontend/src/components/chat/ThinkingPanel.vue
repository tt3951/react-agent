<template>
  <div class="thinking-panel" v-if="text">
    <div class="thinking-head" @click="collapsed = !collapsed">
      <el-icon class="think-icon"><MagicStick /></el-icon>
      <span class="label">思考过程</span>
      <span class="count">{{ text.length }} 字</span>
      <el-icon class="arrow" :class="{ rotated: !collapsed }">
        <ArrowRightBold />
      </el-icon>
    </div>
    <transition name="slide">
      <div v-show="!collapsed" class="thinking-body">{{ text }}</div>
    </transition>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ArrowRightBold, MagicStick } from '@element-plus/icons-vue'

defineProps<{ text: string }>()

// 默认展开，让用户直观看到思考过程；长对话中用户可手动折叠
const collapsed = ref(false)
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.thinking-panel {
  background: $color-thinking-bg;
  border: 1px solid $color-thinking-border;
  border-radius: $radius-md;
  margin-bottom: 10px;
  overflow: hidden;
}

.thinking-head {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  cursor: pointer;
  color: $color-thinking-fg;
  font-size: 13px;
  user-select: none;
  .think-icon {
    font-size: 14px;
  }
  .label {
    font-weight: 600;
  }
  .count {
    margin-left: 4px;
    opacity: 0.7;
    font-size: 12px;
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

.thinking-body {
  padding: 0 12px 10px;
  font-size: 13px;
  line-height: 1.7;
  color: $color-thinking-fg;
  white-space: pre-wrap;
  word-break: break-word;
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
