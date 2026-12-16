<template>
  <div class="rag-knowledge-base">
    <!-- 页面头部 -->
    <div class="page-header">
      <div class="header-content">
        <div class="header-left">
          <h1 class="page-title">RAG知识库文档</h1>
          <p class="page-desc">
            手动上传PDF文档即可追加到AI心理疏导的知识库，内置默认文档会一直保留；上传后向量库会自动持久化，无需重启后端重新切分。
          </p>
        </div>
        <div class="header-actions">
          <el-upload
            class="upload-inline"
            :show-file-list="false"
            accept=".pdf"
            :before-upload="beforeUpload"
            :http-request="handleUpload"
            :disabled="uploading"
          >
            <el-button type="primary" :loading="uploading">
              <i class="fas fa-upload"></i>
              上传PDF文档
            </el-button>
          </el-upload>
          <el-button @click="handleReset" :disabled="uploading">
            <i class="fas fa-rotate-left"></i>
            恢复默认知识库
          </el-button>
          <el-button @click="fetchData" :disabled="uploading">
            刷新
          </el-button>
        </div>
      </div>
    </div>

    <!-- 数据表格 -->
    <div class="table-area">
      <el-table
        v-loading="loading"
        :data="tableData"
        stripe
        style="width: 100%"
        height="600"
      >
        <el-table-column
          prop="fileName"
          label="文档名称"
          min-width="280"
          show-overflow-tooltip
        >
          <template #default="{ row }">
            <div class="doc-name-cell">
              <i class="fas fa-file-pdf" style="color: #f56c6c; margin-right: 8px;"></i>
              <span class="doc-name">{{ row.fileName }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="sourceText" label="来源" width="120">
          <template #default="{ row }">
            <el-tag :type="row.source === 'BUILTIN' ? 'info' : 'success'" size="small">
              {{ row.sourceText }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="chunkCount" label="片段数" width="100">
          <template #default="{ row }">
            <span>{{ row.chunkCount || 0 }}</span>
          </template>
        </el-table-column>

        <el-table-column label="大小" width="120">
          <template #default="{ row }">
            {{ formatSize(row.size) }}
          </template>
        </el-table-column>

        <el-table-column label="时间" width="180">
          <template #default="{ row }">
            {{ formatDateTime(row.uploadTime) }}
          </template>
        </el-table-column>

        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.deletable"
              size="small"
              type="danger"
              link
              @click="handleDelete(row)"
            >
              <i class="fas fa-trash"></i>
              删除
            </el-button>
            <span v-else class="text-muted">不可删除</span>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getRagDocuments,
  uploadRagDocument,
  deleteRagDocument,
  resetRagKnowledgeBase
} from '@/api/ragKnowledgeBase'
import { formatDateTime } from '@/utils/dateUtils'

const loading = ref(false)
const uploading = ref(false)
const tableData = ref([])

const MAX_SIZE = 10 * 1024 * 1024 // 10MB，与后端上传限制保持一致

const fetchData = () => {
  loading.value = true
  getRagDocuments({
    onSuccess: (response) => {
      tableData.value = response || []
      loading.value = false
    },
    onError: (error) => {
      console.error('获取RAG知识库文档列表失败:', error)
      tableData.value = []
      loading.value = false
    }
  })
}

const beforeUpload = (file) => {
  const isPdf = file.name.toLowerCase().endsWith('.pdf')
  if (!isPdf) {
    ElMessage.error('仅支持上传 PDF 格式的文档')
    return false
  }
  if (file.size > MAX_SIZE) {
    ElMessage.error('文件大小不能超过 10MB')
    return false
  }
  return true
}

const handleUpload = async (option) => {
  uploading.value = true
  try {
    await uploadRagDocument(option.file)
    fetchData()
  } catch (error) {
    // 错误提示由请求拦截器统一处理
    console.error('上传RAG知识库文档失败:', error)
  } finally {
    uploading.value = false
  }
}

const handleDelete = (row) => {
  ElMessageBox.confirm(
    `确定要从知识库中删除"${row.fileName}"吗？删除后对应的文档片段将从向量库中移除。`,
    '删除确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    deleteRagDocument(row.id, {
      onSuccess: () => {
        fetchData()
      },
      onError: (error) => {
        console.error('删除RAG知识库文档失败:', error)
      }
    })
  }).catch(() => {})
}

const handleReset = () => {
  ElMessageBox.confirm(
    '确定要恢复默认知识库吗？此操作会移除全部手动上传的文档，仅保留内置默认文档。',
    '恢复默认确认',
    {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    }
  ).then(() => {
    resetRagKnowledgeBase({
      onSuccess: () => {
        fetchData()
      },
      onError: (error) => {
        console.error('恢复默认知识库失败:', error)
      }
    })
  }).catch(() => {})
}

const formatSize = (size) => {
  if (!size || size < 0) return '-'
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(2)} MB`
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
.rag-knowledge-base {
  padding: 2rem;
  background: #fefefe;
  min-height: 100vh;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
}

.page-header {
  background: #fff;
  border-radius: 16px;
  padding: 2rem;
  margin-bottom: 2rem;
  transition: all 0.3s ease;
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 1.5rem;
  flex-wrap: wrap;
}

.header-left {
  flex: 1;
  min-width: 280px;
}

.page-title {
  font-size: 2rem;
  font-weight: 300;
  color: #2d3748;
  margin: 0 0 0.5rem 0;
  letter-spacing: -0.02em;
}

.page-desc {
  font-size: 0.875rem;
  color: #718096;
  margin: 0;
  line-height: 1.6;
}

.header-actions {
  display: flex;
  gap: 1rem;
  align-items: center;
  flex-wrap: wrap;
}

.upload-inline {
  display: inline-block;
}

.header-actions :deep(.el-button) {
  border-radius: 12px;
  font-weight: 400;
  letter-spacing: 0.02em;
  transition: all 0.3s ease;
}

.header-actions :deep(.el-button--primary) {
  background: #667eea;
  border-color: #667eea;
}

.header-actions :deep(.el-button--primary:hover) {
  background: #5a6fd8;
  border-color: #5a6fd8;
}

.table-area {
  background: #fff;
  padding: 2rem;
  border-radius: 16px;
  margin-bottom: 2rem;
  transition: all 0.3s ease;
}

.table-area :deep(.el-table) {
  border-radius: 12px;
  overflow: hidden;
}

.table-area :deep(.el-table th) {
  background: #f8fafc;
  color: #4a5568;
  font-weight: 500;
  padding: 16px 12px;
}

.table-area :deep(.el-table td) {
  padding: 16px 12px;
  color: #2d3748;
}

.table-area :deep(.el-tag) {
  border-radius: 20px;
  font-weight: 400;
  padding: 4px 12px;
}

.doc-name-cell {
  display: flex;
  align-items: center;
}

.doc-name {
  font-weight: 500;
  color: #2d3748;
}

.text-muted {
  color: #a0aec0;
  font-size: 0.875rem;
}

@media (max-width: 768px) {
  .rag-knowledge-base {
    padding: 1rem;
  }

  .page-title {
    font-size: 1.75rem;
  }

  .table-area {
    padding: 1.5rem 1rem;
    overflow-x: auto;
  }
}
</style>
