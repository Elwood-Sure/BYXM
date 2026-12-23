<template>
  <div class="dashboard">
    <h2 class="page-title">数据概览</h2>

    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stat-row">
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-label">待领养动物</div>
              <div class="stat-value" style="color: #2f6b4f;">{{ stats.pendingAnimals }}</div>
            </div>
            <el-icon class="stat-icon" style="color: #2f6b4f;" :size="48"><Goods /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-label">待审核领养</div>
              <div class="stat-value" style="color: #e08a3c;">{{ stats.pendingAdoptions }}</div>
            </div>
            <el-icon class="stat-icon" style="color: #e08a3c;" :size="48"><Document /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-label">待处理救助</div>
              <div class="stat-value" style="color: #c4553d;">{{ stats.pendingRescues }}</div>
            </div>
            <el-icon class="stat-icon" style="color: #c4553d;" :size="48"><Van /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-label">注册用户</div>
              <div class="stat-value" style="color: #5c9e6e;">{{ stats.totalUsers }}</div>
            </div>
            <el-icon class="stat-icon" style="color: #5c9e6e;" :size="48"><User /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-label">领养率</div>
              <div class="stat-value" style="color: #5c9e6e;">{{ stats.adoptionRate }}%</div>
            </div>
            <el-icon class="stat-icon" style="color: #5c9e6e;" :size="48"><House /></el-icon>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-info">
              <div class="stat-label">救助完成率</div>
              <div class="stat-value" style="color: #2f6b4f;">{{ stats.rescueCompletionRate }}%</div>
            </div>
            <el-icon class="stat-icon" style="color: #2f6b4f;" :size="48"><FirstAidKit /></el-icon>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 领养闭环 -->
    <el-row :gutter="20" class="stat-row">
      <el-col :xs="12" :md="4">
        <el-card shadow="hover" class="stat-card"><div class="stat-label">待签约</div><div class="stat-value">{{ stats.pendingSign || 0 }}</div></el-card>
      </el-col>
      <el-col :xs="12" :md="4">
        <el-card shadow="hover" class="stat-card"><div class="stat-label">待接宠</div><div class="stat-value">{{ stats.pendingPickup || 0 }}</div></el-card>
      </el-col>
      <el-col :xs="12" :md="4">
        <el-card shadow="hover" class="stat-card"><div class="stat-label">回访中</div><div class="stat-value">{{ stats.followUpCount || 0 }}</div></el-card>
      </el-col>
      <el-col :xs="12" :md="4">
        <el-card shadow="hover" class="stat-card"><div class="stat-label">已归档</div><div class="stat-value">{{ stats.completedAdoptions || 0 }}</div></el-card>
      </el-col>
      <el-col :xs="12" :md="4">
        <el-card shadow="hover" class="stat-card"><div class="stat-label" style="color:#c4553d">逾期未回访</div><div class="stat-value" style="color:#c4553d">{{ stats.overdueFollowUps || 0 }}</div></el-card>
      </el-col>
      <el-col :xs="12" :md="4">
        <el-card shadow="hover" class="stat-card"><div class="stat-label">回访完成率</div><div class="stat-value">{{ stats.followUpCompletionRate || 0 }}%</div></el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="overdue-card" v-if="stats.archiveResultCounts">
      <template #header>回访结论分布（已归档）</template>
      <el-row :gutter="16">
        <el-col :span="6" v-for="(v, k) in stats.archiveResultCounts" :key="k">
          <div class="arch-box" :class="k === '异常' ? 'bad' : (k === '一般' ? 'warn' : 'ok')">
            <div class="n">{{ v }}</div>
            <div class="l">{{ k }}</div>
          </div>
        </el-col>
      </el-row>
    </el-card>

    <el-card shadow="never" class="overdue-card" v-if="(stats.overdueFollowUpList || []).length">
      <template #header>
        <div class="overdue-head">
          <span>超期未回访提醒</span>
          <el-button type="primary" size="small" :loading="reminding" @click="remindAllOverdue">一键提醒</el-button>
        </div>
      </template>
      <el-table :data="stats.overdueFollowUpList" size="small" stripe>
        <el-table-column prop="applyId" label="申请ID" width="80" />
        <el-table-column prop="applicantName" label="申请人" width="110" />
        <el-table-column prop="userId" label="用户ID" width="80" />
        <el-table-column prop="pickTime" label="接宠时间" width="160" />
        <el-table-column prop="days" label="逾期天数" width="100">
          <template #default="{ row }">
            <el-tag type="danger" size="small">{{ row.days }} 天</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button size="small" type="warning" @click="remindOne(row)">发送提醒</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 图表区域 -->
    <el-row :gutter="20" class="chart-row">
      <el-col :xs="24" :md="16">
        <el-card shadow="hover">
          <template #header><span>动物数量趋势（近6个月）</span></template>
          <div ref="trendChartRef" class="chart-box"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="8">
        <el-card shadow="hover">
          <template #header><span>领养状态分布</span></template>
          <div ref="pieChartRef" class="chart-box"></div>
        </el-card>
      </el-col>
    </el-row>
    <el-row :gutter="20" class="chart-row">
      <el-col :xs="24" :md="24">
        <el-card shadow="hover">
          <template #header><span>用户增长趋势（近6个月）</span></template>
          <div ref="userChartRef" class="chart-box"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, nextTick, onBeforeUnmount } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import { Goods, Document, Van, User, House, FirstAidKit, UserFilled } from '@element-plus/icons-vue'
