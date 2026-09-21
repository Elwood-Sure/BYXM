---
name: pc-desktop-reference
description: PC 桌面端开发参考手册（PC 用户端 + PC 管理后台）。覆盖 Element Plus 组件库（ElTable 数据表格/分页、ElForm 表单校验、ElUpload 文件上传、ElDialog 弹窗确认、ElTag 状态标签）、Apache ECharts 图表库（折线图/饼图/柱状图/数据看板）。Make sure to use this skill whenever the user writes or modifies frontend-pc or frontend-admin code, uses Element Plus components, creates admin dashboard charts with ECharts, or mentions PC端/管理后台/数据看板/ECharts/Element Plus. Also trigger on admin-specific features: batch operations, data table, status flow, dashboard statistics.
---

# PC 桌面端开发参考手册

基于 CLAUDE.md PC 端技术栈（Vue 3 + Element Plus + ECharts），整合以下 2 个官方仓库的核心知识，覆盖 PC 用户端与管理后台两个子项目。

---

## 一、仓库与用途

| 仓库 | 用途 | 本项目匹配点 |
|------|------|-------------|
| [element-plus/element-plus](https://github.com/element-plus/element-plus) | Element Plus 官方仓库 | PC 用户端 + 管理后台核心 UI：`ElTable` 数据表格与分页、`ElForm` 表单校验、`ElUpload` 图片上传、`ElDialog` 操作确认弹窗、`ElTag` 状态标签、`ElSelect`/`ElDatePicker` 筛选条件 |
| [apache/echarts](https://github.com/apache/echarts) | Apache ECharts 图表库 | 管理后台数据看板：动物趋势折线图、领养率饼图、用户增长柱状图、救助完成率仪表盘 |

---

## 二、关键代码模式

### 2.1 Element Plus 全量引入

```javascript
// main.js — PC 用户端 & 管理后台
import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/dist/locale/zh-cn.mjs'  // 中文语言包

const app = createApp(App)
app.use(ElementPlus, { locale: zhCn })
app.mount('#app')
```

### 2.2 ElTable 数据表格 + 分页（管理后台核心模式）

```vue
<template>
  <div class="admin-table-page">
    <!-- 搜索筛选栏 -->
    <el-form :inline="true" :model="queryForm" class="search-bar">
      <el-form-item label="状态">
        <el-select v-model="queryForm.status" placeholder="全部" clearable @change="handleSearch">
          <el-option label="待审核" value="待审核" />
          <el-option label="审核通过" value="审核通过" />
          <el-option label="已拒绝" value="已拒绝" />
        </el-select>
      </el-form-item>
      <el-form-item label="关键词">
        <el-input v-model="queryForm.keyword" placeholder="搜索..." clearable @clear="handleSearch" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 数据表格 -->
    <el-table
      :data="tableData"
      v-loading="loading"
      border
      stripe
      style="width: 100%"
      empty-text="暂无数据"
    >
      <el-table-column prop="id" label="申请编号" width="80" />
      <el-table-column prop="animalName" label="动物名称" min-width="120" />
      <el-table-column prop="applicantName" label="申请人" width="100" />
      <el-table-column prop="phone" label="联系电话" width="130" />
      <el-table-column label="申请时间" width="160">
        <template #default="{ row }">{{ formatDate(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusTagType(row.status)">{{ row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" size="small" @click="handleView(row)">查看</el-button>
          <el-button
            v-if="row.status === '待审核'"
            type="success"
            size="small"
            @click="handleReview(row, '审核通过')"
          >通过</el-button>
          <el-button
            v-if="row.status === '待审核'"
            type="danger"
            size="small"
            @click="handleReview(row, '已拒绝')"
          >拒绝</el-button>
        </template>
      </el-table-column>
    </el-table>

    <!-- 分页 -->
    <el-pagination
      v-model:current-page="pagination.page"
      v-model:page-size="pagination.size"
      :page-sizes="[10, 20, 50, 100]"
      :total="pagination.total"
      layout="total, sizes, prev, pager, next, jumper"
      @size-change="handleSearch"
      @current-change="handleSearch"
    />
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { formatDate } from '@/utils/date'
import { getAdoptionListApi } from '@/api/adoption'

const loading = ref(false)
const tableData = ref([])
const queryForm = reactive({ status: '', keyword: '' })

const pagination = reactive({ page: 1, size: 20, total: 0 })

async function handleSearch() {
  loading.value = true
  try {
    const res = await getAdoptionListApi({
      ...queryForm,
      page: pagination.page,
      size: pagination.size,
    })
    tableData.value = res.data.records
    pagination.total = res.data.total
  } finally {
    loading.value = false
  }
}

function statusTagType(status) {
  return {
    '待审核': 'warning',
    '审核通过': 'success',
    '已拒绝': 'danger',
    '已签署协议': '',
  }[status] || 'info'
}

function handleReset() {
  queryForm.status = ''
  queryForm.keyword = ''
  handleSearch()
}
</script>
```

### 2.3 ElDialog 审核弹窗

```vue
<template>
  <el-dialog
    v-model="dialogVisible"
    :title="`审核 - ${reviewAction}`"
    width="500px"
    @close="resetForm"
  >
    <el-form ref="formRef" :model="reviewForm" :rules="reviewRules">
      <el-form-item label="审核结果">
        <el-tag :type="reviewAction === '审核通过' ? 'success' : 'danger'">
          {{ reviewAction }}
        </el-tag>
      </el-form-item>
      <el-form-item
        v-if="reviewAction === '已拒绝'"
        label="拒绝原因"
        prop="comment"
      >
        <el-input
          v-model="reviewForm.comment"
          type="textarea"
          :rows="3"
          placeholder="请填写拒绝原因（必填）"
        />
      </el-form-item>
      <el-form-item v-if="reviewAction === '审核通过'" label="审核意见">
        <el-input v-model="reviewForm.comment" type="textarea" :rows="3" placeholder="选填" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" @click="submitReview" :loading="submitting">
        确认{{ reviewAction }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { reviewAdoptionApi } from '@/api/adoption'

const dialogVisible = ref(false)
const submitting = ref(false)
const currentRow = ref(null)
const reviewAction = ref('')
const reviewForm = reactive({ comment: '' })

const reviewRules = computed(() => ({
  comment: reviewAction.value === '已拒绝'
    ? [{ required: true, message: '拒绝原因不能为空', trigger: 'blur' }]
    : [],
}))

async function submitReview() {
  // 校验...
  await reviewAdoptionApi(currentRow.value.id, {
    status: reviewAction.value,
    comment: reviewForm.comment,
  })
  dialogVisible.value = false
  emit('refresh')
}
</script>
```

### 2.4 ElUpload 图片上传（管理端动物新增/编辑）

```vue
<template>
  <el-upload
    v-model:file-list="fileList"
    action="/api/admin/upload"
    :headers="{ Authorization: `Bearer ${getToken()}` }"
    list-type="picture-card"
    accept=".jpg,.jpeg,.png,.webp"
    :before-upload="beforeUpload"
    :on-success="onUploadSuccess"
    :on-error="onUploadError"
    :limit="6"
    multiple
  >
    <el-icon><Plus /></el-icon>
  </el-upload>
</template>

<script setup>
import { ref } from 'vue'
import { getToken } from '@/utils/auth'

const fileList = ref([])

function beforeUpload(file) {
  const validTypes = ['image/jpeg', 'image/jpg', 'image/png', 'image/webp']
  const isValidType = validTypes.includes(file.type)
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isValidType) {
    ElMessage.error('仅支持 jpg/jpeg/png/webp 格式')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('单张图片不能超过 5MB')
    return false
  }
  return true
}

function onUploadSuccess(response) {
  // response.data 为返回的图片 URL
  fileList.value.push({ url: response.data, status: 'success' })
}
</script>
```

### 2.5 ElPagination 分页组件

```vue
<template>
  <div class="pagination-wrapper">
    <el-pagination
      v-model:current-page="currentPage"
      v-model:page-size="pageSize"
      :page-sizes="[10, 20, 50]"
      :total="total"
      layout="total, sizes, prev, pager, next, jumper"
      background
      @size-change="handlePageChange"
      @current-change="handlePageChange"
    />
  </div>
</template>
```

### 2.6 ECharts 数据统计看板（管理后台 Dashboard）

```javascript
// utils/chart-options.js
import * as echarts from 'echarts'

// 动物数量趋势折线图
export function getAnimalTrendOption(data) {
  return {
    title: { text: '动物数量趋势', left: 'center' },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: data.dates },
    yAxis: { type: 'value', name: '数量' },
    series: [
      { name: '猫', type: 'line', data: data.cats, smooth: true },
      { name: '狗', type: 'line', data: data.dogs, smooth: true },
      { name: '其他', type: 'line', data: data.others, smooth: true },
    ],
    legend: { bottom: 10 },
    grid: { left: 50, right: 30, bottom: 60, top: 60 },
  }
}

// 领养率饼图
export function getAdoptionRateOption(rate) {
  return {
    title: { text: '领养成功率', left: 'center' },
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      data: [
        { value: rate.adopted, name: '已领养', itemStyle: { color: '#67c23a' } },
        { value: rate.pending, name: '待领养', itemStyle: { color: '#e6a23c' } },
      ],
      label: { formatter: '{b}\n{d}%' },
    }],
  }
}

// 用户增长柱状图
export function getUserGrowthOption(data) {
  return {
    title: { text: '用户增长趋势', left: 'center' },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: data.months },
    yAxis: { type: 'value', name: '新增用户' },
    series: [{
      name: '新增用户',
      type: 'bar',
      data: data.counts,
      itemStyle: { color: '#409eff', borderRadius: [4, 4, 0, 0] },
    }],
    grid: { left: 50, right: 30, bottom: 40, top: 60 },
  }
}

// 救助完成率仪表盘
export function getRescueCompletionOption(rate) {
  return {
    title: { text: '救助完成率', left: 'center' },
    series: [{
      type: 'gauge',
      startAngle: 210,
      endAngle: -30,
      min: 0,
      max: 100,
      pointer: { show: true },
      progress: { show: true, width: 8 },
      data: [{ value: rate, name: '完成率' }],
      detail: { valueAnimation: true, formatter: '{value}%' },
    }],
  }
}
```

```vue
<!-- views/admin/dashboard/index.vue — 数据看板页面 -->
<template>
  <div class="dashboard">
    <el-row :gutter="20">
      <!-- 统计卡片 -->
      <el-col :span="6">
        <el-statistic title="动物总数" :value="stats.animalCount" />
      </el-col>
      <el-col :span="6">
        <el-statistic title="待审核申请" :value="stats.pendingAdoption" />
      </el-col>
      <el-col :span="6">
        <el-statistic title="待处理救助" :value="stats.pendingRescue" />
      </el-col>
      <el-col :span="6">
        <el-statistic title="注册用户" :value="stats.userCount" />
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="12">
        <div ref="trendChartRef" style="height: 350px" />
      </el-col>
      <el-col :span="12">
        <div ref="pieChartRef" style="height: 350px" />
      </el-col>
    </el-row>
    <el-row :gutter="20" style="margin-top: 20px">
      <el-col :span="12">
        <div ref="userChartRef" style="height: 350px" />
      </el-col>
      <el-col :span="12">
        <div ref="gaugeChartRef" style="height: 350px" />
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import * as echarts from 'echarts'
import { getDashboardStatsApi } from '@/api/admin'
import { getAnimalTrendOption, getAdoptionRateOption, getUserGrowthOption, getRescueCompletionOption } from '@/utils/chart-options'

const trendChartRef = ref(null)
const pieChartRef = ref(null)
const userChartRef = ref(null)
const gaugeChartRef = ref(null)

let charts = []

onMounted(async () => {
  const res = await getDashboardStatsApi()
  const data = res.data

  charts.push(echarts.init(trendChartRef.value))
  charts[0].setOption(getAnimalTrendOption(data.animalTrend))

  charts.push(echarts.init(pieChartRef.value))
  charts[1].setOption(getAdoptionRateOption(data.adoptionRate))

  charts.push(echarts.init(userChartRef.value))
  charts[2].setOption(getUserGrowthOption(data.userGrowth))

  charts.push(echarts.init(gaugeChartRef.value))
  charts[3].setOption(getRescueCompletionOption(data.rescueRate))
})

onUnmounted(() => {
  charts.forEach(c => c.dispose())
})
</script>
```

### 2.7 ElForm 表单校验（动物新增/编辑）

```vue
<template>
  <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
    <el-form-item label="动物名称" prop="name">
      <el-input v-model="form.name" placeholder="请输入动物名称" />
    </el-form-item>
    <el-form-item label="物种" prop="species">
      <el-select v-model="form.species" placeholder="请选择物种">
        <el-option label="猫" value="猫" />
        <el-option label="狗" value="狗" />
        <el-option label="其他" value="其他" />
      </el-select>
    </el-form-item>
    <el-form-item label="品种" prop="breed">
      <el-input v-model="form.breed" placeholder="如：中华田园猫、金毛等" />
    </el-form-item>
    <el-form-item label="健康状况" prop="healthStatus">
      <el-input v-model="form.healthStatus" type="textarea" :rows="3" />
    </el-form-item>
    <el-form-item label="绝育情况" prop="sterilized">
      <el-radio-group v-model="form.sterilized">
        <el-radio value="是">已绝育</el-radio>
        <el-radio value="否">未绝育</el-radio>
      </el-radio-group>
    </el-form-item>
    <el-form-item label="疫苗情况" prop="vaccinated">
      <el-radio-group v-model="form.vaccinated">
        <el-radio value="是">已接种</el-radio>
        <el-radio value="否">未接种</el-radio>
      </el-radio-group>
    </el-form-item>
    <el-form-item label="动物图片">
      <el-upload v-model:file-list="form.images" action="/api/admin/upload" list-type="picture-card" />
    </el-form-item>
    <el-form-item>
      <el-button type="primary" @click="handleSubmit">提交</el-button>
      <el-button @click="handleReset">重置</el-button>
    </el-form-item>
  </el-form>
</template>

<script setup>
const rules = {
  name: [{ required: true, message: '请输入动物名称', trigger: 'blur' }],
  species: [{ required: true, message: '请选择物种', trigger: 'change' }],
  breed: [{ required: true, message: '请输入品种', trigger: 'blur' }],
  healthStatus: [{ required: true, message: '请填写健康状况', trigger: 'blur' }],
}
</script>
```

### 2.8 状态标签颜色映射

```javascript
// utils/status.js

// 动物状态
export const animalStatusMap = {
  '待领养': 'success',
  '已领养': 'info',
}

// 领养申请状态
export const adoptionStatusMap = {
  '待审核': 'warning',
  '审核通过': 'success',
  '已拒绝': 'danger',
  '已签署协议': '',
}

// 救助状态
export const rescueStatusMap = {
  '待处理': 'warning',
  '处理中': '',
  '已救助': 'success',
  '已结案': 'info',
  '无法处理': 'danger',
}
```

---

## 三、PC 端特有约束

1. **管理端路由懒加载**：所有管理端页面使用 `() => import(...)`，按模块分组（动物管理/领养审核/救助管理/用户管理/系统日志）。
2. **权限守卫**：管理端需验证 `role === 'ADMIN'`，非管理员跳转 403 页。
3. **批量操作**：表格支持多选（`el-table-column type="selection"`），配合批量删除/导出。
4. **审核弹窗二次确认**：所有审核操作（通过/拒绝）需弹出 `ElDialog` 填写审核意见后确认。
5. **ECharts 自适应**：窗口 resize 时调用 `chart.resize()`，组件卸载时 `chart.dispose()`。

---

## 四、使用时机

| 开发场景 | 参考章节 |
|---------|---------|
| Element Plus 引入与配置 | 2.1 全量引入 |
| 管理端数据表格 + 筛选 + 分页 | 2.2 ElTable 数据表格 |
| 审核弹窗 + 表单校验 | 2.3 ElDialog 审核弹窗 |
| 图片上传 | 2.4 ElUpload |
| 分页组件 | 2.5 ElPagination |
| 管理端数据看板 | 2.6 ECharts 图表 |
| 表单校验 | 2.7 ElForm |
| 状态标签颜色 | 2.8 状态标签映射 |
| 管理端特有约束检查 | 三、PC 端特有约束 |