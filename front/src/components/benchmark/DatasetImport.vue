<template>
  <div class="dataset-import">
    <div class="section-header">
      <h3 class="section-title">导入数据集</h3>
      <p class="section-desc">支持 CSV、JSON、JSONL、Excel、TXT、XML 格式的文件上传</p>
    </div>

    <!-- Upload Area -->
    <div
      class="upload-area"
      :class="{ 'drag-over': isDragOver, disabled: !canUpload }"
      @dragover.prevent="isDragOver = true"
      @dragleave.prevent="isDragOver = false"
      @drop.prevent="handleDrop"
    >
      <div class="upload-icon">
        <Upload class="ui-state-icon" aria-hidden="true" />
      </div>
      <p class="upload-text">将文件拖拽到此处，或<span class="upload-link" @click="triggerFileInput">点击上传</span></p>
      <p class="upload-hint">{{ canUpload ? '支持 .csv, .json, .jsonl, .xls, .xlsx, .txt, .xml 文件' : '当前账号无基准测试执行权限' }}</p>
      <input
        ref="fileInputRef"
        type="file"
        accept=".csv,.json,.jsonl,.xls,.xlsx,.txt,.xml"
        :disabled="!canUpload"
        style="display: none"
        @change="handleFileChange"
      />
    </div>

    <!-- File List -->
    <div v-if="uploadedFiles.length > 0" class="file-list">
      <h4 class="list-title">已上传文件 ({{ uploadedFiles.length }})</h4>
      <div class="file-items">
        <div v-for="(file, index) in uploadedFiles" :key="index" class="file-item">
          <div class="file-icon">
            <component :is="getFileIcon(file.name)" aria-hidden="true" />
          </div>
          <div class="file-info">
            <span class="file-name">{{ file.name }}</span>
            <span class="file-size mono">{{ formatFileSize(file.size) }}</span>
          </div>
          <div class="file-status">
            <span v-if="file.status === 'success'" class="status-tag success">
              <el-icon><Check /></el-icon> 解析成功
            </span>
            <span v-else-if="file.status === 'error'" class="status-tag error">
              <el-icon><Close /></el-icon> 解析失败
            </span>
            <span v-else class="status-tag loading">
              <el-icon class="is-loading"><Loading /></el-icon> 解析中...
            </span>
          </div>
          <button class="file-remove" @click="removeFile(index)">
            <el-icon><Delete /></el-icon>
          </button>
        </div>
      </div>
    </div>

    <!-- Data Preview -->
    <div v-if="previewData.length > 0" class="data-preview">
      <div class="preview-header">
        <h4 class="list-title">数据预览</h4>
        <span class="preview-count mono">共 {{ previewData.length }} 条记录</span>
      </div>
      <el-table :data="previewData" stripe max-height="300" class="preview-table">
        <el-table-column
          v-for="(col, index) in previewColumns"
          :key="index"
          :prop="col"
          :label="col"
          min-width="120"
          show-overflow-tooltip
        />
      </el-table>
    </div>

    <!-- Actions -->
    <div class="import-actions">
      <el-button @click="resetImport" class="reset-btn">重置</el-button>
      <el-button
        type="primary"
        :disabled="!canProceed"
        @click="handleProceed"
        class="proceed-btn"
      >
        下一步
        <el-icon><ArrowRight /></el-icon>
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Check, Close, Delete, ArrowRight, Loading } from '@element-plus/icons-vue'
import api from '../../api'
import { hasPermission } from '../../utils/permissions'

const emit = defineEmits(['next'])

const fileInputRef = ref(null)
const isDragOver = ref(false)
const uploadedFiles = ref([])
const previewData = ref([])
const previewColumns = ref([])
const canUpload = computed(() => hasPermission('benchmark:run'))

const canProceed = computed(() => {
  return canUpload.value && uploadedFiles.value.length > 0 && uploadedFiles.value.every(f => f.status === 'success')
})

const triggerFileInput = () => {
  if (!canUpload.value) {
    ElMessage.warning('当前账号无基准测试执行权限')
    return
  }
  fileInputRef.value?.click()
}

const handleFileChange = (event) => {
  const files = Array.from(event.target.files)
  processFiles(files)
  event.target.value = ''
}

const handleDrop = (event) => {
  isDragOver.value = false
  if (!canUpload.value) {
    ElMessage.warning('当前账号无基准测试执行权限')
    return
  }
  const files = Array.from(event.dataTransfer.files)
  processFiles(files)
}

const processFiles = (files) => {
  if (!canUpload.value) {
    ElMessage.warning('当前账号无基准测试执行权限')
    return
  }
  const validExtensions = ['.csv', '.json', '.jsonl', '.xls', '.xlsx', '.txt', '.xml']
  const validFiles = files.filter(file => {
    const ext = '.' + file.name.split('.').pop().toLowerCase()
    return validExtensions.includes(ext)
  })

  if (validFiles.length !== files.length) {
    ElMessage.warning('部分文件格式不支持，已过滤')
  }

  validFiles.forEach(file => {
    const fileObj = {
      name: file.name,
      size: file.size,
      file: file,
      status: 'loading'
    }
    uploadedFiles.value.push(fileObj)
    parseFile(fileObj)
  })
}

const datasetId = ref(null)

