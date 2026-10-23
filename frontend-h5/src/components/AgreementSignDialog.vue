<template>
  <van-popup :show="show" position="bottom" round :style="{ height: '86%' }" @update:show="onClose">
    <div class="sign-dialog">
      <div class="sign-header">
        <span class="title">领养协议电子签</span>
        <van-icon name="cross" @click="onClose(false)" />
      </div>

      <div class="agreement-body">
        <h3>流浪动物领养协议</h3>
        <div class="agreement-text">
          <p>甲方（救助方）：流浪动物救助领养平台</p>
          <p>乙方（领养方）：{{ applicantName || '领养申请人' }}</p>
          <p><strong>一、领养承诺</strong></p>
          <p>1. 乙方承诺为被领养动物提供安全、卫生的居住环境，保证充足的饮水与食物，不得虐待、遗弃或转卖。</p>
          <p>2. 乙方承诺依法办理养犬（猫）相关手续，按时接种疫苗并进行绝育（如未绝育）。</p>
          <p><strong>二、回访与反馈</strong></p>
          <p>1. 乙方同意甲方在领养后进行合理回访（电话、上门或线上），并如实反馈动物健康与生活情况。</p>
          <p>2. 领养后 30 日内，乙方应在平台提交至少一次回访反馈。</p>
          <p><strong>三、违约责任</strong></p>
          <p>1. 若乙方出现虐待、遗弃、非法转卖等行为，甲方有权收回动物并追究相应责任。</p>
          <p>2. 因乙方饲养不当导致动物严重伤害或死亡的，乙方应承担相应责任。</p>
          <p><strong>四、其他</strong></p>
          <p>1. 本协议经乙方在线签名确认后生效，具有与手写签名同等的确认效力。</p>
          <p>2. 电子签名记录（含时间戳）将保存于平台作为签约凭证。</p>
          <p>3. 未尽事宜由双方协商解决；协商不成可向平台所在地人民法院提起诉讼。</p>
        </div>
      </div>

      <div class="sign-area">
        <div class="sign-label">请在下方手写签名（请签署本人姓名）</div>
        <div class="canvas-wrap">
          <canvas ref="canvasRef" width="600" height="220"
            @mousedown="startDraw" @mousemove="moveDraw" @mouseup="endDraw" @mouseleave="endDraw"
            @touchstart="startDraw" @touchmove="moveDraw" @touchend="endDraw"></canvas>
          <div v-if="!signed" class="sign-placeholder">在此手写签名</div>
        </div>
        <div class="sign-actions">
          <van-button size="small" plain @click="clearSign">重签</van-button>
          <van-button size="small" plain @click="undoSign">撤销一笔</van-button>
        </div>
      </div>

      <div class="sign-footer">
        <van-checkbox v-model="agreed" shape="square">
          我已阅读并同意《流浪动物领养协议》，确认以上签名为本人手写
        </van-checkbox>
        <van-button
          block
          type="primary"
          round
          :disabled="!agreed || !signed"
          :loading="submitting"
          @click="onConfirm"
        >
          确认签署协议
        </van-button>
      </div>
    </div>
  </van-popup>
</template>

<script setup>
import { ref, watch, nextTick, onBeforeUnmount } from 'vue'

const props = defineProps({
  show: Boolean,
  applicantName: { type: String, default: '' },
  submitting: Boolean
})
const emit = defineEmits(['update:show', 'confirm'])

const canvasRef = ref(null)
const agreed = ref(false)
const signed = ref(false)
let ctx = null
let drawing = false
let strokes = []

function onClose(v) {
  emit('update:show', v === true ? true : false)
  if (v === false) {
    agreed.value = false
  }
}

function initCanvas() {
  const canvas = canvasRef.value
  if (!canvas) return
  const ratio = window.devicePixelRatio || 1
  const rect = canvas.getBoundingClientRect()
  canvas.width = rect.width * ratio
  canvas.height = rect.height * ratio
  ctx = canvas.getContext('2d')
  ctx.scale(ratio, ratio)
  ctx.lineWidth = 2.5
  ctx.lineCap = 'round'
  ctx.strokeStyle = '#1a1a1a'
  ctx.fillStyle = '#fff'
  ctx.fillRect(0, 0, rect.width, rect.height)
  strokes = []
  signed.value = false
}

