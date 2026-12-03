<template>
  <div class="app-page run-console">
    <section class="page-header">
      <div>
        <h2>运行控制台</h2>
      </div>
      <el-button :loading="loading" type="primary" @click="loadRuns">刷新</el-button>
    </section>

    <section class="filters panel">
      <span>状态</span>
      <el-select v-model="filters.status" clearable placeholder="全部状态" @change="loadRuns">
        <el-option v-for="status in statuses" :key="status" :label="statusLabel(status)" :value="status" />
      </el-select>
      <span class="run-count">共 {{ total }} 条运行记录</span>
    </section>

    <div class="workspace">
      <section class="panel run-list">
        <el-table v-loading="loading" :data="runs" highlight-current-row @current-change="selectRun">
          <el-table-column prop="id" label="Run" width="90" />
          <el-table-column prop="businessType" label="业务" min-width="120" show-overflow-tooltip />
          <el-table-column prop="projectKey" label="项目" min-width="130" show-overflow-tooltip>
            <template #default="{ row }">
              <el-button v-if="row.projectKey" link type="primary" @click.stop="openWarRoom(row.projectKey)">{{ row.projectKey }}</el-button>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="112">
            <template #default="{ row }"><el-tag :type="statusType(row.status)">{{ statusLabel(row.status) }}</el-tag></template>
          </el-table-column>
          <el-table-column prop="createTime" label="创建时间" min-width="170">
            <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
          </el-table-column>
        </el-table>
        <el-empty v-if="!loading && runs.length === 0" description="当前筛选条件下没有可查看的运行记录" />
        <div class="pager" v-if="total > pageSize">
          <el-pagination v-model:current-page="filters.pageNum" :page-size="pageSize" layout="prev, pager, next" :total="total" @current-change="loadRuns" />
        </div>
      </section>

      <section class="panel detail" v-loading="detailLoading">
        <el-empty v-if="!selected" description="从左侧选择一条运行记录查看详情" />
        <template v-else>
          <div class="detail-title">
            <div>
              <div class="eyebrow">RUN #{{ selected.run.id }}</div>
              <h3>{{ selected.run.businessType }} · {{ selected.run.businessId }}</h3>
              <p>{{ selected.run.projectKey }} · Agent {{ selected.run.agentId }} / v{{ selected.run.agentVersionId }}</p>
            </div>
            <div class="actions">
              <el-tag :type="statusType(selected.run.status)" size="large">{{ statusLabel(selected.run.status) }}</el-tag>
              <el-button v-if="selected.run.canApprove" type="success" plain @click="confirmApprove">确认交付</el-button>
              <el-button v-if="selected.run.canApprove" type="warning" plain @click="confirmReject">驳回</el-button>
              <el-button v-if="selected.run.canCancel" type="danger" plain @click="confirmCancel">取消运行</el-button>
            </div>
          </div>

          <div class="metrics">
            <div><span>创建</span><strong>{{ formatTime(selected.run.createTime) }}</strong></div>
            <div><span>开始</span><strong>{{ formatTime(selected.run.startTime) }}</strong></div>
            <div><span>结束</span><strong>{{ formatTime(selected.run.endTime) }}</strong></div>
            <div><span>累计 Token</span><strong>{{ selected.run.totalTokens ?? 0 }}</strong></div>
          </div>
          <el-alert v-if="selected.run.errorMessage" :title="selected.run.errorMessage" type="warning" :closable="false" show-icon />

          <el-tabs v-model="detailTab" class="detail-tabs">
            <el-tab-pane label="执行概览" name="overview">
              <el-collapse v-model="openPanels">
            <el-collapse-item name="steps" title="执行进度与任务">
              <h4>步骤</h4>
              <el-table :data="selected.steps" size="small">
                <el-table-column prop="stepNo" label="#" width="58" />
                <el-table-column prop="stepType" label="业务动作" min-width="120" />
                <el-table-column prop="status" label="状态" width="110"><template #default="{ row }"><el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag></template></el-table-column>
                <el-table-column label="Token" width="100"><template #default="{ row }">{{ row.inputTokens || 0 }} / {{ row.outputTokens || 0 }}</template></el-table-column>
                <el-table-column prop="errorMessage" label="说明" min-width="170" show-overflow-tooltip />
              </el-table>
              <h4>任务</h4>
              <el-table :data="selected.tasks" size="small">
                <el-table-column prop="id" label="任务" width="70" />
                <el-table-column prop="taskType" label="类型" min-width="110" />
                <el-table-column prop="status" label="状态" width="110"><template #default="{ row }"><el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag></template></el-table-column>
                <el-table-column label="尝试" width="80"><template #default="{ row }">{{ row.attemptCount }} / {{ row.maxAttempts }}</template></el-table-column>
                <el-table-column prop="errorMessage" label="说明" min-width="160" show-overflow-tooltip />
              </el-table>
            </el-collapse-item>

            <el-collapse-item name="events" title="运行时间线">
              <el-table :data="selected.events || []" size="small">
                <el-table-column prop="toStatus" label="状态" width="120">
                  <template #default="{ row }"><el-tag :type="statusType(row.toStatus)" size="small">{{ statusLabel(row.toStatus) }}</el-tag></template>
                </el-table-column>
                <el-table-column prop="actorName" label="执行人" min-width="140" show-overflow-tooltip />
                <el-table-column prop="reason" label="说明" min-width="180" show-overflow-tooltip />
                <el-table-column prop="createTime" label="时间" min-width="165"><template #default="{ row }">{{ formatTime(row.createTime) }}</template></el-table-column>
              </el-table>
              <el-empty v-if="(selected.events || []).length === 0" description="暂无状态事件" :image-size="70" />
            </el-collapse-item>

            <el-collapse-item name="memory" title="本次参考的项目约定">
              <el-alert v-if="selected.memoryReferenceNotice" :title="selected.memoryReferenceNotice" type="info" :closable="false" show-icon />
              <el-table v-else :data="selected.memorySnapshots" size="small">
                <el-table-column prop="memoryCode" label="记忆编号" min-width="160" />
                <el-table-column prop="sourceType" label="来源" min-width="100" />
                <el-table-column prop="scopeType" label="范围" min-width="100" />
                <el-table-column prop="memoryVersion" label="版本" width="80" />
                <el-table-column prop="tokenCount" label="Token" width="90" />
                <el-table-column prop="policyVersion" label="策略版本" width="100" />
              </el-table>
            </el-collapse-item>

            <el-collapse-item name="artifacts" title="交付物">
              <el-table :data="selected.artifacts" size="small">
                <el-table-column prop="id" label="编号" width="80" />
                <el-table-column prop="artifactType" label="类型" min-width="120" />
                <el-table-column prop="title" label="安全标题" min-width="160" />
                <el-table-column prop="status" label="状态" width="110" />
                <el-table-column prop="updateTime" label="更新时间" min-width="165"><template #default="{ row }">{{ formatTime(row.updateTime) }}</template></el-table-column>
              </el-table>
              <el-empty v-if="selected.artifacts.length === 0" description="尚未生成交付物" :image-size="70" />
            </el-collapse-item>
              </el-collapse>
            </el-tab-pane>

            <el-tab-pane label="工具调用" name="tools" lazy>
              <ToolCallsPanel v-if="selected" :run-id="selected.run.id" />
            </el-tab-pane>

            <el-tab-pane label="Trace 时间线" name="trace" lazy>
              <TraceTimelinePanel v-if="selected" :run-id="selected.run.id" />
            </el-tab-pane>

            <el-tab-pane label="Workspace" name="workspace" lazy>
              <WorkspacePanel v-if="selected" :run-id="selected.run.id" />
            </el-tab-pane>
          </el-tabs>
        </template>
      </section>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'
