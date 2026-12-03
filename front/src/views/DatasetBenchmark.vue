<template>
  <div class="app-page page-container benchmark-page">
    <!-- Header -->
    <div class="page-header">
      <div class="header-left">
        <h2 class="page-title">数据集测评</h2>
        <span class="total-count mono">Benchmark Platform</span>
      </div>
      <div class="header-actions">
        <el-button @click="showHistoryDialog = true" class="history-btn">
          <Clock /> 历史记录
        </el-button>
      </div>
    </div>

    <!-- Main Content - Tab Navigation -->
    <div class="benchmark-tabs glass-card">
      <div class="tab-nav">
        <button
          v-for="(tab, index) in tabs"
          :key="tab.id"
          class="tab-btn"
          :class="{ active: activeTab === index }"
          @click="activeTab = index"
        >
          <span class="tab-icon" aria-hidden="true"><component :is="tab.icon" /></span>
          <span class="tab-name">{{ tab.name }}</span>
        </button>
      </div>

      <!-- Step 1: 数据集导入 -->
      <div v-show="activeTab === 0" class="tab-content">
        <DatasetImport @next="(data) => goToStep(1, data)" />
      </div>

      <!-- Step 2: 模拟数据生成 -->
      <div v-show="activeTab === 1" class="tab-content">
        <SimDataGenerator
          :dataset-id="datasetId"
          @back="goToStep(0)"
          @next="(data) => goToStep(2, data)"
        />
      </div>

      <!-- Step 3: 测评标准编辑 -->
      <div v-show="activeTab === 2" class="tab-content">
        <BenchmarkEditor
          @back="goToStep(1)"
          @next="(data) => goToStep(3, data)"
        />
      </div>

      <!-- Step 4: Agent选择与执行 -->
      <div v-show="activeTab === 3" class="tab-content">
        <AgentSelector
          :dataset-id="datasetId"
          :criteria-code="criteriaCode"
          @back="goToStep(2)"
          @next="(data) => goToStep(4, data)"
        />
      </div>

      <!-- Step 5: 结果可视化 -->
      <div v-show="activeTab === 4" class="tab-content">
        <ResultVisualization
          :benchmark-id="benchmarkId"
          :evaluation-ids="evaluationIds"
          @back="goToStep(3)"
        />
      </div>
    </div>

    <!-- History Dialog -->
    <el-dialog v-model="showHistoryDialog" title="测评历史记录" width="900px" class="history-dialog">
      <div v-if="!historyError" class="history-content">
        <el-table :data="historyList" stripe v-loading="historyLoading">
          <el-table-column prop="id" label="ID" width="80" align="center">
            <template #default="{ row }">
              <span class="mono">#{{ row.id }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="benchmarkName" label="测评名称" min-width="160" />
          <el-table-column prop="datasetName" label="数据集" min-width="120" />
          <el-table-column prop="agentName" label="Agent" min-width="120" />
          <el-table-column prop="status" label="状态" width="100" align="center">
            <template #default="{ row }">
              <span class="status-badge" :class="getStatusClass(row.status)">
                {{ getStatusText(row.status) }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="score" label="总分" width="80" align="center">
            <template #default="{ row }">
              <span class="score-value mono">{{ row.score || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="创建时间" min-width="160">
            <template #default="{ row }">
              <span class="mono">{{ formatTime(row.createTime) }}</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120" align="center">
            <template #default="{ row }">
              <el-button size="small" @click="viewHistoryResult(row)">查看</el-button>
            </template>
          </el-table-column>
          <template #empty>
            <div class="empty-history">
              <div class="empty-icon">
                <Calendar class="ui-state-icon" aria-hidden="true" />
              </div>
              <div class="empty-text">暂无测评记录</div>
              <div class="empty-hint">开始一个新的测评任务来查看结果</div>
            </div>
          </template>
        </el-table>
      </div>
      <div v-else class="history-error">
        <div class="error-icon">
          <CircleClose class="ui-state-icon" aria-hidden="true" />
        </div>
        <div class="error-text">{{ historyError }}</div>
        <el-button type="primary" size="small" @click="loadHistory">重试</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Clock } from '@element-plus/icons-vue'
import api from '../api'
import DatasetImport from '../components/benchmark/DatasetImport.vue'
import SimDataGenerator from '../components/benchmark/SimDataGenerator.vue'
import AgentSelector from '../components/benchmark/AgentSelector.vue'
import BenchmarkEditor from '../components/benchmark/BenchmarkEditor.vue'
import ResultVisualization from '../components/benchmark/ResultVisualization.vue'

const activeTab = ref(0)
const datasetId = ref(null)
const benchmarkId = ref(null)
const evaluationIds = ref([])
const criteriaCode = ref('')

const tabs = [
  { id: 'import', name: '数据集导入', icon: 'FolderOpened' },
  { id: 'generator', name: '模拟数据生成', icon: 'Setting' },
  { id: 'standard', name: '测评标准', icon: 'SetUp' },
  { id: 'agent', name: 'Agent选择', icon: 'Cpu' },
  { id: 'result', name: '结果可视化', icon: 'DataAnalysis' }
]

const showHistoryDialog = ref(false)
const historyList = ref([])
const historyLoading = ref(false)
const historyError = ref(null)

const goToStep = (step, data) => {
  if (data) {
    if (data.datasetId) datasetId.value = data.datasetId
    if (data.criteriaCode) criteriaCode.value = data.criteriaCode
    if (data.benchmarkId) benchmarkId.value = data.benchmarkId
    if (data.evaluationIds) evaluationIds.value = data.evaluationIds
  }

  // Validate step access - can only go forward if previous steps are complete
  if (step > activeTab.value) {
    // Check required data for jumping ahead
    if (step >= 1 && !datasetId.value) {
      ElMessage.warning('请先完成数据集导入')
      return
    }
    if (step >= 3 && !criteriaCode.value) {
      ElMessage.warning('请先保存测评标准')
      return
    }
    if (step >= 4 && !benchmarkId.value) {
      ElMessage.warning('请先完成Agent选择和执行')
      return
    }
  }

  activeTab.value = step
}

const loadHistory = async () => {
  historyLoading.value = true
  historyError.value = null
  try {
    const res = await api.getBenchmarkHistory()
    if (res.data.code === 200) {
      historyList.value = res.data.data?.records || res.data.data || []
    } else {
      historyError.value = res.data.message || '加载历史记录失败'
    }
  } catch (e) {
    console.error('加载历史记录失败', e)
    historyError.value = e.message || '网络错误，请检查连接'
  } finally {
    historyLoading.value = false
  }
}

const viewHistoryResult = (row) => {
  benchmarkId.value = row.id
  evaluationIds.value = [row.id]
  showHistoryDialog.value = false
  activeTab.value = 4
}

const getStatusClass = (status) => {
  const map = { 'COMPLETED': 'success', 'RUNNING': 'running', 'FAILED': 'failed', 'PENDING': 'pending' }
  return map[status] || 'pending'
}

const getStatusText = (status) => {
  const map = { 'COMPLETED': '已完成', 'RUNNING': '进行中', 'FAILED': '失败', 'PENDING': '等待中' }
  return map[status] || status
}

const formatTime = (time) => {
  if (!time) return '-'
  const date = new Date(time)
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false
  })
}

