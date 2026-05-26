<template>
  <div class="kb-view">
    <header class="kb-header">
      <div class="title">
        <el-icon class="t-icon"><Collection /></el-icon>
        知识库管理
      </div>
      <div class="header-actions">
        <el-button :icon="Refresh" @click="kbStore.refresh()" :loading="kbStore.loading">刷新</el-button>
      </div>
    </header>

    <div class="kb-body">
      <!-- 上传区 -->
      <div class="upload-card">
        <el-upload
          drag
          :action="'#'"
          :http-request="onHttpRequest"
          :show-file-list="false"
          :accept="'.pdf,.doc,.docx,.txt,.md,.html,.htm,.pptx,.xlsx'"
          :disabled="kbStore.uploading"
          class="uploader"
        >
          <el-icon class="upload-icon" :size="42"><UploadFilled /></el-icon>
          <div class="upload-text">
            <span v-if="kbStore.uploading">正在上传并向量化… {{ kbStore.uploadPercent }}%</span>
            <span v-else>
              将文件拖到这里，或 <em>点击上传</em>
            </span>
          </div>
          <div class="upload-hint">支持 PDF / Word / Excel / PPT / Markdown / TXT / HTML</div>
        </el-upload>

        <el-progress
          v-if="kbStore.uploading"
          :percentage="kbStore.uploadPercent"
          :stroke-width="4"
          :show-text="false"
          style="margin-top: 10px"
        />
      </div>

      <!-- 列表 -->
      <div class="list-card">
        <el-table
          :data="kbStore.documents"
          v-loading="kbStore.loading"
          stripe
          style="width: 100%"
          empty-text="暂无知识库文档"
        >
          <el-table-column prop="fileName" label="文件名" min-width="220">
            <template #default="{ row }">
              <el-icon style="vertical-align: -2px; color: #64748b"><Document /></el-icon>
              <span style="margin-left: 6px">{{ row.fileName }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="mimeType" label="类型" width="180" show-overflow-tooltip />
          <el-table-column label="大小" width="110">
            <template #default="{ row }">{{ formatSize(row.fileSize) }}</template>
          </el-table-column>
          <el-table-column prop="chunkCount" label="分块" width="80" align="right" />
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <el-tag :type="row.status === 'SUCCESS' ? 'success' : 'danger'" size="small" round>
                {{ row.status }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="上传时间" width="170">
            <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="110" fixed="right">
            <template #default="{ row }">
              <el-button
                text
                type="danger"
                :icon="Delete"
                @click="onDelete(row)"
                :disabled="kbStore.uploading"
              >删除</el-button>
            </template>
          </el-table-column>
        </el-table>

        <div class="pagination">
          <el-pagination
            v-if="kbStore.total > 0"
            :current-page="kbStore.pageNo"
            :page-size="kbStore.pageSize"
            :total="kbStore.total"
            layout="total, prev, pager, next"
            @current-change="(p: number) => kbStore.changePage(p)"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { ElMessage, ElMessageBox, type UploadRequestOptions } from 'element-plus'
import { Collection, Delete, Document, Refresh, UploadFilled } from '@element-plus/icons-vue'
import { useKbStore } from '@/stores/kb'
import { formatTime } from '@/utils/time'
import type { KbDocumentVO } from '@/types'

const kbStore = useKbStore()

onMounted(() => kbStore.refresh())

const onHttpRequest = async (opts: UploadRequestOptions) => {
  try {
    const doc = await kbStore.upload(opts.file as File)
    ElMessage.success(`上传成功，已切分 ${doc.chunkCount} 个块`)
  } catch (e) {
    ElMessage.error(`上传失败：${(e as Error).message}`)
  }
}

const onDelete = async (row: KbDocumentVO) => {
  try {
    await ElMessageBox.confirm(`确定删除文档 "${row.fileName}"？向量与元数据都会被清理。`, '删除文档', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
    await kbStore.remove(row.docId)
    ElMessage.success('已删除')
  } catch {
    /* cancelled */
  }
}

const formatSize = (n: number): string => {
  if (!n && n !== 0) return '-'
  if (n < 1024) return `${n} B`
  if (n < 1024 * 1024) return `${(n / 1024).toFixed(1)} KB`
  return `${(n / 1024 / 1024).toFixed(2)} MB`
}
</script>

<style lang="scss" scoped>
@use '@/styles/variables' as *;

.kb-view {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
}

.kb-header {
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
    .t-icon {
      color: $color-primary;
    }
  }
}

.kb-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 20px 24px 28px;
}

.upload-card,
.list-card {
  background: #fff;
  border: 1px solid $color-border;
  border-radius: $radius-md;
  padding: 16px;
  box-shadow: $shadow-sm;
}

.upload-card {
  margin-bottom: 18px;
}

.uploader {
  :deep(.el-upload-dragger) {
    border-radius: $radius-md;
    padding: 22px 16px;
  }

  .upload-icon {
    color: $color-primary;
    margin-bottom: 8px;
  }
  .upload-text {
    font-size: 14px;
    color: $color-text;
    em {
      color: $color-primary;
      font-style: normal;
      font-weight: 600;
    }
  }
  .upload-hint {
    font-size: 12px;
    color: $color-text-subtle;
    margin-top: 6px;
  }
}

.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}
</style>
