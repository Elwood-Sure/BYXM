<template>
  <div class="volunteer-work-page">
    <el-page-header @back="$router.back()" class="page-header">
      <template #content>工作人员工作台</template>
    </el-page-header>

    <el-alert type="info" :closable="false" show-icon title="您已通过志愿者申请，可参与家访等派遣任务。" class="tip" />

    <el-tabs v-model="tab" @tab-change="load">
      <el-tab-pane label="我的任务" name="my">
        <el-table :data="myRows" v-loading="loading" stripe>
          <el-table-column prop="animalName" label="动物" width="120">
            <template #default="{ row }">{{ row.animalName || ('动物#' + row.animalId) }}</template>
          </el-table-column>
          <el-table-column label="家访时间" width="170">
            <template #default="{ row }">{{ fmtTime(row.visitTime) }}</template>
          </el-table-column>
          <el-table-column prop="address" label="地址" />
          <el-table-column label="操作" width="180">
            <template #default="{ row }">
              <template v-if="canReport(row)">
                <el-button size="small" type="success" @click="onResult(row, true)">投通过</el-button>
                <el-button size="small" type="danger" @click="onResult(row, false)">投不通过</el-button>
              </template>
              <el-tag v-else-if="row._role === '主责'" type="primary">主责</el-tag>
              <el-tag v-else type="success">已报名</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
      <el-tab-pane label="可参加的家访" name="open">
        <el-table :data="openList" v-loading="loading" stripe>
          <el-table-column prop="animalName" label="动物" width="120">
            <template #default="{ row }">{{ row.animalName || ('动物#' + row.animalId) }}</template>
          </el-table-column>
          <el-table-column label="家访时间" width="170">
            <template #default="{ row }">{{ fmtTime(row.visitTime) }}</template>
          </el-table-column>
          <el-table-column prop="shelterLocation" label="救助点">
            <template #default="{ row }">{{ row.shelterLocation || row.address || '—' }}</template>
          </el-table-column>
          <el-table-column label="操作" width="140">
            <template #default="{ row }">
              <el-button v-if="row.isAssignee" size="small" disabled>主责</el-button>
              <el-button v-else-if="row.signed" size="small" @click="onCancel(row)">取消报名</el-button>
              <el-button v-else type="primary" size="small" @click="onJoin(row)">报名参加</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </div>

    <el-dialog v-model="voteVisible" :title="votePassed ? '家访通过 · 填写意见' : '家访不通过 · 填写原因'" width="480px">
      <el-input v-model="voteNote" type="textarea" :rows="4"
        :placeholder="votePassed ? '家访意见（可选）' : '请填写不通过原因（必填），例如：居住空间不足 / 家人不同意'" />
      <template #footer>
        <el-button @click="voteVisible = false">取消</el-button>
        <el-button :type="votePassed ? 'success' : 'danger'" @click="submitVote">提交投票</el-button>
      </template>
    </el-dialog>

</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/api/request'

const tab = ref('my')
const loading = ref(false)
const myAssigned = ref([])
const myJoined = ref([])
const openList = ref([])

const myRows = computed(() => [
  ...myAssigned.value.map((x) => ({ ...x, _role: '主责' })),
  ...myJoined.value.map((x) => ({ ...x, _role: '报名' }))
])

function canReport(item) {
  return item.status === '家访中'
}

const voteVisible = ref(false)
const votePassed = ref(true)
const voteRow = ref(null)
const voteNote = ref('')

function onResult(row, passed) {
  voteRow.value = row
  votePassed.value = passed
  voteNote.value = ''
  voteVisible.value = true
}

async function submitVote() {
  if (!votePassed.value && !voteNote.value.trim()) {
    ElMessage.warning('不通过必须填写原因')
    return
  }
  try {
    const res = await request.post(`/api/home-visits/${voteRow.value.applyId}/result`, {
      passed: votePassed.value,
      note: voteNote.value
    })
    if (res.code === 200) {
      ElMessage.success(votePassed.value ? '已投票：通过' : '已投票：不通过')
      voteVisible.value = false
      load()
    }
  } catch (e) {}
}

function fmtTime(t) {
  if (!t) return '时间待定'
  return String(t).replace('T', ' ').slice(0, 16)
}

async function load() {
  loading.value = true
  try {
    if (tab.value === 'my') {
      const res = await request.get('/api/home-visits/my')
      if (res.code === 200) {
        myAssigned.value = res.data?.assigned || []
        myJoined.value = res.data?.joined || []
      }
    } else {
      const res = await request.get('/api/home-visits/open', { params: { page: 1, size: 50 } })
      if (res.code === 200) openList.value = res.data?.records || []
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

async function onJoin(row) {
  try {
    const res = await request.post(`/api/home-visits/${row.applyId}/signup`)
    if (res.code === 200) {
      ElMessage.success('报名成功')
      load()
    }
  } catch (e) {}
}

async function onCancel(row) {
  try {
    const res = await request.delete(`/api/home-visits/${row.applyId}/signup`)
    if (res.code === 200) {
      ElMessage.success('已取消报名')
      load()
    }
  } catch (e) {}
}

onMounted(load)
</script>

<style scoped>
.volunteer-work-page { padding: 20px; }
.page-header { margin-bottom: 16px; }
.tip { margin-bottom: 16px; }
</style>
