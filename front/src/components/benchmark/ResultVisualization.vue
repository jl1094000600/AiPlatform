<template>
  <div class="result-visualization">
    <div class="section-header">
      <h3 class="section-title">测评结果</h3>
      <p class="section-desc">查看Agent在各个指标上的测评结果</p>
    </div>

    <!-- Summary Cards -->
    <div class="summary-cards">
      <div class="summary-card">
        <div class="card-icon" aria-hidden="true"><DataAnalysis /></div>
        <div class="card-info">
          <span class="card-label">总分</span>
          <span class="card-value mono">{{ summary.totalScore || '-' }}</span>
        </div>
      </div>
      <div class="summary-card">
        <div class="card-icon" aria-hidden="true"><CircleCheck /></div>
        <div class="card-info">
          <span class="card-label">通过率</span>
          <span class="card-value mono">{{ summary.passRate || '-' }}%</span>
        </div>
      </div>
      <div class="summary-card">
        <div class="card-icon" aria-hidden="true"><Timer /></div>
        <div class="card-info">
          <span class="card-label">平均耗时</span>
          <span class="card-value mono">{{ summary.avgDuration || '-' }}ms</span>
        </div>
      </div>
      <div class="summary-card">
        <div class="card-icon" aria-hidden="true"><Aim /></div>
        <div class="card-info">
          <span class="card-label">Agent数量</span>
          <span class="card-value mono">{{ summary.agentCount || 0 }}</span>
        </div>
      </div>
    </div>

    <!-- Charts Section -->
    <div class="charts-section">
      <!-- Bar Chart -->
      <div class="chart-card">
        <h4 class="chart-title">Agent评分对比</h4>
        <div ref="barChartRef" class="chart-container"></div>
      </div>

      <!-- Radar Chart -->
      <div class="chart-card">
        <h4 class="chart-title">能力雷达图</h4>
        <div ref="radarChartRef" class="chart-container"></div>
      </div>
    </div>

    <!-- Trend Chart -->
    <div class="chart-card full-width">
      <h4 class="chart-title">测评趋势</h4>
      <div ref="trendChartRef" class="chart-container"></div>
    </div>

    <!-- Detailed Table -->
    <div class="detail-section">
      <h4 class="sub-title">详细结果</h4>
      <el-table :data="resultDetails" stripe class="detail-table">
        <el-table-column prop="agentName" label="Agent" min-width="160">
          <template #default="{ row }">
            <div class="agent-cell">
              <span class="agent-name">{{ row.agentName }}</span>
              <span class="agent-code mono">#{{ row.agentId }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column
          v-for="col in metricColumns"
          :key="col"
          :prop="col"
          :label="col"
          width="100"
          align="center"
        >
          <template #default="{ row }">
            <span class="metric-value mono" :class="getMetricClass(row[col])">
              {{ row[col] !== undefined ? row[col] : '-' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="totalScore" label="总分" width="100" align="center">
          <template #default="{ row }">
            <span class="total-score mono">{{ row.totalScore || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="rank" label="排名" width="80" align="center">
          <template #default="{ row }">
            <span class="rank-badge" :class="getRankClass(row.rank)">
              #{{ row.rank }}
            </span>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- Actions -->
    <div class="visualization-actions">
      <el-button @click="handleBack" class="back-btn">上一步</el-button>
      <el-button @click="handleExport" class="export-btn">
        <el-icon><Download /></el-icon> 导出报告
      </el-button>
      <el-button v-if="canRunBenchmark" type="primary" @click="handleNewBenchmark" class="new-btn">
        新建测评
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { Download, DataAnalysis, CircleCheck, Timer, Aim } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import api from '../../api'
import { hasPermission } from '../../utils/permissions'

const props = defineProps({
  benchmarkId: [String, Number],
  evaluationIds: {
    type: Array,
    default: () => []
  }
})

const emit = defineEmits(['back'])

const summary = ref({
  totalScore: 0,
  passRate: 0,
  avgDuration: 0,
  agentCount: 0
})

const resultDetails = ref([])
const metricColumns = ref(['准确性', '响应时间', '稳定性', '用户体验'])
const barChartRef = ref(null)
const radarChartRef = ref(null)
const trendChartRef = ref(null)
const canRunBenchmark = hasPermission('benchmark:run')

const loadResults = async () => {
  try {
    const ids = props.evaluationIds.length > 0 ? props.evaluationIds : [props.benchmarkId]
    const responses = await Promise.all(ids.filter(Boolean).map(id => api.getEvaluationResults(id)))
    const evaluations = responses
      .filter(response => response.data.code === 200)
      .map(response => response.data.data)
    const rows = evaluations.map((item, index) => {
      const evaluation = item.evaluation || {}
      let criteriaScores = []
      try {
        criteriaScores = JSON.parse(evaluation.resultData || '{}').criteriaScores || []
      } catch (_) {
        criteriaScores = []
      }
      const row = {
        agentId: evaluation.agentId,
        agentName: `Agent ${evaluation.agentId}`,
        totalScore: evaluation.totalScore || 0,
        rank: index + 1
      }
      criteriaScores.forEach(score => {
        row[score.criteriaName || score.criteriaCode] = score.score
      })
      row.__samples = item.details || []
      return row
    }).sort((a, b) => b.totalScore - a.totalScore)
    rows.forEach((row, index) => { row.rank = index + 1 })
    resultDetails.value = rows
    const metricSet = new Set()
    rows.forEach(row => Object.keys(row).filter(key => !['agentId', 'agentName', 'totalScore', 'rank', '__samples'].includes(key))
      .forEach(key => metricSet.add(key)))
    metricColumns.value = [...metricSet]
    const samples = rows.flatMap(row => row.__samples)
    const successful = samples.filter(sample => sample.status === 1).length
    summary.value = {
      totalScore: rows.length ? Math.round(rows.reduce((sum, row) => sum + row.totalScore, 0) / rows.length * 100) / 100 : 0,
      passRate: samples.length ? Math.round(successful * 1000 / samples.length) / 10 : 0,
      avgDuration: samples.length ? Math.round(samples.reduce((sum, sample) => sum + (sample.durationMs || 0), 0) / samples.length) : 0,
      agentCount: rows.length
    }
    const agentScores = rows.map(row => ({ agentName: row.agentName, score: row.totalScore }))
    const indicators = metricColumns.value
    const radarData = {
      indicators,
      agents: rows.map(row => row.agentName),
      values: rows.map(row => indicators.map(metric => row[metric] || 0))
    }
    await nextTick()
    renderBarChart(agentScores)
    renderRadarChart(radarData)
    renderTrendChart([])
  } catch (e) {
    console.error('加载测评结果失败', e)
    ElMessage.error('加载测评结果失败')
  }
}

const appleSeriesPalette = ['#0071e3', '#34c759', '#5856d6', '#ff9500', '#5ac8fa', '#ff2d55']

const renderBarChart = (data) => {
  if (!barChartRef.value) return

  const chart = echarts.init(barChartRef.value)

  const option = {
    backgroundColor: 'transparent',
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(255, 255, 255, 0.94)',
      borderColor: 'rgba(0, 0, 0, 0.08)',
      textStyle: { color: '#1d1d1f' },
      extraCssText: 'backdrop-filter: saturate(180%) blur(20px); border-radius: 10px; box-shadow: 0 8px 24px rgba(0, 0, 0, 0.1);'
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: data.map(d => d.agentName),
      axisLine: { lineStyle: { color: 'rgba(0, 0, 0, 0.08)' } },
      axisLabel: { color: '#86868b' }
    },
    yAxis: {
      type: 'value',
      axisLine: { lineStyle: { color: 'rgba(0, 0, 0, 0.08)' } },
      axisLabel: { color: '#86868b' },
      splitLine: { lineStyle: { color: 'rgba(0, 0, 0, 0.05)' } }
    },
    series: [
      {
        name: '评分',
        type: 'bar',
        data: data.map(d => d.score),
        itemStyle: {
          color: '#0071e3',
          borderRadius: [8, 8, 0, 0]
        },
        barWidth: '44%'
      }
    ]
  }

  chart.setOption(option)
}

const renderRadarChart = (data) => {
  if (!radarChartRef.value) return

  const chart = echarts.init(radarChartRef.value)

  const indicators = (data.indicators || []).map(ind => ({
    name: ind,
    max: 100
  }))

  const option = {
    backgroundColor: 'transparent',
    tooltip: {
      backgroundColor: 'rgba(255, 255, 255, 0.94)',
      borderColor: 'rgba(0, 0, 0, 0.08)',
      textStyle: { color: '#1d1d1f' },
      extraCssText: 'backdrop-filter: saturate(180%) blur(20px); border-radius: 10px; box-shadow: 0 8px 24px rgba(0, 0, 0, 0.1);'
    },
    radar: {
      indicator: indicators,
      shape: 'polygon',
      splitNumber: 5,
      axisName: {
        color: '#515154'
      },
      splitLine: {
        lineStyle: { color: 'rgba(0, 0, 0, 0.07)' }
      },
      splitArea: {
        areaStyle: { color: ['rgba(0, 113, 227, 0.03)', 'transparent'] }
      },
      axisLine: { lineStyle: { color: 'rgba(0, 0, 0, 0.08)' } }
    },
    series: [
      {
        type: 'radar',
        data: (data.values || []).map((v, i) => {
          const color = appleSeriesPalette[i % appleSeriesPalette.length]
          return {
            value: v,
            name: data.agents?.[i] || `Agent ${i + 1}`,
            areaStyle: {
              color: i === 0 ? 'rgba(0, 113, 227, 0.14)' : 'rgba(52, 199, 89, 0.12)'
            },
            lineStyle: {
              color,
              width: 2
            },
            itemStyle: {
              color
            }
          }
        })
      }
    ]
  }

  chart.setOption(option)
}

const renderTrendChart = (data) => {
  if (!trendChartRef.value) return

  const chart = echarts.init(trendChartRef.value)

  const option = {
    backgroundColor: 'transparent',
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(255, 255, 255, 0.94)',
      borderColor: 'rgba(0, 0, 0, 0.08)',
      textStyle: { color: '#1d1d1f' },
      extraCssText: 'backdrop-filter: saturate(180%) blur(20px); border-radius: 10px; box-shadow: 0 8px 24px rgba(0, 0, 0, 0.1);'
    },
    legend: {
      data: data.legend || ['分数'],
      textStyle: { color: '#515154' }
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: data.xAxis || [],
      axisLine: { lineStyle: { color: 'rgba(0, 0, 0, 0.08)' } },
      axisLabel: { color: '#86868b' }
    },
    yAxis: {
      type: 'value',
      axisLine: { lineStyle: { color: 'rgba(0, 0, 0, 0.08)' } },
      axisLabel: { color: '#86868b' },
      splitLine: { lineStyle: { color: 'rgba(0, 0, 0, 0.05)' } }
    },
    series: (data.series || [{ name: '分数', type: 'line', data: [], smooth: true }]).map((s, idx) => ({
      ...s,
      smooth: true,
      itemStyle: {
        color: s.color || appleSeriesPalette[idx % appleSeriesPalette.length]
      },
      areaStyle: {
        color: 'rgba(0, 113, 227, 0.1)'
      }
    }))
  }

  chart.setOption(option)
}

const getMetricClass = (value) => {
  if (value === undefined || value === null) return ''
  if (value >= 90) return 'excellent'
  if (value >= 70) return 'good'
  if (value >= 60) return 'fair'
  return 'poor'
}

const getRankClass = (rank) => {
  if (rank === 1) return 'gold'
  if (rank === 2) return 'silver'
  if (rank === 3) return 'bronze'
  return ''
}

const handleBack = () => {
  emit('back')
}

const handleExport = async () => {
  try {
    const ids = props.evaluationIds.length > 0 ? props.evaluationIds : [props.benchmarkId]
    for (const id of ids.filter(Boolean)) {
      const res = await api.exportEvaluation(id, 'csv')
      const url = URL.createObjectURL(res.data)
      const link = document.createElement('a')
      link.href = url
      link.download = `evaluation-${id}.csv`
      document.body.appendChild(link)
      link.click()
      link.remove()
      URL.revokeObjectURL(url)
    }
    ElMessage.success('报告已导出')
  } catch (e) {
    ElMessage.error('导出失败')
  }
}

const handleNewBenchmark = () => {
  emit('back')
}

onMounted(() => {
  loadResults()
})
</script>

<style scoped>
.result-visualization {
  max-width: 1100px;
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

.sub-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-secondary);
  margin-bottom: var(--space-3);
}

.summary-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--space-4);
  margin-bottom: var(--space-8);
}

