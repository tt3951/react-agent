<template>
  <div class="app-layout">
    <aside class="sidebar">
      <div class="brand">
        <div class="logo">R</div>
        <div class="brand-text">
          <div class="title">ReAct Agent</div>
          <div class="subtitle">联网 · 知识库 · 思考</div>
        </div>
      </div>

      <nav class="nav">
        <router-link to="/chat" class="nav-item" active-class="active">
          <el-icon><ChatDotSquare /></el-icon>
          <span>对话</span>
        </router-link>
        <router-link to="/kb" class="nav-item" active-class="active">
          <el-icon><Collection /></el-icon>
          <span>知识库</span>
        </router-link>
      </nav>

      <div class="sidebar-divider" />

      <SessionSidebar v-if="route.name === 'chat'" />
    </aside>

    <main class="main">
      <router-view v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>
  </div>
</template>

<script setup lang="ts">
import { useRoute } from 'vue-router'
import SessionSidebar from './SessionSidebar.vue'

const route = useRoute()
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.app-layout {
  display: flex;
  height: 100vh;
  width: 100vw;
  overflow: hidden;
}

.sidebar {
  width: $sidebar-w;
  flex: 0 0 $sidebar-w;
  background: $color-sidebar;
  color: $color-sidebar-fg;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 18px 20px;
  .logo {
    width: 36px;
    height: 36px;
    border-radius: 10px;
    background: linear-gradient(135deg, #3b82f6, #0ea5e9);
    color: #fff;
    font-weight: 700;
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 18px;
    box-shadow: 0 4px 12px rgba(59, 130, 246, 0.35);
  }
  .title {
    font-size: 15px;
    font-weight: 600;
    color: #fff;
  }
  .subtitle {
    font-size: 12px;
    color: $color-sidebar-fg-muted;
    margin-top: 2px;
  }
}

.nav {
  padding: 4px 12px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border-radius: 8px;
  color: $color-sidebar-fg-muted;
  font-size: 14px;
  cursor: pointer;
  text-decoration: none;
  transition: all 0.15s ease;
  &:hover {
    background: $color-sidebar-hover;
    color: #fff;
    text-decoration: none;
  }
  &.active {
    background: $color-sidebar-active;
    color: #fff;
    font-weight: 500;
  }
  .el-icon {
    font-size: 16px;
  }
}

.sidebar-divider {
  height: 1px;
  background: rgba(255, 255, 255, 0.06);
  margin: 10px 16px 6px;
}

.main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: $color-bg;
  overflow: hidden;
}
</style>
