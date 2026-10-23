<template>
  <el-dialog
    :model-value="show"
    title="领养协议电子签"
    width="640px"
    :close-on-click-modal="false"
    @update:model-value="(v) => emit('update:show', v)"
  >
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
        <canvas
          ref="canvasRef"
          @mousedown="startDraw"
          @mousemove="moveDraw"
          @mouseup="endDraw"
          @mouseleave="endDraw"
        ></canvas>
        <div v-if="!signed" class="sign-placeholder">在此手写签名</div>
      </div>
      <div class="sign-actions">
        <el-button size="small" @click="clearSign">重签</el-button>
        <el-button size="small" @click="undoSign">撤销一笔</el-button>
      </div>
    </div>

    <template #footer>
      <el-checkbox v-model="agreed">
        我已阅读并同意《流浪动物领养协议》，确认以上签名为本人手写
      </el-checkbox>
      <div class="footer-btns">
        <el-button @click="emit('update:show', false)">取消</el-button>
        <el-button
          type="primary"
          :disabled="!agreed || !signed"
          :loading="submitting"
          @click="onConfirm"
        >确认签署协议</el-button>
      </div>
    </template>
  </el-dialog>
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
  return { x: e.clientX - rect.left, y: e.clientY - rect.top }
}

function startDraw(e) {
  if (!ctx) initCanvas()
  drawing = true
  const p = pos(e)
  ctx.beginPath()
  ctx.moveTo(p.x, p.y)
  strokes.push([{ x: p.x, y: p.y }])
}

function moveDraw(e) {
  if (!drawing || !ctx) return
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

function onConfirm() {
  if (!agreed.value || !signed.value) return
  emit('confirm', {
    agreed: true,
    signature: canvasRef.value ? canvasRef.value.toDataURL('image/png') : '',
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
.agreement-body {
  max-height: 280px;
  overflow: auto;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 12px 16px;
  background: #fafafa;
}
.agreement-body h3 {
  text-align: center;
  margin: 0 0 12px;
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
  color: #606266;
  margin-bottom: 6px;
}
.canvas-wrap {
  position: relative;
  border: 1px dashed #dcdfe6;
  border-radius: 6px;
  background: #fff;
  height: 160px;
}
.canvas-wrap canvas {
  width: 100%;
  height: 100%;
  display: block;
}
.sign-placeholder {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #c0c4cc;
  pointer-events: none;
}
.sign-actions {
  margin-top: 8px;
  text-align: right;
}
.footer-btns {
  margin-top: 12px;
}
</style>