import request from '@/api/request'
import { useMobile } from '@/composables/useMobile'

const { isMobile } = useMobile()

const trendChartRef = ref(null)
const pieChartRef = ref(null)
const userChartRef = ref(null)

// FE-8：收集 resize 监听句柄，组件卸载时统一移除
const resizeHandlers = []
const chartInstances = []

const initChart = (el) => {
  const existing = echarts.getInstanceByDom(el)
  if (existing) {
    return existing
  }
  const chart = echarts.init(el)
  chartInstances.push(chart)
  return chart
}

const reminding = ref(false)

const stats = reactive({
  pendingAnimals: 0,
  pendingAdoptions: 0,
  pendingRescues: 0,
  totalUsers: 0,
  adoptedAnimals: 0,
  adoptionRate: 0,
  rescueCompletionRate: 0,
  animalTrend: [],
  adoptionTrend: [],
  userTrend: []
})

function remindPayload(row) {
  return {
    userIds: [row.userId],
    title: '回访逾期提醒',
    content: `您领养的宠物（申请#${row.applyId}）已 ${row.days} 天未提交回访，请尽快在平台填写近况。`,
    all: false
  }
}

async function remindOne(row) {
  if (!row?.userId) {
    ElMessage.warning('缺少领养人信息，无法发送提醒')
    return
  }
  try {
    const res = await request.post('/api/admin/messages/send', remindPayload(row))
    if (res.code === 200) {
      ElMessage.success('提醒已发送')
    }
  } catch (e) {
    // 请求拦截器已提示错误
  }
}

async function remindAllOverdue() {
  const list = stats.overdueFollowUpList || []
  if (list.length === 0) {
    ElMessage.info('暂无需要提醒的记录')
    return
  }
  reminding.value = true
  try {
    for (const row of list) {
      await request.post('/api/admin/messages/send', remindPayload(row))
    }
    ElMessage.success(`已发送 ${list.length} 条提醒`)
  } catch (e) {
    ElMessage.error('部分提醒发送失败，请稍后重试')
  } finally {
    reminding.value = false
  }
}

const fetchStats = async () => {
  try {
    const res = await request.get('/api/admin/dashboard/stats')
    if (res.code === 200) {
      Object.assign(stats, res.data)
      nextTick(() => {
        if (isMobile.value) {
          ;[trendChartRef, pieChartRef, userChartRef].forEach((r) => {
            if (r.value) r.value.style.height = '260px'
          })
        }
        initTrendChart()
        initPieChart()
        initUserChart()
      })
    }
  } catch (e) {
    console.error('获取统计数据失败', e)
  }
}