onMounted(() => {
  loadHistory()
})
</script>

<style scoped>
.benchmark-page {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.benchmark-tabs {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.tab-nav {
  display: inline-flex;
  gap: 4px;
  padding: 6px;
  margin: 16px 24px 0;
  background: var(--bg-segmented);
  border-radius: 11px;
  border-bottom: none;
  width: fit-content;
  max-width: calc(100% - 48px);
}

.tab-btn {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 16px;
  border: none;
  background: transparent;
  color: var(--text-secondary);
  font-family: var(--font-display);
  font-size: 13.5px;
  font-weight: 500;
  border-radius: 8px;
  cursor: pointer;
  height: 34px;
  flex-shrink: 0;
  transition: background-color var(--transition-fast), color var(--transition-fast), box-shadow var(--transition-fast);
}

.tab-btn:hover {
  color: var(--text-primary);
}

.tab-btn.active {
  background: #ffffff;
  color: var(--text-primary);
  font-weight: 600;
  border: none;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1), 0 1px 1px rgba(0, 0, 0, 0.05);
}

.tab-btn.active .tab-icon {
  color: var(--accent-cyan);
}

.tab-icon {
  font-size: 16px;
}

.tab-name {
  white-space: nowrap;
}

.tab-nav { overflow-x: auto; min-width: 0; }
.benchmark-tabs { min-width: 0; }

.tab-content {
  flex: 1;
  padding: var(--space-6);
  overflow-y: auto;
}

.history-btn {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: 0 16px;
  border: 1px solid var(--border-strong);
  background: #ffffff;
  color: var(--text-primary);
  border-radius: var(--radius-control);
}

.history-btn:hover {
  background: var(--bg-secondary);
  border-color: #b8b8bf;
  color: var(--accent-cyan);
}

.status-badge {
  display: inline-block;
  padding: 2px 10px;
  border-radius: var(--radius-pill);
  font-size: 12px;
  font-weight: 500;
}

.status-badge.success {
  background: #eaf8ee;
  color: var(--accent-green);
}

.status-badge.running {
  background: rgba(0, 113, 227, 0.1);
  color: var(--accent-cyan);
}

.status-badge.failed {
  background: #ffecee;
  color: var(--accent-red);
}

.status-badge.pending {
  background: var(--bg-secondary);
  color: var(--text-muted);
}

.score-value {
  font-weight: 600;
  color: var(--neon-cyan);
}

.history-content {
  min-height: 200px;
}

.empty-history {
  padding: 40px 0;
  text-align: center;
}

.empty-history .empty-icon {
  color: var(--text-muted);
  margin-bottom: var(--space-4);
}

.empty-history .empty-text {
  font-size: 16px;
  color: var(--text-secondary);
  margin-bottom: var(--space-2);
}

.empty-history .empty-hint {
  font-size: 14px;
  color: var(--text-muted);
}

.history-error {
  padding: 40px 0;
  text-align: center;
}

.history-error .error-icon {
  color: var(--neon-pink);
  margin-bottom: var(--space-4);
}

.history-error .error-text {
  font-size: 14px;
  color: var(--text-muted);
  margin-bottom: var(--space-4);
}
</style>
