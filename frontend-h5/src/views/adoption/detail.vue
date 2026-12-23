<template>
  <div class="page">
    <van-nav-bar title="申请详情" left-text="返回" left-arrow @click-left="$router.back()" placeholder />

    <div v-if="loading" class="status-container">
      <van-loading type="spinner" size="32" />
      <p>加载中...</p>
    </div>

    <div v-else-if="error" class="status-container">
      <van-empty description="加载失败，请稍后重试">
        <van-button type="primary" size="small" @click="fetchDetail">重试</van-button>
      </van-empty>
    </div>

    <div v-else-if="detail" class="detail-container">
      <!-- 状态卡片 -->
      <div class="status-card">
        <van-tag :type="statusTagType(detail.status)" size="medium">{{ displayStatus(detail.status) }}</van-tag>
      </div>

      <!-- 流程进度 -->
      <div class="detail-section">
        <h4>流程进度</h4>
        <div class="flow-steps">
          <div v-for="(s, i) in flowSteps" :key="s" class="flow-step" :class="stepClass(i)">
            <span class="dot"></span>
            <span class="label">{{ s }}</span>
          </div>
        </div>
      </div>

      <!-- 申请人信息 -->
      <van-cell-group inset class="detail-group">
        <van-cell title="申请人" :value="detail.applicantName || '-'" />
        <van-cell title="联系电话" :value="detail.phone || '-'" />
        <van-cell title="邮箱" :value="detail.email || '-'" />
        <van-cell title="居住地址" :value="detail.address || '-'" />
        <van-cell title="住房类型" :value="detail.housingType || '-'" />
        <van-cell title="养宠经验" :value="detail.hasExperience || '-'" />
      </van-cell-group>

      <!-- 动物信息 -->
      <van-cell-group inset class="detail-group">
        <van-cell title="动物ID" :value="detail.animalId ? `#${detail.animalId}` : '-'" />
      </van-cell-group>

      <!-- 申请理由 -->
      <div class="detail-section">
        <h4>申请理由</h4>
        <p class="reason-text">{{ detail.reason || '无' }}</p>
      </div>

      <!-- 审核意见 -->
      <div class="detail-section" v-if="detail.reviewComment || detail.reviewTime">
        <h4>审核意见</h4>
        <p class="reason-text">{{ detail.reviewComment || '无' }}</p>
        <p class="review-time" v-if="detail.reviewTime">审核时间：{{ formatDateTime(detail.reviewTime) }}</p>
      </div>

      <!-- 提交时间 -->
      <div class="detail-section">
        <p class="submit-time">提交时间：{{ formatDateTime(detail.createTime) }}</p>
      </div>

      <!-- 家访通过：签署领养协议 -->
      <div class="action-footer" v-if="detail.status === '家访通过'">
        <van-button round block type="primary" @click="signVisible = true">
          在线签署领养协议
        </van-button>
      </div>

      <AgreementSignDialog
        v-model:show="signVisible"
        :applicant-name="detail?.applicantName"
        :submitting="signing"
        @confirm="onSigned"
      />

      <!-- 已签署/已接宠：回访反馈 -->
      <!-- 回访记录（多次） -->
      <div class="detail-section" v-if="detail.status === '已接宠' || detail.status === '回访中' || detail.status === '已完成'">
        <h4>回访记录（{{ followUps.length }}）</h4>
        <div v-if="followUps.length === 0" class="reason-text">暂无回访记录</div>
        <div v-for="(f, i) in followUps" :key="f.id || i" class="fu-item">
          <div class="fu-head">
            <van-tag size="small" type="primary">{{ f.followType || '线上回访' }}</van-tag>
            <van-tag size="small" :type="f.result === '异常' ? 'danger' : (f.result === '一般' ? 'warning' : 'success')">{{ f.result || '良好' }}</van-tag>
            <span class="fu-time">{{ formatDateTime(f.createTime) }}</span>
          </div>
          <p class="fu-note">{{ f.note }}</p>
          <div v-if="f.images" class="fu-imgs">
            <img v-for="(img, idx) in String(f.images).split(',')" :key="idx" :src="assetUrl(img)" class="fu-img" />
          </div>
        </div>
      </div>

      <div class="detail-section" v-if="detail.status === '已接宠' || detail.status === '回访中'">
        <h4>填写回访反馈</h4>
        <van-field v-model="followType" is-link readonly label="回访方式" placeholder="选择方式" @click="showType = true" />
        <van-field v-model="followResult" is-link readonly label="回访结论" placeholder="选择结论" @click="showResult = true" />
        <van-field v-model="followNote" type="textarea" rows="3" placeholder="请填写宠物近况（饮食、健康、适应情况）" />
        <van-button round block type="success" style="margin-top:12px" :loading="following" @click="handleFollowUp">
          提交本次回访
        </van-button>
      </div>

      <van-popup v-model:show="showType" position="bottom">
        <van-picker :columns="followTypeOptions" @confirm="onTypeConfirm" @cancel="showType = false" />
      </van-popup>
      <van-popup v-model:show="showResult" position="bottom">
        <van-picker :columns="followResultOptions" @confirm="onResultConfirm" @cancel="showResult = false" />
      </van-popup>

      <!-- 待签约提示 -->
      <div class="detail-section" v-if="detail.status === '家访通过'">
        <h4>待签约</h4>
        <p class="reason-text">家访已通过，请在线签署领养协议；签约后由管理端确认接宠时间。</p>
      </div>

      <div class="detail-section" v-if="detail.status === '已签署协议'">
        <h4>待接宠</h4>
        <p class="reason-text">协议已签署，等待管理端确认接宠。请保持电话畅通。</p>
      </div>

      <div class="detail-section" v-if="detail.status === '已接宠'">
        <h4>待回访</h4>
        <p class="reason-text">接宠成功。可提交回访反馈，工作人员将跟进宠物适应情况。</p>
      </div>

      <!-- 归档信息 -->
      <div class="detail-section" v-if="detail.status === '已完成'">
        <h4>归档信息</h4>
        <van-cell-group inset>
          <van-cell title="回访结论">
            <template #value>
              <van-tag :type="detail.archiveResult === '异常' ? 'danger' : (detail.archiveResult === '一般' ? 'warning' : 'success')">
                {{ detail.archiveResult || '良好' }}
              </van-tag>
            </template>
          </van-cell>
          <van-cell title="归档备注" :value="detail.reviewComment || '已归档'" />
          <van-cell v-if="detail.followUpTime" title="最近回访" :value="formatDateTime(detail.followUpTime)" />
        </van-cell-group>
      </div>

      <!-- 家访意见 / 未通过原因 -->
      <div class="detail-section" v-if="detail.visitNote || detail.status === '已拒绝'">
        <h4>{{ detail.status === '已拒绝' ? '未通过原因' : '家访意见' }}</h4>
        <p class="reason-text">{{ detail.visitNote || detail.reviewComment || '未填写' }}</p>
        <van-button
          v-if="detail.status === '已拒绝'"
          round
          block
          type="primary"
          style="margin-top:12px"
          @click="goReapply"
        >重新申请这只动物</van-button>
      </div>

      <!-- 撤回按钮（仅待审核状态显示） -->
      <div class="action-footer" v-if="detail.status === '待审核'">
        <van-button round block type="danger" :loading="canceling" @click="handleCancel">
          撤回申请
        </van-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showDialog, showSuccessToast, showConfirmDialog, showToast } from 'vant'