const initTrendChart = () => {
  if (!trendChartRef.value) return
  const chart = initChart(trendChartRef.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['新增动物', '领养完成'] },
    xAxis: { type: 'category', data: ['1月', '2月', '3月', '4月', '5月', '6月'] },
    yAxis: { type: 'value' },
    series: [
      { name: '新增动物', type: 'line', smooth: true, data: stats.animalTrend },
      { name: '领养完成', type: 'line', smooth: true, data: stats.adoptionTrend }
    ],
    grid: { left: 50, right: 20, bottom: 30 }
  })
  const handler = () => chart.resize()
  resizeHandlers.push(handler)
  window.addEventListener('resize', handler)
}

const initPieChart = () => {
  if (!pieChartRef.value) return
  const chart = initChart(pieChartRef.value)
  chart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    series: [{
      type: 'pie', radius: ['40%', '65%'],
      data: [
        { name: '待领养', value: stats.pendingAnimals, itemStyle: { color: '#2f6b4f' } },
        { name: '已领养', value: stats.adoptedAnimals, itemStyle: { color: '#5c9e6e' } }
      ],
      label: { show: true, formatter: '{b}: {d}%' }
    }]
  })
  const handler = () => chart.resize()
  resizeHandlers.push(handler)
  window.addEventListener('resize', handler)
}

const initUserChart = () => {
  if (!userChartRef.value) return
  const chart = initChart(userChartRef.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: ['1月', '2月', '3月', '4月', '5月', '6月'] },
    yAxis: { type: 'value' },
    series: [{ name: '新增用户', type: 'bar', barWidth: '40%', data: stats.userTrend, itemStyle: { color: '#5c9e6e' } }],
    grid: { left: 50, right: 20, bottom: 30 }
  })
  const handler = () => chart.resize()
  resizeHandlers.push(handler)
  window.addEventListener('resize', handler)
}

onMounted(async () => {
  // 图表初始化在 fetchStats 拿到数据后调用，避免空数据死图
  await fetchStats()
})

// FE-8：卸载时移除所有 resize 监听并 dispose 图表实例
onBeforeUnmount(() => {
  resizeHandlers.forEach((handler) => window.removeEventListener('resize', handler))
  resizeHandlers.length = 0
  chartInstances.forEach((c) => c.dispose())
  chartInstances.length = 0
})
</script>

<style scoped>
.dashboard { padding: 0; }
.page-title { font-size: 20px; color: #2b3a33; margin-bottom: 20px; }
.stat-row { margin-bottom: 20px; }

@media (max-width: 768px) {
  .stat-row :deep(.el-col) {
    margin-bottom: 8px;
    max-width: 50%;
    flex: 0 0 50%;
  }
  .stat-card {
    margin-bottom: 8px;
    padding: 8px !important;
  }
  .stat-icon { display: none !important; }
  .stat-value { font-size: 20px; }
}
.stat-card { cursor: default; }
.stat-content { display: flex; justify-content: space-between; align-items: center; padding: 8px 0; }
.stat-info { display: flex; flex-direction: column; }
.stat-label { font-size: 14px; color: #7b857d; margin-bottom: 8px; }
.stat-value { font-size: 32px; font-weight: bold; }
.chart-box { height: 350px; }
.chart-row { margin-bottom: 20px; }
@media (max-width: 768px) {
  .page-title { font-size: 17px; margin-bottom: 12px; }
  .stat-value { font-size: 24px; }
  .chart-box { height: 260px; }
}

.dashboard { background: var(--bg); }
.page-title { color: var(--text); font-weight: 800; }
.stat-card {
  border: none;
  border-radius: var(--radius);
  background: var(--card);
  box-shadow: var(--shadow);
}
.stat-icon { opacity: 0.85; }
.stat-value { font-size: 22px; font-weight: 800; color: var(--text); }
:deep(.el-card) {
  border: none;
  border-radius: var(--radius);
}

.overdue-card{margin-top:16px}.overdue-head{display:flex;justify-content:space-between;align-items:center}
.arch-box{text-align:center;padding:12px;border-radius:8px;background:#f5f7fa}.arch-box .n{font-size:22px;font-weight:700}.arch-box .l{color:#666;font-size:12px}.arch-box.ok .n{color:#2f6b4f}.arch-box.warn .n{color:#e6a23c}.arch-box.bad .n{color:#c4553d}
</style>