import ToolCallsPanel from '../components/agent-runtime/ToolCallsPanel.vue'
import TraceTimelinePanel from '../components/agent-runtime/TraceTimelinePanel.vue'
import WorkspacePanel from '../components/agent-runtime/WorkspacePanel.vue'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const detailLoading = ref(false)
const runs = ref([])
const selected = ref(null)
const total = ref(0)
const pageSize = 20
const filters = ref({ pageNum: 1, status: '' })
const openPanels = ref(['steps', 'events', 'memory', 'artifacts'])
const detailTab = ref('overview')
const statuses = ['QUEUED', 'RUNNING', 'WAITING_APPROVAL', 'SUCCEEDED', 'FAILED', 'CANCELLED', 'TIMEOUT']

const loadRuns = async () => {
  loading.value = true
  try {
    const response = await api.getAgentRuns({ pageNum: filters.value.pageNum, pageSize, status: filters.value.status || undefined })
    const page = response.data.data || {}
    runs.value = page.records || []
    total.value = page.total || 0
    const preferredId = Number(route.query.runId) || selected.value?.run?.id
    if (preferredId) {
      await loadDetail(preferredId)
    } else if (runs.value.length && !runs.value.some(item => item.id === selected.value?.run?.id)) {
      await loadDetail(runs.value[0].id)
    }
    if (!runs.value.length) selected.value = null
  } catch {
    ElMessage.error('运行记录加载失败')
  } finally {
    loading.value = false
  }
}

const selectRun = (row) => { if (row) loadDetail(row.id) }
const openWarRoom = (projectKey) => router.push(`/project-workspaces/${encodeURIComponent(projectKey)}`)

const loadDetail = async (id) => {
  detailLoading.value = true
  try {
    const response = await api.getAgentRunDetail(id)
    selected.value = response.data.data
  } catch {
    ElMessage.error('运行详情加载失败或你已无权查看')
  } finally {
    detailLoading.value = false
  }
}