function pos(e) {
  const canvas = canvasRef.value
  const rect = canvas.getBoundingClientRect()
  const p = e.touches ? e.touches[0] : e
  return { x: p.clientX - rect.left, y: p.clientY - rect.top }
}

function startDraw(e) {
  e.preventDefault()
  if (!ctx) initCanvas()
  drawing = true
  const p = pos(e)
  ctx.beginPath()
  ctx.moveTo(p.x, p.y)
  strokes.push([{ x: p.x, y: p.y }])
}

function moveDraw(e) {
  if (!drawing || !ctx) return
  e.preventDefault()
  const p = pos(e)
  ctx.lineTo(p.x, p.y)
  ctx.stroke()
  if (strokes.length) strokes[strokes.length - 1].push({ x: p.x, y: p.y })
  signed.value = true
}

function endDraw() {
  drawing = false
}

function redraw() {
  const canvas = canvasRef.value
  if (!canvas || !ctx) return
  const rect = canvas.getBoundingClientRect()
  ctx.fillStyle = '#fff'
  ctx.fillRect(0, 0, rect.width, rect.height)
  ctx.beginPath()
  for (const stroke of strokes) {
    if (!stroke.length) continue
    ctx.moveTo(stroke[0].x, stroke[0].y)
    for (let i = 1; i < stroke.length; i++) ctx.lineTo(stroke[i].x, stroke[i].y)
  }
  ctx.stroke()
  signed.value = strokes.some((s) => s.length > 1)
}

function undoSign() {
  strokes.pop()
  redraw()
}

function clearSign() {
  strokes = []
  redraw()
}

function hasSignature() {
  return signed.value && strokes.some((s) => s.length > 1)
}

function getSignatureDataUrl() {
  return canvasRef.value ? canvasRef.value.toDataURL('image/png') : ''
}

async function onConfirm() {
  if (!agreed.value || !hasSignature()) return
  emit('confirm', {
    agreed: true,
    signature: getSignatureDataUrl(),
    signedAt: new Date().toISOString()
  })
}

watch(() => props.show, async (v) => {
  if (v) {
    await nextTick()
    initCanvas()
  }
})

onBeforeUnmount(() => {
  ctx = null
})
</script>

<style scoped>
.sign-dialog {
  display: flex;
  flex-direction: column;
  height: 100%;
  padding: 12px 16px 16px;
  box-sizing: border-box;
}
.sign-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.sign-header .title {
  font-size: 16px;
  font-weight: 600;
}
.agreement-body {
  flex: 1;
  overflow: auto;
  border: 1px solid #ebedf0;
  border-radius: 8px;
  padding: 12px;
  background: #fafafa;
}
.agreement-body h3 {
  text-align: center;
  margin: 0 0 12px;
  font-size: 16px;
}
.agreement-text p {
  margin: 0 0 8px;
  font-size: 13px;
  line-height: 1.7;
  color: #333;
}
.sign-area {
  margin-top: 12px;
}
.sign-label {
  font-size: 13px;
  color: #666;
  margin-bottom: 6px;
}
.canvas-wrap {
  position: relative;
  border: 1px dashed #c8c9cc;
  border-radius: 8px;
  background: #fff;
  height: 140px;
  overflow: hidden;
}
.canvas-wrap canvas {
  width: 100%;
  height: 100%;
  display: block;
  touch-action: none;
}
.sign-placeholder {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #c8c9cc;
  pointer-events: none;
  font-size: 14px;
}
.sign-actions {
  display: flex;
  gap: 8px;
  margin-top: 8px;
  justify-content: flex-end;
}
.sign-footer {
  margin-top: 12px;
}
.sign-footer .van-button {
  margin-top: 12px;
}
</style>
