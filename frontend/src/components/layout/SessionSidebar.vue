<template>
  <div class="session-sidebar">
    <div class="sidebar-actions">
      <el-button type="primary" :icon="Plus" class="new-chat-btn" @click="onNew" round>
        新对话
      </el-button>
    </div>

    <div class="sidebar-list">
      <el-scrollbar>
        <div v-if="sessionStore.sessions.length === 0" class="empty">
          <el-icon><ChatDotRound /></el-icon>
          <div>暂无会话</div>
          <div class="hint">点击上方"新对话"开始</div>
        </div>

        <div
          v-for="s in sessionStore.sessions"
          :key="s.id"
          class="session-item"
          :class="{ active: sessionStore.currentSessionId === s.id }"
          @click="onSelect(s.id)"
        >
          <div class="session-icon">
            <el-icon><ChatLineSquare /></el-icon>
          </div>
          <div class="session-body">
            <div class="session-title" :title="s.title">{{ s.title }}</div>
            <div class="session-time">{{ fromNow(s.updatedAt) }}</div>
          </div>
          <el-dropdown
            trigger="click"
            placement="bottom-end"
            @command="(cmd: string) => onCommand(cmd, s)"
            @click.stop
          >
            <el-icon class="session-more" @click.stop><MoreFilled /></el-icon>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="rename">
                  <el-icon><EditPen /></el-icon> 重命名
                </el-dropdown-item>
                <el-dropdown-item command="delete" divided>
                  <el-icon style="color: var(--el-color-danger)"><Delete /></el-icon>
                  <span style="color: var(--el-color-danger)">删除</span>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-scrollbar>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import {
  ChatDotRound,
  ChatLineSquare,
  Delete,
  EditPen,
  MoreFilled,
  Plus
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useSessionStore } from '@/stores/session'
import { useChatStore } from '@/stores/chat'
import { fromNow } from '@/utils/time'
import type { ChatSessionVO } from '@/types'

const sessionStore = useSessionStore()
const chatStore = useChatStore()

onMounted(async () => {
  await sessionStore.refresh()
})

const onNew = () => {
  sessionStore.startNew()
  chatStore.resetView()
}

const onSelect = async (id: string) => {
  if (sessionStore.currentSessionId === id) return
  sessionStore.select(id)
  await chatStore.loadHistory(id)
}

const onCommand = async (cmd: string, s: ChatSessionVO) => {
  if (cmd === 'rename') {
    try {
      const { value } = await ElMessageBox.prompt('请输入新的会话标题', '重命名', {
        inputValue: s.title,
        inputValidator: (v) => (v && v.trim().length > 0 ? true : '标题不能为空'),
        inputErrorMessage: '标题不能为空',
        confirmButtonText: '确定',
        cancelButtonText: '取消'
      })
      await sessionStore.rename(s.id, value.trim())
      ElMessage.success('已重命名')
    } catch {
      /* cancelled */
    }
  } else if (cmd === 'delete') {
    try {
      await ElMessageBox.confirm(`确定删除会话 "${s.title}" 吗？历史消息将一并删除。`, '删除会话', {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消'
      })
      await sessionStore.remove(s.id)
      if (sessionStore.currentSessionId === null) {
        chatStore.resetView()
      }
      ElMessage.success('已删除')
    } catch {
      /* cancelled */
    }
  }
}
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.session-sidebar {
  display: flex;
  flex-direction: column;
  flex: 1;
  min-height: 0;
}

.sidebar-actions {
  padding: 10px 16px 12px;
  .new-chat-btn {
    width: 100%;
    font-weight: 500;
  }
}

.sidebar-list {
  flex: 1;
  min-height: 0;
  padding: 0 8px 10px;
}

.session-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 10px;
  border-radius: 8px;
  cursor: pointer;
  color: $color-sidebar-fg-muted;
  transition: background 0.15s ease, color 0.15s ease;
  margin-bottom: 2px;

  &:hover {
    background: $color-sidebar-hover;
    color: #fff;
    .session-more {
      opacity: 1;
    }
  }

  &.active {
    background: $color-sidebar-active;
    color: #fff;
    .session-title {
      color: #fff;
    }
  }

  .session-icon {
    flex: 0 0 auto;
    font-size: 16px;
    opacity: 0.7;
  }

  .session-body {
    flex: 1;
    min-width: 0;
    .session-title {
      font-size: 13px;
      color: #e2e8f0;
      font-weight: 500;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
    .session-time {
      font-size: 11px;
      color: $color-sidebar-fg-muted;
      margin-top: 2px;
    }
  }

  .session-more {
    opacity: 0;
    transition: opacity 0.15s ease;
    padding: 4px;
    border-radius: 4px;
    &:hover {
      background: rgba(255, 255, 255, 0.1);
    }
  }
}

.empty {
  text-align: center;
  padding: 40px 20px;
  color: $color-sidebar-fg-muted;
  font-size: 13px;
  .el-icon {
    font-size: 28px;
    margin-bottom: 8px;
    opacity: 0.5;
  }
  .hint {
    font-size: 12px;
    margin-top: 4px;
    opacity: 0.7;
  }
}
</style>
