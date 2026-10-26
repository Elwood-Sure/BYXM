<template>
  <div class="animal-health">
    <h2 class="page-title">动物健康与检疫</h2>

    <el-card shadow="never" class="search-card">
      <el-form inline>
        <el-form-item label="动物ID">
          <el-input v-model="animalId" placeholder="可空" style="width:120px" clearable @change="fetchList" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="recordType" clearable placeholder="全部" style="width:120px" @change="fetchList">
            <el-option v-for="t in types" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="openCreate">新增档案</el-button>
          <el-button type="warning" @click="openQuarantine">登记检疫</el-button>
          <el-button @click="fetchList">刷新</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <TableWrap>
        <el-table :data="list" v-loading="loading" stripe>
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="animalId" label="动物ID" width="90" />
          <el-table-column prop="recordType" label="类型" width="100">
            <template #default="{ row }">
              <el-tag size="small">{{ row.recordType }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="result" label="结果" width="100" />
          <el-table-column prop="recordTime" label="时间" width="170" />
          <el-table-column prop="nextTime" label="下次提醒" width="170" />
          <el-table-column prop="operator" label="操作人" width="100" />
          <el-table-column prop="note" label="备注" min-width="180" show-overflow-tooltip />
          <el-table-column label="操作" width="140">
            <template #default="{ row }">
              <el-button size="small" @click="openEdit(row)">编辑</el-button>
              <el-button size="small" type="danger" @click="onDelete(row)">删除</el-button>
            </template>
          </el-table-column>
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

    <!-- 新增/编辑档案 -->
    <el-dialog v-model="formVisible" :title="form.id ? '编辑档案' : '新增档案'" :width="isMobile ? '92%' : '520px'">
      <el-form :model="form" label-width="90px">
        <el-form-item label="动物ID" required>
          <el-input-number v-model="form.animalId" :min="1" style="width:100%" />
        </el-form-item>
        <el-form-item label="类型" required>
          <el-select v-model="form.recordType" style="width:100%">
            <el-option v-for="t in types" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="结果">
          <el-input v-model="form.result" placeholder="如：正常/合格/已完成" />
        </el-form-item>
        <el-form-item label="发生时间">
          <el-date-picker v-model="form.recordTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" />
        </el-form-item>
        <el-form-item label="下次提醒">
          <el-date-picker v-model="form.nextTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%" />
        </el-form-item>
        <el-form-item label="操作人">
          <el-input v-model="form.operator" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.note" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <!-- 检疫登记 -->
    <el-dialog v-model="qVisible" title="登记检疫结果" :width="isMobile ? '92%' : '480px'">
      <el-form :model="qForm" label-width="90px">
        <el-form-item label="动物ID" required>
          <el-input-number v-model="qForm.animalId" :min="1" style="width:100%" />
        </el-form-item>
        <el-form-item label="检疫状态" required>
          <el-radio-group v-model="qForm.quarantineStatus">
            <el-radio value="待检疫">待检疫</el-radio>
            <el-radio value="检疫中">检疫中</el-radio>
            <el-radio value="合格">合格</el-radio>
            <el-radio value="不合格">不合格</el-radio>
            <el-radio value="免检疫">免检疫</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="检疫证号">
          <el-input v-model="qForm.quarantineCertNo" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="qForm.quarantineNote" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="qVisible = false">取消</el-button>
        <el-button type="primary" @click="saveQuarantine">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/api/request'
import TableWrap from '@/components/TableWrap.vue'
import { useMobile } from '@/composables/useMobile'

const { isMobile } = useMobile()
const types = ['疫苗', '驱虫', '体检', '治疗', '检疫', '其他']
const loading = ref(false)
const list = ref([])
const page = ref(1)
const size = ref(10)
const total = ref(0)
const animalId = ref(null)
const recordType = ref('')

const formVisible = ref(false)
const form = reactive({
  id: null,
  animalId: null,
  recordType: '体检',
  result: '',
  recordTime: '',
  nextTime: '',
  operator: '管理员',
  note: ''
})

const qVisible = ref(false)
const qForm = reactive({
  animalId: null,
  quarantineStatus: '待检疫',
  quarantineCertNo: '',
  quarantineNote: ''
})

function openCreate() {
  Object.assign(form, {
    id: null,
    animalId: animalId.value || 1,
    recordType: '体检',
    result: '',
    recordTime: '',
    nextTime: '',
    operator: '管理员',
    note: ''
  })
  formVisible.value = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id,
    animalId: row.animalId,
    recordType: row.recordType,
    result: row.result || '',
    recordTime: row.recordTime || '',
    nextTime: row.nextTime || '',
    operator: row.operator || '',
    note: row.note || ''
  })
  formVisible.value = true
}

async function save() {
  try {
    if (form.id) {
      await request.put(`/api/admin/animal-health/${form.id}`, { ...form })
    } else {
      await request.post('/api/admin/animal-health', { ...form })
    }
    ElMessage.success('已保存')
    formVisible.value = false
    fetchList()
  } catch (e) {}
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm('确认删除该档案？', '提示')
  } catch {
    return
  }
  await request.delete(`/api/admin/animal-health/${row.id}`)
  ElMessage.success('已删除')
  fetchList()
}

function openQuarantine() {
  qForm.animalId = animalId.value || 1
  qForm.quarantineStatus = '待检疫'
  qForm.quarantineCertNo = ''
  qForm.quarantineNote = ''
  qVisible.value = true
}

async function saveQuarantine() {
  try {
    await request.post('/api/admin/animal-health/quarantine', {
      animalId: String(qForm.animalId),
      quarantineStatus: qForm.quarantineStatus,
      quarantineCertNo: qForm.quarantineCertNo,
      quarantineNote: qForm.quarantineNote
    })
    ElMessage.success('检疫已登记')
    qVisible.value = false
    fetchList()
  } catch (e) {}
}

async function fetchList() {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (animalId.value) params.animalId = animalId.value
    if (recordType.value) params.recordType = recordType.value
    const res = await request.get('/api/admin/animal-health', { params })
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