const confirmCancel = async () => {
  try {
    await ElMessageBox.confirm('取消后，尚未完成的任务将停止；该操作不可撤销。', '确认取消运行', { type: 'warning', confirmButtonText: '确认取消', cancelButtonText: '返回' })
    await api.cancelAgentRun(selected.value.run.id, 'Cancelled by an authorized user')
    ElMessage.success('运行已取消')
    await loadRuns()
    await loadDetail(selected.value.run.id)
  } catch (error) {
    if (error !== 'cancel') ElMessage.error('取消失败，请稍后重试')
  }
}

const confirmApprove = async () => {
  try {
    await ElMessageBox.confirm('确认后，该 Run 将标记为已完成，交付物进入正式状态。', '确认交付', { type: 'success', confirmButtonText: '确认交付', cancelButtonText: '返回' })
    const id = selected.value.run.id
    await api.approveAgentRun(id, 'Approved by an authorized user')
    ElMessage.success('交付已确认')
    await loadRuns()
    await loadDetail(id)
  } catch (error) {
    if (error !== 'cancel') ElMessage.error('确认失败，请稍后重试')
  }
}

const confirmReject = async () => {
  try {
    await ElMessageBox.confirm('驳回后，该 Run 将标记为失败，待确认交付物会被标记为已驳回。', '驳回交付', { type: 'warning', confirmButtonText: '确认驳回', cancelButtonText: '返回' })
    const id = selected.value.run.id
    await api.rejectAgentRun(id, 'Rejected by an authorized user')
    ElMessage.success('交付已驳回')
    await loadRuns()
    await loadDetail(id)
  } catch (error) {
    if (error !== 'cancel') ElMessage.error('驳回失败，请稍后重试')
  }
}

const statusLabel = (status) => ({ QUEUED: '排队中', RUNNING: '运行中', WAITING_APPROVAL: '等待确认', SUCCEEDED: '已完成', FAILED: '失败', CANCELLED: '已取消', TIMEOUT: '已超时' })[status] || status
const statusType = (status) => ({ QUEUED: 'info', RUNNING: 'primary', WAITING_APPROVAL: 'warning', SUCCEEDED: 'success', FAILED: 'danger', CANCELLED: 'info', TIMEOUT: 'danger' })[status] || 'info'
const formatTime = (value) => value ? new Date(value).toLocaleString('zh-CN', { hour12: false }) : '-'

onMounted(loadRuns)
</script>

<style scoped>
.run-console { color: var(--text-primary); }
.page-header { display: flex; justify-content: space-between; gap: var(--space-6); align-items: flex-start; margin-bottom: var(--space-4); }
.page-header h2 { margin: 0 0 var(--space-1); font-size: 24px; letter-spacing: -0.022em; }
.page-header p { margin: 0; color: var(--text-muted); font-size: 14px; }
.panel { border: 1px solid var(--border-color); border-radius: var(--radius-panel); background: var(--bg-card); box-shadow: var(--shadow-panel); }
.filters { display: flex; align-items: center; gap: var(--space-3); padding: 12px 16px; margin-bottom: var(--space-4); }
.filters .el-select { width: 180px; }
.run-count { margin-left: auto; color: var(--text-muted); font-size: 13px; font-variant-numeric: tabular-nums; }
.workspace { display: grid; grid-template-columns: minmax(430px, .95fr) minmax(520px, 1.35fr); gap: var(--space-4); align-items: start; }
.run-list { overflow: hidden; }
.pager { padding: var(--space-3); display: flex; justify-content: flex-end; }
.detail { padding: 20px; min-height: 520px; }
.detail-tabs { margin-top: var(--space-2); }
.detail-title { display: flex; justify-content: space-between; gap: var(--space-4); margin-bottom: var(--space-4); }
.eyebrow { color: var(--accent-cyan); font-size: 11px; font-weight: 600; letter-spacing: .06em; text-transform: uppercase; }
.detail-title h3 { margin: var(--space-1) 0; font-size: 20px; letter-spacing: -0.02em; }
.detail-title p { color: var(--text-muted); margin: 0; font-size: 13px; }
.actions { display: flex; align-items: center; gap: var(--space-2); flex-shrink: 0; }
.metrics { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: var(--space-3); margin: var(--space-4) 0; }
.metrics div { padding: 12px 14px; border-radius: var(--radius-control); background: var(--bg-secondary); display: flex; flex-direction: column; gap: 4px; }
.metrics span { font-size: 12px; color: var(--text-muted); }
.metrics strong { font-size: 13.5px; font-variant-numeric: tabular-nums; word-break: break-word; }
h4 { margin: var(--space-3) 0 var(--space-2); font-size: 14px; }
:deep(.el-collapse-item__header) { font-weight: 600; }
@media (max-width: 1200px) { .workspace { grid-template-columns: 1fr; } }
@media (max-width: 700px) { .page-header, .detail-title { flex-direction: column; } .metrics { grid-template-columns: repeat(2, 1fr); } .run-count { display: none; } }
</style>