import request from '@/api/request'
import { getAdoptionDetail, cancelAdoption, userSignAgreementApi, submitFollowUpApi } from '@/api/adoption'
import AgreementSignDialog from '@/components/AgreementSignDialog.vue'
import { formatDateTime } from '@/utils/format'
import { assetUrl } from '@/utils/assetUrl'

const route = useRoute()
const router = useRouter()
const id = route.params.id

const detail = ref(null)
const loading = ref(false)
const error = ref(false)
const canceling = ref(false)
const signing = ref(false)
const signVisible = ref(false)
const following = ref(false)
const followNote = ref('')
const followUps = ref([])
const followType = ref('线上回访')
const followResult = ref('良好')
const showType = ref(false)
const showResult = ref(false)
const followTypeOptions = [
  { text: '线上回访', value: '线上回访' },
  { text: '实地回访', value: '实地回访' }
]
const followResultOptions = [
  { text: '良好', value: '良好' },
  { text: '一般', value: '一般' },
  { text: '异常', value: '异常' }
]

const FLOW = ['待审核', '审核通过', '家访中', '待签约', '已签署协议', '已接宠', '回访中', '已完成']
const flowSteps = FLOW

function displayStatus(s) {
  return s === '家访通过' ? '待签约' : s
}

function stepClass(i) {
  const cur = detail.value?.status
  const curLabel = displayStatus(cur)
  // 已拒绝/已撤回不点亮后续
  if (cur === '已拒绝' || cur === '已撤回') {
    return i === 0 ? 'done' : ''
  }
  const curIdx = FLOW.indexOf(curLabel)
  if (curIdx < 0) return ''
  if (i < curIdx) return 'done'
  if (i === curIdx) return 'active'
  return ''
}

function statusTagType(status) {
  if (status === '审核通过' || status === '家访通过' || status === '已签署协议' || status === '已完成') return 'success'
  if (status === '已拒绝') return 'danger'
  if (status === '已撤回') return 'warning'
  return 'primary'
}

async function fetchDetail() {
  loading.value = true
  error.value = false
  try {
    const res = await getAdoptionDetail(id)
    if (res.code === 200) {
      detail.value = res.data
      loadFollowUps()
    }
  } catch {
    error.value = true
  } finally {
    loading.value = false
  }
}

