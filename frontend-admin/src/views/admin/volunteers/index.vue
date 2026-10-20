<template>
  <div>
    <h2 class="page-title">志愿者管理</h2>
    <el-card shadow="never">
      <div class="toolbar">
        <el-select v-model="status" placeholder="全部状态" clearable style="width:140px" @change="fetchList">
          <el-option label="待审核" value="待审核" />
          <el-option label="已通过" value="已通过" />
          <el-option label="已拒绝" value="已拒绝" />
        </el-select>
      </div>
      <el-table :data="list" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="姓名" width="100" />
        <el-table-column prop="phone" label="手机号" width="120" />
        <el-table-column prop="type" label="服务类型" width="100" />
        <el-table-column prop="availableTime" label="可服务时间" width="140" />
        <el-table-column prop="message" label="留言" min-width="160" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="90" />
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <template v-if="row.status === '待审核'">
              <el-button size="small" type="success" @click="review(row, '已通过')">通过</el-button>
              <el-button size="small" type="danger" @click="review(row, '已拒绝')">拒绝</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :layout="isMobile ? 'total, prev, pager, next' : 'total, sizes, prev, pager, next, jumper'"
        class="pagination"
        @change="fetchList"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getAdminVolunteersApi, reviewVolunteerApi } from '@/api/volunteer'
import { useMobile } from '@/composables/useMobile'

const { isMobile } = useMobile()
const list = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const status = ref('')

async function fetchList() {
  loading.value = true
  try {
    const res = await getAdminVolunteersApi({ page: page.value, size: size.value, status: status.value || undefined })
    if (res.code === 200) {
      list.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } finally {
    loading.value = false
  }
}

async function review(row, st) {
  const { value } = await ElMessageBox.prompt(st === '已通过' ? '通过备注（可选）' : '拒绝原因', '审核', {
    inputPlaceholder: '可选'
  }).catch(() => ({ value: null }))
  const res = await reviewVolunteerApi(row.id, { status: st, comment: value })
  if (res.code === 200) {
    ElMessage.success('操作成功')
    fetchList()
  }
}

onMounted(fetchList)
</script>

<style scoped>
.page-title { font-size: 20px; margin-bottom: 16px; }
.toolbar { margin-bottom: 12px; }
.pagination { margin-top: 12px; justify-content: flex-end; }
</style>
