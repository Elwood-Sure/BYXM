<template>
  <div class="message-management">
    <h2 class="page-title">消息管理</h2>

    <el-card shadow="never" class="search-card">
      <el-form inline>
        <el-form-item label="类型">
          <el-select v-model="type" clearable placeholder="全部" style="width:140px" @change="fetchList">
            <el-option label="系统" value="SYSTEM" />
            <el-option label="领养/回访" value="ADOPTION" />
            <el-option label="志愿" value="VOLUNTEER" />
            <el-option label="救助" value="RESCUE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="openSend">发送通知</el-button>
          <el-button @click="fetchList">刷新</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <TableWrap>
        <el-table :data="list" v-loading="loading" stripe>
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="userId" label="用户ID" width="90" />
          <el-table-column prop="type" label="类型" width="110" />
          <el-table-column prop="title" label="标题" min-width="160" />
          <el-table-column prop="content" label="内容" min-width="220" show-overflow-tooltip />
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="row.isRead ? 'info' : 'danger'" size="small">{{ row.isRead ? '已读' : '未读' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="时间" width="170" />
        </el-table>
      </TableWrap>
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @change="fetchList"
        class="pagination"
      />
    </el-card>

    <el-dialog v-model="sendVisible" title="发送系统通知" :width="isMobile ? '92%' : '520px'" :fullscreen="isMobile">
      <el-form :model="sendForm" label-width="90px">
        <el-form-item label="发送范围">
          <el-radio-group v-model="sendForm.all">
            <el-radio :value="true">全部用户</el-radio>
            <el-radio :value="false">指定用户</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="!sendForm.all" label="用户ID">
          <el-input v-model="sendForm.userIdsText" placeholder="多个用逗号分隔，如 2,5" />
        </el-form-item>
        <el-form-item label="标题" required>
          <el-input v-model="sendForm.title" maxlength="50" />
        </el-form-item>
        <el-form-item label="内容" required>
          <el-input v-model="sendForm.content" type="textarea" :rows="4" maxlength="500" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="sendVisible = false">取消</el-button>
        <el-button type="primary" :loading="sending" @click="submitSend">发送</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/api/request'
import TableWrap from '@/components/TableWrap.vue'
import { useMobile } from '@/composables/useMobile'

const { isMobile } = useMobile()
const loading = ref(false)
const list = ref([])
const page = ref(1)
const size = ref(10)
const total = ref(0)
const type = ref('')
const sendVisible = ref(false)
const sending = ref(false)
const sendForm = reactive({ all: true, userIdsText: '', title: '', content: '' })

function openSend() {
  sendForm.all = true
  sendForm.userIdsText = ''
  sendForm.title = ''
  sendForm.content = ''
  sendVisible.value = true
}

async function submitSend() {
  if (!sendForm.title || !sendForm.content) {
    ElMessage.warning('请填写标题和内容')
    return
  }
  const userIds = sendForm.all
    ? []
    : sendForm.userIdsText.split(',').map((s) => Number(s.trim())).filter((n) => n > 0)
  if (!sendForm.all && userIds.length === 0) {
    ElMessage.warning('请填写用户ID')
    return
  }
  sending.value = true
  try {
    const res = await request.post('/api/admin/messages/send', {
      title: sendForm.title,
      content: sendForm.content,
      all: sendForm.all,
      userIds
    })
    if (res.code === 200) {
      ElMessage.success('发送成功')
      sendVisible.value = false
      fetchList()
    }
  } catch (e) {
  } finally {
    sending.value = false
  }
}

async function fetchList() {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (type.value) params.type = type.value
    const res = await request.get('/api/admin/messages', { params })
    if (res.code === 200) {
      list.value = res.data?.records || []
      total.value = res.data?.total || 0
    }
  } catch (e) {
  } finally {
    loading.value = false
  }
}

onMounted(fetchList)
</script>

<style scoped>
.pagination { margin-top: 16px; justify-content: flex-end; }
</style>