async function handleCancel() {
  try {
    await showDialog({
      title: '提示',
      message: '确定要撤回该申请吗？'
    })
  } catch {
    return
  }
  canceling.value = true
  try {
    const res = await cancelAdoption(id)
    if (res.code === 200) {
      showSuccessToast('已撤回申请')
      fetchDetail()
    }
  } catch (error) {
    console.error('撤回失败:', error)
  } finally {
    canceling.value = false
  }
}

async function onSigned(payload) {
  signing.value = true
  try {
    let signatureUrl = ''
    try {
      const blob = await (await fetch(payload.signature)).blob()
      const fd = new FormData()
      fd.append('file', blob, 'signature.png')
      const up = await request.post('/api/user/upload', fd)
      if (up.code === 200 && up.data) {
        signatureUrl = typeof up.data === 'string' ? up.data : (up.data.url || '')
      }
    } catch (e) {
      // 签名图上传失败不阻断签约
    }
    const res = await userSignAgreementApi(id, { signature: signatureUrl, signedAt: payload.signedAt })
    if (res.code === 200) {
      showSuccessToast('协议签署成功')
      signVisible.value = false
      fetchDetail()
    }
  } catch (e) {
  } finally {
    signing.value = false
  }
}

function onTypeConfirm({ selectedValues, selectedOptions }) {
  const v = selectedValues?.[0] ?? selectedOptions?.[0]
  followType.value = (typeof v === 'string' ? v : v?.text) || '线上回访'
  showType.value = false
}

function onResultConfirm({ selectedValues, selectedOptions }) {
  const v = selectedValues?.[0] ?? selectedOptions?.[0]
  followResult.value = (typeof v === 'string' ? v : v?.text) || '良好'
  showResult.value = false
}

async function loadFollowUps() {
  try {
    const res = await request.get(`/api/adoption/${id}/follow-ups`)
    if (res.code === 200) {
      followUps.value = res.data || []
    }
  } catch (e) {
    followUps.value = []
  }
}

async function handleFollowUp() {
  if (!followNote.value.trim()) {
    showToast('请填写回访内容')
    return
  }
  following.value = true
  try {
    const res = await submitFollowUpApi(id, {
      note: followNote.value.trim(),
      images: '',
      followType: followType.value,
      result: followResult.value
    })
    if (res.code === 200) {
      showSuccessToast('回访已提交')
      followNote.value = ''
      fetchDetail()
    }
  } catch (e) {
    // 请求拦截器已提示错误
  } finally {
    following.value = false
  }
}

function goReapply() {
  const animalId = detail.value?.animalId
  if (animalId) {
    router.push(`/adoption/apply/${animalId}`)
  } else {
    router.push('/animals')
  }
}

fetchDetail()
</script>

<style scoped>
.status-container {
  padding: 60px 0;
  text-align: center;
}
.status-container p {
  color: #969799;
  margin-top: 8px;
}
.detail-container {
  padding-bottom: 80px;
}
.fu-item {
  border: 1px solid #ebedf0;
  border-radius: 8px;
  padding: 10px 12px;
  margin-bottom: 8px;
  background: #fff;
}
.fu-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 6px;
}
.fu-time {
  font-size: 12px;
  color: #969799;
}
.fu-note {
  margin: 0;
  font-size: 13px;
  color: #333;
  line-height: 1.6;
}
.fu-imgs {
  margin-top: 8px;
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.fu-img {
  width: 64px;
  height: 64px;
  object-fit: cover;
  border-radius: 4px;
}
.flow-steps {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 12px;
}
.flow-step {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #969799;
}
.flow-step .dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #dcdee0;
}
.flow-step.done { color: #2f6b4f; }
.flow-step.done .dot { background: #2f6b4f; }
.flow-step.active { color: #2f6b4f; font-weight: 600; }
.flow-step.active .dot { background: #2f6b4f; box-shadow: 0 0 0 3px rgba(47,107,79,.2); }
.status-card {
  display: flex;
  justify-content: center;
  padding: 24px 16px;
}
.detail-group {
  margin-top: 12px;
}
.detail-section {
  margin-top: 16px;
  padding: 0 16px;
}
.detail-section h4 {
  font-size: 16px;
  margin: 0 0 8px;
}
.reason-text {
  color: #666;
  line-height: 1.6;
  font-size: 14px;
  margin: 0;
  padding: 12px;
  background: #f7f8fa;
  border-radius: 8px;
}
.review-time,
.submit-time {
  font-size: 12px;
  color: #969799;
  margin-top: 8px;
}
.action-footer {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 12px 16px;
  background: #fff;
  box-shadow: 0 -2px 8px rgba(0, 0, 0, 0.06);
}
</style>
