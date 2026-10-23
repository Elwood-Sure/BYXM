<template>
  <div class="adoption-management">
    <h2 class="page-title">领养审核</h2>

    <el-card shadow="never" class="search-card">
      <SearchForm :form="searchForm" @search="handleSearch" @reset="handleReset">
        <el-form-item label="关键词">
          <el-input v-model="searchForm.keyword" placeholder="申请人/手机号/动物名称" clearable style="width:200px" />
        </el-form-item>
        <el-form-item label="回访结论">
          <el-select v-model="searchForm.archiveResult" placeholder="全部" clearable style="width:120px" @change="handleSearch">
            <el-option label="良好" value="良好" />
            <el-option label="一般" value="一般" />
            <el-option label="异常" value="异常" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="全部" clearable style="width:140px">
            <el-option label="待审核" value="待审核" />
            <el-option label="审核通过" value="审核通过" />
            <el-option label="已拒绝" value="已拒绝" />
            <el-option label="家访中" value="家访中" />
            <el-option label="家访通过（待签约）" value="家访通过" />
            <el-option label="已签署协议" value="已签署协议" />
            <el-option label="已接宠" value="已接宠" />
            <el-option label="回访中" value="回访中" />
            <el-option label="已完成" value="已完成" />
          </el-select>
        </el-form-item>
      </SearchForm>
    </el-card>

    <el-card shadow="never">
      <div class="table-header">
        <div class="header-right">
          <el-button type="success" :icon="Download" :loading="exportLoading" @click="handleExport">导出</el-button>
        </div>
      </div>

      <el-alert v-if="selectedRows.length > 0" type="info" :closable="false" class="batch-bar">
        <div class="batch-bar-content">
          <span>已选择 <b>{{ selectedRows.length }}</b> 项</span>
          <div class="batch-bar-actions">
            <el-button type="success" @click="handleBatchReview('审核通过')">批量通过</el-button>
            <el-button type="danger" @click="openBatchReject">批量拒绝</el-button>
            <el-button text @click="clearSelection">取消选择</el-button>
          </div>
        </div>
      </el-alert>

      <TableWrap>
      <el-table :data="list" v-loading="loading" stripe style="width:100%"
        ref="tableRef" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" />
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="applicantName" label="申请人" width="120" />
        <el-table-column prop="phone" label="联系电话" width="130" />
        <el-table-column label="申请动物" width="120">
          <template #default="{ row }">{{ row.animalName || '—' }}</template>
        </el-table-column>
        <el-table-column prop="housingType" label="住房类型" width="100" />
        <el-table-column prop="hasExperience" label="养宠经验" width="100" />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)">{{ displayStatus(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="回访结论" width="100">
          <template #default="{ row }">
            <el-tag v-if="row.archiveResult" :type="row.archiveResult === '异常' ? 'danger' : (row.archiveResult === '一般' ? 'warning' : 'success')" size="small">
              {{ row.archiveResult }}
            </el-tag>
            <span v-else>—</span>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="申请时间" width="170" />
        <el-table-column label="操作" width="260">
          <template #default="{ row }">
            <el-button size="small" type="primary" @click="openDetail(row)">详情</el-button>
            <el-button v-if="row.status === '待审核'" size="small" type="success" @click="handleReview(row, '审核通过')">通过</el-button>
            <el-button v-if="row.status === '待审核'" size="small" type="danger" @click="handleReview(row, '已拒绝')">拒绝</el-button>
            <el-button v-if="row.status === '审核通过'" size="small" type="primary" @click="handleVisit(row)">发布家访任务</el-button>
            <el-button v-if="row.status === '家访中'" size="small" type="success" @click="handleVisitResult(row, true)">家访通过</el-button>
            <el-button v-if="row.status === '家访中'" size="small" type="danger" @click="handleVisitResult(row, false)">家访不通过</el-button>
            <el-button v-if="row.status === '已签署协议'" size="small" type="warning" @click="handlePickup(row)">确认接宠</el-button>
            <el-button v-if="row.status === '已接宠' || row.status === '回访中'" size="small" type="success" @click="openFollowUps(row)">回访记录</el-button>
            <el-button v-if="row.status === '已接宠' || row.status === '回访中'" size="small" type="warning" @click="handleArchive(row)">归档结案</el-button>
            <el-button v-if="row.status === '已完成'" size="small" type="info" @click="handleEditArchive(row)">编辑档案</el-button>
          </template>
        </el-table-column>
      </el-table>
      </TableWrap>

      <el-pagination
        v-model:current-page="page" v-model:page-size="size" :total="total"
        :page-sizes="[10, 20, 50]"
        :layout="isMobile ? 'total, prev, pager, next' : 'total, sizes, prev, pager, next, jumper'"
        :small="isMobile"
        @change="fetchList" class="pagination"
      />
    </el-card>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="领养申请详情" :fullscreen="isMobile" :width="isMobile ? '92%' : '650px'">
      <el-descriptions :column="2" border v-if="currentRow">
        <el-descriptions-item label="申请编号" :span="2">{{ currentRow.id }}</el-descriptions-item>
        <el-descriptions-item label="申请人">{{ currentRow.applicantName }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ currentRow.phone }}</el-descriptions-item>
        <el-descriptions-item label="邮箱">{{ currentRow.email || '—' }}</el-descriptions-item>
        <el-descriptions-item label="地址">{{ currentRow.address || '—' }}</el-descriptions-item>
        <el-descriptions-item label="住房类型">{{ currentRow.housingType || '—' }}</el-descriptions-item>
        <el-descriptions-item label="养宠经验">{{ currentRow.hasExperience || '—' }}</el-descriptions-item>
        <el-descriptions-item label="申请动物" :span="2">{{ currentRow.animalName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="领养理由" :span="2">{{ currentRow.reason }}</el-descriptions-item>
        <el-descriptions-item label="当前状态" :span="2">
          <el-tag :type="statusType(currentRow.status)">{{ currentRow.status }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item v-if="currentRow.reviewComment" label="审核意见" :span="2">{{ currentRow.reviewComment }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 审核弹窗 -->
    <el-dialog v-model="reviewVisible" title="领养审核" :fullscreen="isMobile" :width="isMobile ? '92%' : '500px'">
      <el-form :model="reviewForm" :rules="reviewRules" ref="reviewFormRef" label-width="80px">
        <el-form-item label="审核结果" prop="status">
          <el-radio-group v-model="reviewForm.status">
            <el-radio value="审核通过">审核通过</el-radio>
            <el-radio value="已拒绝">已拒绝</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审核意见" prop="comment">
          <el-input v-model="reviewForm.comment" type="textarea" :rows="4" placeholder="请填写审核意见（拒绝时必填）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="reviewLoading" @click="submitReview">确认提交</el-button>
      </template>
    </el-dialog>


    <!-- 安排家访弹窗 -->
    <el-dialog v-model="visitVisible" title="发布家访任务" :fullscreen="isMobile" :width="isMobile ? '92%' : '520px'">
      <el-form :model="visitForm" ref="visitFormRef" label-width="90px">
        <el-form-item label="家访日期" prop="visitTime" required>
          <el-date-picker v-model="visitForm.visitTime" type="datetime" placeholder="选择家访日期时间"
            value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" />
        </el-form-item>
        <el-form-item label="备注" prop="visitNote">
          <el-input v-model="visitForm.visitNote" type="textarea" :rows="3" placeholder="家访说明（可选）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visitVisible = false">取消</el-button>
        <el-button type="primary" :loading="visitLoading" @click="submitVisit">发布任务</el-button>
      </template>
    </el-dialog>

    <!-- 批量拒绝弹窗 -->
    <el-dialog v-model="batchRejectVisible" title="批量拒绝" :fullscreen="isMobile" :width="isMobile ? '92%' : '500px'">
      <el-form :model="batchRejectForm" :rules="batchRejectRules" ref="batchRejectFormRef" label-width="80px">
        <el-form-item label="拒绝原因" prop="comment">
          <el-input v-model="batchRejectForm.comment" type="textarea" :rows="4" placeholder="请填写拒绝原因（必填）" />
        </el-form-item>
        <div class="batch-tip">本次将批量拒绝 <b>{{ selectedRows.length }}</b> 条申请</div>
      </el-form>
      <template #footer>
        <el-button @click="batchRejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="batchRejectLoading" @click="submitBatchReject">确认拒绝</el-button>
      </template>
    </el-dialog>
  </div>

    <!-- 回访记录 -->
    <el-dialog v-model="fuVisible" title="回访记录" :fullscreen="isMobile" :width="isMobile ? '92%' : '560px'">
      <el-empty v-if="!fuList.length" description="暂无回访记录" />
      <div v-for="f in fuList" :key="f.id" class="fu-item">
        <div class="fu-head">
          <el-tag size="small">{{ f.followType || '线上回访' }}</el-tag>
          <span class="fu-time">{{ f.createTime }}</span>
        </div>
        <p class="fu-note">{{ f.note }}</p>
      </div>
      <template #footer>
        <el-button @click="fuVisible = false">关闭</el-button>
      </template>
    </el-dialog>


    <!-- 归档结案 -->
    <el-dialog v-model="archiveVisible" title="归档结案" :width="isMobile ? '92%' : '420px'">
      <el-form label-width="90px">
        <el-form-item label="回访结论">
          <el-radio-group v-model="archiveForm.archiveResult">
            <el-radio value="良好">良好</el-radio>
            <el-radio value="一般">一般</el-radio>
            <el-radio value="异常">异常</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="归档备注">
          <el-input v-model="archiveForm.note" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="archiveVisible = false">取消</el-button>
        <el-button type="primary" @click="archiveRow?.status === '已完成' ? submitEditArchive() : submitArchive()">确认保存</el-button>
      </template>
    </el-dialog>

</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Download } from '@element-plus/icons-vue'
import { getAdoptionListApi, reviewAdoptionApi, signAdoptionApi, batchReviewAdoptionsApi, exportAdoptionsApi, scheduleVisitApi, visitResultApi, pickupAdoptionApi, completeAdoptionApi } from '@/api/adoption'
import { getAdminVolunteersApi } from '@/api/volunteer'
import { useMobile } from '@/composables/useMobile'
import { downloadBlob } from '@/utils/download'
import SearchForm from '@/components/SearchForm.vue'
import TableWrap from '@/components/TableWrap.vue'

const { isMobile } = useMobile()

const loading = ref(false)
const exportLoading = ref(false)
const list = ref([])
const page = ref(1)
const size = ref(10)
const total = ref(0)

// 多选相关
const tableRef = ref(null)
const selectedRows = ref([])

function displayStatus(s) { return s === '家访通过' ? '待签约' : s }

const handleSelectionChange = (selection) => {
  selectedRows.value = selection
}

const clearSelection = () => {
  tableRef.value?.clearSelection()
}

const searchForm = reactive({
  archiveResult: '',
  keyword: '',
  status: ''
})

const fetchList = async () => {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (searchForm.keyword) params.keyword = searchForm.keyword
    if (searchForm.status) params.status = searchForm.status
  if (searchForm.archiveResult) params.archiveResult = searchForm.archiveResult
    const res = await getAdoptionListApi(params)
    if (res.code === 200) {
      list.value = res.data.records
      total.value = res.data.total
    }
  } catch (e) {
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  page.value = 1
  fetchList()
}

const handleReset = () => {
  searchForm.keyword = ''
  searchForm.status = ''
  page.value = 1
  fetchList()
}

const statusType = (status) => {
  const map = { '待审核': 'warning', '审核通过': 'success', '家访中': 'warning', '家访通过': 'primary', '已签署协议': '', '已接宠': 'success', '回访中': 'warning', '已完成': 'success', '已拒绝': 'danger', '已撤回': 'info' }
  return map[status] || 'info'
}

const detailVisible = ref(false)
const currentRow = ref(null)
const openDetail = (row) => {
  currentRow.value = row
  detailVisible.value = true
}

const reviewVisible = ref(false)
const reviewLoading = ref(false)
const reviewTarget = ref(null)
const reviewFormRef = ref(null)
const reviewForm = reactive({ status: '', comment: '' })
const reviewRules = {
  status: [{ required: true, message: '请选择审核结果', trigger: 'change' }]
}

const handleReview = (row, status) => {
  if (status === '已拒绝') {
    reviewForm.status = '已拒绝'
    reviewForm.comment = ''
    reviewTarget.value = row
    reviewVisible.value = true
  } else {
    ElMessageBox.confirm('确认通过此领养申请？通过后动物状态将变为"已领养"', '提示')
      .then(() => submitDirect(row.id, '审核通过'))
      .catch(() => {})
  }
}

const submitDirect = async (id, status) => {
  try {
    await reviewAdoptionApi(id, { status, comment: '' })
    ElMessage.success('审核通过')
    fetchList()
  } catch (e) {
  }
}

const submitReview = async () => {
  if (!reviewFormRef.value) return
  await reviewFormRef.value.validate(async (valid) => {
    if (!valid) return
    if (reviewForm.status === '已拒绝' && !reviewForm.comment) {
      ElMessage.warning('拒绝时必须填写审核意见')
      return
    }
    reviewLoading.value = true
    try {
      await reviewAdoptionApi(reviewTarget.value.id, {
        status: reviewForm.status,
        comment: reviewForm.comment
      })
      ElMessage.success('审核操作成功')
      reviewVisible.value = false
      fetchList()
    } catch (e) {
    } finally {
      reviewLoading.value = false
    }
  })
}

const handleSign = (row) => {
  ElMessageBox.confirm('确认签署此领养协议？签署后状态将变为"已签署协议"', '签署协议确认')
    .then(async () => {
      try {
        await signAdoptionApi(row.id)
        ElMessage.success('协议签署成功')
        fetchList()
      } catch (e) {
      }
    })
    .catch(() => {})
}


// ---------- 家访 / 接宠 / 完成 ----------
const visitVisible = ref(false)
const visitLoading = ref(false)
const visitTarget = ref(null)
const visitFormRef = ref(null)
const visitForm = reactive({ assigneeId: null, visitTime: '', visitNote: '' })
const staffOptions = ref([])

async function loadStaffOptions() {
  try {
    const res = await getAdminVolunteersApi({ page: 1, size: 100, status: '已通过' })
    const records = res?.data?.records || []
    staffOptions.value = records.map((r) => ({
      userId: r.userId ?? r.id,
      name: r.name || r.username || `用户${r.userId ?? r.id}`
    }))
  } catch (e) {
    staffOptions.value = []
  }
}

const handleVisit = (row) => {
  visitTarget.value = row
  visitForm.assigneeId = null
  visitForm.visitTime = ''
  visitForm.visitNote = ''
  visitVisible.value = true
}

const submitVisit = async () => {
  if (!visitForm.visitTime) {
    ElMessage.warning('请选择家访日期')
    return
  }
  visitLoading.value = true
  try {
    await scheduleVisitApi(visitTarget.value.id, {
      visitTime: visitForm.visitTime,
      visitNote: visitForm.visitNote,
      assigneeId: visitForm.assigneeId
    })
    ElMessage.success('家访任务已发布，等待志愿者报名')
    visitVisible.value = false
    fetchList()
  } catch (e) {
  } finally {
    visitLoading.value = false
  }
}

const handleVisitResult = (row, passed) => {
  const tip = passed ? '确认家访通过？' : '确认家访不通过？不通过将拒绝该申请'
  ElMessageBox.confirm(tip, '家访结果')
    .then(async () => {
      try {
        await visitResultApi(row.id, { passed, note: '' })
        ElMessage.success(passed ? '家访通过' : '已拒绝')
        fetchList()
      } catch (e) {
      }
    })
    .catch(() => {})
}

const handlePickup = (row) => {
  ElMessageBox.confirm('确认接宠？状态将变为「已接宠」', '接宠确认')
    .then(async () => {
      try {
        await pickupAdoptionApi(row.id)
        ElMessage.success('已确认接宠')
        fetchList()
      } catch (e) {
      }
    })
    .catch(() => {})
}

const handleComplete = (row) => {
  ElMessageBox.confirm('确认完成该领养流程？', '完成领养')
    .then(async () => {
      try {
        await completeAdoptionApi(row.id, { note: '' })
        ElMessage.success('领养已完成')
        fetchList()
      } catch (e) {
      }
    })
    .catch(() => {})
}

// ---------- 回访 / 归档 ----------
const fuVisible = ref(false)
const fuList = ref([])
const fuRow = ref(null)

async function openFollowUps(row) {
  fuRow.value = row
  fuVisible.value = true
  fuList.value = []
  try {
    const res = await request.get(`/api/adoption/${row.id}/follow-ups`)
    if (res.code === 200) fuList.value = res.data || []
  } catch (e) {}
}

const archiveVisible = ref(false)
const archiveRow = ref(null)
const archiveForm = ref({ note: '已归档', archiveResult: '良好' })

const handleArchive = (row) => {
  archiveRow.value = row
  archiveForm.value = { note: '已归档', archiveResult: '良好' }
  archiveVisible.value = true
}

async function submitArchive() {
  try {
    await completeAdoptionApi(archiveRow.value.id, {
      note: archiveForm.value.note,
      archiveResult: archiveForm.value.archiveResult
    })
    ElMessage.success('已归档结案')
    archiveVisible.value = false
    fetchList()
  } catch (e) {}
}

function handleEditArchive(row) {
  archiveRow.value = row
  archiveForm.value = {
    note: row.reviewComment || row.visitNote || '',
    archiveResult: row.archiveResult || '良好'
  }
  archiveVisible.value = true
}

async function submitEditArchive() {
  try {
    await request.put(`/api/admin/adoptions/${archiveRow.value.id}/archive`, {
      note: archiveForm.value.note,
      archiveResult: archiveForm.value.archiveResult
    })
    ElMessage.success('档案已更新')
    archiveVisible.value = false
    fetchList()
  } catch (e) {}
}

// ---------- 批量审核 ----------
const batchRejectVisible = ref(false)
const batchRejectLoading = ref(false)
const batchRejectFormRef = ref(null)
const batchRejectForm = reactive({ comment: '' })
const batchRejectRules = {
  comment: [{ required: true, message: '请填写拒绝原因', trigger: 'blur' }]
}

const handleBatchReview = (status) => {
  const ids = selectedRows.value.map(r => r.id)
  if (ids.length === 0) return
  ElMessageBox.confirm(`确认批量通过选中的 ${ids.length} 条领养申请？通过后动物状态将变为"已领养"`, '批量审核确认')
    .then(async () => {
      try {
        await batchReviewAdoptionsApi(ids, status, '')
        ElMessage.success('批量审核通过成功')
        clearSelection()
        fetchList()
      } catch (e) {
      }
    })
    .catch(() => {})
}

const openBatchReject = () => {
  if (selectedRows.value.length === 0) return
  batchRejectForm.comment = ''
  batchRejectVisible.value = true
  batchRejectFormRef.value?.clearValidate()
}

const submitBatchReject = async () => {
  if (!batchRejectFormRef.value) return
  await batchRejectFormRef.value.validate(async (valid) => {
    if (!valid) return
    const ids = selectedRows.value.map(r => r.id)
    batchRejectLoading.value = true
    try {
      await batchReviewAdoptionsApi(ids, '已拒绝', batchRejectForm.comment)
      ElMessage.success('批量拒绝成功')
      batchRejectVisible.value = false
      clearSelection()
      fetchList()
    } catch (e) {
    } finally {
      batchRejectLoading.value = false
    }
  })
}

// ---------- 导出 ----------
const buildExportParams = () => {
  const params = {}
  if (searchForm.keyword) params.keyword = searchForm.keyword
  if (searchForm.status) params.status = searchForm.status
  if (searchForm.archiveResult) params.archiveResult = searchForm.archiveResult
  return params
}

const handleExport = () => {
  ElMessageBox.confirm('确定导出当前筛选条件下的数据吗？', '导出确认')
    .then(async () => {
      exportLoading.value = true
      try {
        const params = buildExportParams()
        const res = await exportAdoptionsApi(params)
        const timestamp = new Date().getTime()
        downloadBlob(res.data, `领养列表_${timestamp}.xlsx`)
        ElMessage.success('导出成功')
      } catch (e) {
      } finally {
        exportLoading.value = false
      }
    })
    .catch(() => {})
}

onMounted(() => fetchList())
</script>

<style scoped>
.page-title { font-size: 20px; color: #303133; margin-bottom: 20px; }
.search-card { margin-bottom: 16px; }
.table-header { display: flex; justify-content: flex-end; margin-bottom: 12px; }
.header-right { display: flex; gap: 10px; }
.pagination { margin-top: 20px; justify-content: flex-end; }
.batch-bar { margin-bottom: 12px; }
.batch-bar-content { display: flex; align-items: center; justify-content: space-between; width: 100%; }
.batch-bar-actions { display: flex; gap: 10px; align-items: center; }
.batch-bar-actions b { color: #2f6b4f; margin: 0 2px; }
.batch-tip { color: #909399; font-size: 13px; margin-top: -4px; }
.batch-tip b { color: #f56c6c; }
@media (max-width: 768px) {
  .page-title { font-size: 17px; margin-bottom: 12px; }
  .search-form :deep(.el-form-item) { margin-bottom: 10px; display: block; }
  .search-form :deep(.el-form-item__content) { width: 100%; }
  .search-form :deep(.el-select) { width: 100% !important; }
  :deep(.el-descriptions__body) { font-size: 13px; }
  :deep(.el-descriptions__table) { table-layout: auto; }
}
.fu-item{border:1px solid #ebeef5;border-radius:6px;padding:8px 10px;margin-bottom:8px}.fu-head{display:flex;justify-content:space-between;margin-bottom:4px}.fu-time{font-size:12px;color:#909399}.fu-note{margin:0}
</style>