.summary-card {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  padding: 20px 22px;
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-panel);
  box-shadow: var(--shadow-panel);
}

.card-icon {
  font-size: 30px;
  color: var(--accent-cyan);
}

.card-info {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.card-label {
  font-size: 12px;
  color: var(--text-muted);
}

.card-value {
  font-size: 24px;
  font-weight: 600;
  letter-spacing: -0.025em;
  font-variant-numeric: tabular-nums;
  color: var(--text-primary);
}

.charts-section {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: var(--space-4);
  margin-bottom: var(--space-4);
}

.chart-card {
  padding: 20px 22px;
  background: var(--bg-card);
  border: 1px solid var(--border-color);
  border-radius: var(--radius-panel);
  box-shadow: var(--shadow-panel);
}

.chart-card.full-width {
  grid-column: 1 / -1;
}

.chart-title {
  font-size: 14px;
  font-weight: 600;
  letter-spacing: -0.01em;
  color: var(--text-primary);
  margin-bottom: var(--space-4);
}

.chart-container {
  height: 280px;
}

.detail-section {
  margin-top: var(--space-6);
}

.detail-table {
  border-radius: var(--radius-panel);
  box-shadow: var(--shadow-panel);
}

.agent-cell {
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}

.agent-name {
  font-weight: 600;
  color: var(--text-primary);
}

.agent-code {
  font-size: 11px;
  color: var(--text-muted);
}

.metric-value {
  font-weight: 600;
}

.metric-value.excellent {
  color: var(--accent-green);
}

.metric-value.good {
  color: var(--accent-cyan);
}

.metric-value.fair {
  color: var(--accent-orange);
}

.metric-value.poor {
  color: var(--accent-red);
}

.total-score {
  font-size: 16px;
  font-weight: 600;
  color: var(--accent-cyan);
}

.rank-badge {
  display: inline-block;
  width: 30px;
  height: 30px;
  line-height: 30px;
  text-align: center;
  border-radius: 50%;
  font-weight: 600;
  font-size: 13px;
}

.rank-badge.gold {
  background: #fff4e5;
  color: #b25000;
}

.rank-badge.silver {
  background: var(--bg-secondary);
  color: var(--text-secondary);
}

.rank-badge.bronze {
  background: #fbeee6;
  color: #8f4419;
}

.visualization-actions {
  display: flex;
  justify-content: flex-end;
  gap: var(--space-3);
  margin-top: var(--space-8);
  padding-top: var(--space-6);
  border-top: 1px solid var(--border-color);
}

.back-btn {
  padding: 0 20px;
  border: 1px solid var(--border-strong);
  background: #ffffff;
  color: var(--text-primary);
  border-radius: var(--radius-control);
}

.export-btn {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: 0 20px;
  border: 1px solid rgba(0, 113, 227, 0.25);
  background: rgba(0, 113, 227, 0.08);
  color: var(--accent-cyan);
  border-radius: var(--radius-control);
}

.new-btn {
  padding: 0 24px;
  background: var(--accent-cyan);
  border: none;
  color: #ffffff;
  font-weight: 600;
  border-radius: var(--radius-control);
}
</style>