const parseFile = async (fileObj) => {
  try {
    const formData = new FormData()
    formData.append('file', fileObj.file)
    formData.append('datasetName', fileObj.name.replace(/\.[^.]+$/, ''))
    formData.append('format', fileObj.name.split('.').pop().toLowerCase())

    const res = await api.uploadDataset(formData)

    if (res.data.code === 200) {
      fileObj.status = 'success'
      fileObj.datasetId = res.data.data.id

      if (!datasetId.value) {
        datasetId.value = res.data.data.id
      }

      const previewResponse = await api.getDatasetPreview(fileObj.datasetId)
      if (previewResponse.data.code === 200) {
        previewData.value = previewResponse.data.data || []
        previewColumns.value = previewData.value.length > 0 ? Object.keys(previewData.value[0]) : []
      }

      ElMessage.success(`文件 ${fileObj.name} 解析成功`)
    } else {
      fileObj.status = 'error'
      ElMessage.error(`文件 ${fileObj.name} 解析失败: ${res.data.message}`)
    }
  } catch (e) {
    fileObj.status = 'error'
    ElMessage.error(`文件 ${fileObj.name} 上传失败`)
  }
}

const removeFile = (index) => {
  uploadedFiles.value.splice(index, 1)
  if (uploadedFiles.value.length === 0) {
    previewData.value = []
    previewColumns.value = []
  }
}

const formatFileSize = (bytes) => {
  if (bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return parseFloat((bytes / Math.pow(k, i)).toFixed(2)) + ' ' + sizes[i]
}

const getFileIcon = (filename) => {
  const ext = filename.split('.').pop().toLowerCase()
  const icons = {
    csv: 'Document',
    json: 'Tickets',
    jsonl: 'Tickets',
    xls: 'DataAnalysis',
    xlsx: 'DataAnalysis',
    txt: 'EditPen',
    xml: 'Document'
  }
  return icons[ext] || 'FolderOpened'
}

const resetImport = () => {
  uploadedFiles.value = []
  previewData.value = []
  previewColumns.value = []
  datasetId.value = null
}

const handleProceed = () => {
  if (!datasetId.value && uploadedFiles.value.length > 0) {
    const successFile = uploadedFiles.value.find(f => f.status === 'success')
    if (successFile) {
      datasetId.value = successFile.datasetId
    }
  }

  if (datasetId.value) {
    emit('next', { datasetId: datasetId.value })
  } else {
    ElMessage.warning('请等待文件解析完成')
  }
}
</script>

<style scoped>
.dataset-import {
  max-width: 900px;
}

.section-header {
  margin-bottom: var(--space-6);
}

.section-title {
  font-size: 18px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: var(--space-2);
}

.section-desc {
  font-size: 14px;
  color: var(--text-muted);
}

.upload-area {
  border: 1.5px dashed var(--border-strong);
  border-radius: var(--radius-panel);
  padding: 48px var(--space-6);
  text-align: center;
  background: var(--bg-card);
  box-shadow: var(--shadow-panel);
  transition: border-color var(--transition-fast), background-color var(--transition-fast), box-shadow var(--transition-normal);
  cursor: pointer;
}

.upload-area:hover,
.upload-area.drag-over {
  border-color: var(--accent-cyan);
  background: rgba(0, 113, 227, 0.04);
  box-shadow: var(--shadow-panel-hover);
}

.upload-area.disabled {
  cursor: not-allowed;
  opacity: 0.65;
}

.upload-icon {
  color: var(--accent-cyan);
  margin-bottom: var(--space-4);
}

.upload-text {
  font-size: 15px;
  color: var(--text-secondary);
  margin-bottom: var(--space-2);
}

.upload-link {
  color: var(--accent-cyan);
  font-weight: 500;
  cursor: pointer;
  text-decoration: none;
}

.upload-link:hover {
  text-decoration: underline;
}

.upload-hint {
  font-size: 12px;
  color: var(--text-muted);
}

.file-list {
  margin-top: var(--space-6);
}

.list-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: var(--space-3);
}

.file-items {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.file-item {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: 12px 16px;
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-control);
  box-shadow: var(--shadow-panel);
}

.file-icon {
  font-size: 24px;
  color: var(--accent-cyan);
}

.file-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.file-name {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-primary);
}

.file-size {
  font-size: 12px;
  color: var(--text-muted);
}

.file-status {
  display: flex;
  align-items: center;
}

.status-tag {
  display: inline-flex;
  align-items: center;
  gap: var(--space-1);
  padding: 2px 10px;
  border-radius: var(--radius-pill);
  font-size: 12px;
  font-weight: 500;
}

.status-tag.success {
  background: #eaf8ee;
  color: var(--accent-green);
}

.status-tag.error {
  background: #ffecee;
  color: var(--accent-red);
}

.status-tag.loading {
  background: rgba(0, 113, 227, 0.1);
  color: var(--accent-cyan);
}

.file-remove {
  padding: var(--space-2);
  border: none;
  background: transparent;
  color: var(--text-muted);
  cursor: pointer;
  border-radius: 8px;
}

.file-remove:hover {
  background: #ffecee;
  color: var(--accent-red);
}

.data-preview {
  margin-top: var(--space-6);
}

.preview-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--space-3);
}

.preview-count {
  font-size: 12px;
  color: var(--text-muted);
}

.preview-table {
  border-radius: 8px;
}

.import-actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-3);
  margin-top: var(--space-8);
  padding-top: var(--space-6);
  border-top: 1px solid var(--border-color);
}

.reset-btn {
  padding: var(--space-3) var(--space-6);
  border: 1px solid var(--border-color);
  background: transparent;
  color: var(--text-secondary);
  border-radius: 8px;
}

.proceed-btn {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-8);
  background: var(--accent-cyan);
  border: none;
  color: #ffffff;
  font-weight: 600;
  border-radius: 8px;
}

.proceed-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}
</style>
