<template>
  <el-dialog v-model="visible" title="分享" width="420px" center>
    <div class="share-content">
      <!-- 二维码区域 -->
      <div class="qrcode-section">
        <div class="qrcode-box" ref="qrcodeRef">
          <canvas ref="canvasRef" class="qrcode-canvas" :class="{ hidden: !qrcodeLoaded }"></canvas>
          <div v-if="!qrcodeLoaded" class="qrcode-placeholder">
            <el-icon class="is-loading" :size="32"><Loading /></el-icon>
          </div>
        </div>
        <p class="qrcode-tip">扫码分享到微信</p>
      </div>

      <!-- 链接复制 -->
      <div class="link-section">
        <div class="link-label">分享链接</div>
        <div class="link-input-wrapper">
          <el-input :model-value="shareUrl" readonly class="link-input">
            <template #append>
              <el-button :icon="CopyDocument" @click="handleCopy">复制</el-button>
            </template>
          </el-input>
        </div>
      </div>

      <!-- 分享到 -->
      <div class="share-platforms">
        <div class="platforms-label">分享到</div>
        <div class="platform-icons">
          <div class="platform-item" @click="shareToWechat">
            <div class="platform-icon wechat">
              <el-icon><ChatDotRound /></el-icon>
            </div>
            <span>微信</span>
          </div>
          <div class="platform-item" @click="shareToWeibo">
            <div class="platform-icon weibo">
              <el-icon><Share /></el-icon>
            </div>
            <span>微博</span>
          </div>
          <div class="platform-item" @click="shareToQQ">
            <div class="platform-icon qq">
              <el-icon><Service /></el-icon>
            </div>
            <span>QQ</span>
          </div>
        </div>
      </div>
    </div>
  </el-dialog>
</template>

<script setup>
import { ref, watch, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { CopyDocument, Loading, ChatDotRound, Share, Service } from '@element-plus/icons-vue'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  shareUrl: {
    type: String,
    default: ''
  },
  shareTitle: {
    type: String,
    default: '流浪动物救助领养平台'
  },
  shareDesc: {
    type: String,
    default: '快来看看这个吧'
  }
})

const emit = defineEmits(['update:modelValue'])

const visible = ref(props.modelValue)
const canvasRef = ref(null)
const qrcodeLoaded = ref(false)

watch(() => props.modelValue, (val) => {
  visible.value = val
  if (val) {
    // 等 dialog 挂载 canvas 后再画
    nextTick(() => {
      setTimeout(() => generateQRCode(), 50)
    })
  }
})

watch(visible, (val) => {
  emit('update:modelValue', val)
})

async function generateQRCode() {
  if (!props.shareUrl || !canvasRef.value) return
  qrcodeLoaded.value = false
  try {
    const QRCode = (await import('qrcode')).default
    await QRCode.toCanvas(canvasRef.value, props.shareUrl, {
      width: 160,
      margin: 2,
      errorCorrectionLevel: 'M',
      color: {
        dark: '#303133',
        light: '#ffffff'
      }
    })
    qrcodeLoaded.value = true
  } catch (error) {
    console.error('生成二维码失败:', error)
    qrcodeLoaded.value = false
  }
}

async function handleCopy() {
  try {
    await navigator.clipboard.writeText(props.shareUrl)
    ElMessage.success('链接已复制到剪贴板')
  } catch (error) {
    // 降级方案
    const textarea = document.createElement('textarea')
    textarea.value = props.shareUrl
    textarea.style.position = 'fixed'
    textarea.style.opacity = '0'
    document.body.appendChild(textarea)
    textarea.select()
    try {
      document.execCommand('copy')
      ElMessage.success('链接已复制到剪贴板')
    } catch (e) {
      ElMessage.error('复制失败，请手动复制')
    }
    document.body.removeChild(textarea)
  }
}

function shareToWechat() {
  // 微信分享通常需要扫码，这里提示用户扫码
  ElMessage.info('请使用微信扫描上方二维码分享')
}

function shareToWeibo() {
  const url = encodeURIComponent(props.shareUrl)
  const title = encodeURIComponent(props.shareTitle + ' - ' + props.shareDesc)
  window.open(
    `https://service.weibo.com/share/share.php?url=${url}&title=${title}`,
    '_blank',
    'width=600,height=500'
  )
}

function shareToQQ() {
  const url = encodeURIComponent(props.shareUrl)
  const title = encodeURIComponent(props.shareTitle)
  const desc = encodeURIComponent(props.shareDesc)
  window.open(
    `https://connect.qq.com/widget/shareqq/index.html?url=${url}&title=${title}&desc=${desc}`,
    '_blank',
    'width=600,height=500'
  )
}
</script>

<style scoped>
.share-content {
  padding: 10px 0;
}
.qrcode-section {
  text-align: center;
  margin-bottom: 24px;
}
.qrcode-box {
  width: 180px;
  height: 180px;
  margin: 0 auto 12px;
  padding: 10px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
  position: relative;
}
.qrcode-box canvas {
  display: block;
}
.qrcode-box canvas.hidden {
  visibility: hidden;
  position: absolute;
  pointer-events: none;
}
.qrcode-placeholder {
  color: #c0c4cc;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  position: absolute;
  background: #fff;
}
.qrcode-tip {
  margin: 0;
  font-size: 13px;
  color: #909399;
}
.link-section {
  margin-bottom: 24px;
}
.link-label {
  font-size: 14px;
  color: #606266;
  margin-bottom: 8px;
}
.link-input-wrapper {
  width: 100%;
}
.link-input :deep(.el-input__inner) {
  font-size: 13px;
}
.share-platforms {
  margin-top: 20px;
}
.platforms-label {
  font-size: 14px;
  color: #606266;
  margin-bottom: 12px;
}
.platform-icons {
  display: flex;
  justify-content: space-around;
}
.platform-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  transition: transform 0.2s;
}
.platform-item:hover {
  transform: translateY(-2px);
}
.platform-item span {
  font-size: 12px;
  color: #606266;
}
.platform-icon {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 22px;
}
.platform-icon.wechat {
  background: #07c160;
}
.platform-icon.weibo {
  background: #e6162d;
}
.platform-icon.qq {
  background: #12b7f5;
}
</style>
