<template>
  <div class="sources-list" :class="{ compact }">
    <div v-for="(item, idx) in items" :key="idx" class="source-card">
      <div class="source-head">
        <span class="source-tag" :class="item.type">
          {{ item.type === 'web' ? '网页' : '知识库' }}
        </span>
        <a v-if="item.url" :href="item.url" target="_blank" rel="noopener" class="source-title">
          {{ item.title || item.url }}
        </a>
        <span v-else class="source-title">
          {{ item.title || '(untitled)' }}
          <span v-if="item.chunkIndex !== null && item.chunkIndex !== undefined" class="chunk">
            #块 {{ item.chunkIndex }}
          </span>
        </span>
        <span v-if="typeof item.score === 'number'" class="score" :title="`score=${item.score}`">
          {{ (item.score as number).toFixed(2) }}
        </span>
      </div>
      <div v-if="item.snippet" class="source-snippet">{{ truncate(item.snippet) }}</div>
      <div v-if="item.url" class="source-url">{{ item.url }}</div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { SourceItem } from '@/types'

withDefaults(defineProps<{ items: SourceItem[]; compact?: boolean }>(), { compact: false })

const truncate = (s: string | null | undefined, n = 180): string => {
  if (!s) return ''
  return s.length > n ? s.slice(0, n) + '…' : s
}
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.sources-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.source-card {
  background: #fff;
  border: 1px solid $color-border;
  border-radius: $radius-md;
  padding: 10px 12px;
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
  &:hover {
    border-color: $color-primary;
    box-shadow: $shadow-sm;
  }
}

.sources-list.compact .source-card {
  padding: 8px 10px;
  background: rgba(255, 255, 255, 0.8);
}

.source-head {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  .source-tag {
    display: inline-block;
    font-size: 10px;
    font-weight: 600;
    padding: 1px 8px;
    border-radius: 999px;
    letter-spacing: 0.3px;
    flex-shrink: 0;
    &.web {
      background: #dbeafe;
      color: #1e40af;
    }
    &.kb {
      background: #dcfce7;
      color: #166534;
    }
  }
  .source-title {
    font-size: 13px;
    font-weight: 500;
    color: $color-text;
    flex: 1;
    min-width: 0;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
    .chunk {
      font-size: 11px;
      color: $color-text-subtle;
      margin-left: 4px;
      font-weight: normal;
    }
  }
  a.source-title {
    color: $color-primary;
    &:hover {
      text-decoration: underline;
    }
  }
  .score {
    font-size: 11px;
    color: $color-text-muted;
    font-family: 'SF Mono', Menlo, Consolas, monospace;
    flex-shrink: 0;
  }
}

.source-snippet {
  margin-top: 6px;
  font-size: 12.5px;
  color: $color-text-muted;
  line-height: 1.6;
  word-break: break-word;
}

.source-url {
  margin-top: 4px;
  font-size: 11px;
  color: $color-text-subtle;
  font-family: 'SF Mono', Menlo, Consolas, monospace;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
