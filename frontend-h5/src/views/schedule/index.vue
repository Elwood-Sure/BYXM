<template>
  <div class="page">
    <van-nav-bar title="我的预约日程" left-text="返回" left-arrow @click-left="$router.back()" placeholder />
    <div class="body">
      <van-loading v-if="loading" vertical>加载中...</van-loading>
      <template v-else>
        <div v-if="items.length === 0">
          <van-empty description="暂无预约日程" />
        </div>
        <div v-for="(item, i) in items" :key="i" class="sch-item" :class="item.level">
          <div class="sch-date">
            <div class="day">{{ item.day }}</div>
            <div class="hm">{{ item.hm }}</div>
          </div>
          <div class="sch-main">
            <div class="sch-title">
              <van-tag :type="item.tagType" size="small">{{ item.tag }}</van-tag>
              <span class="t">{{ item.title }}</span>
            </div>
            <p class="sch-desc">{{ item.desc }}</p>
          </div>
          <van-button v-if="item.action" size="mini" type="primary" @click="item.action()">去处理</van-button>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import request from '@/api/request'

const router = useRouter()
const loading = ref(false)
const items = ref([])

function fmt(t) {
  if (!t) return { day: '--', hm: '' }
  const s = String(t).replace('T', ' ')
  return { day: s.slice(5, 10), hm: s.slice(11, 16) }
}

function pushItem(list, { time, tag, tagType, title, desc, level, action }) {
  const d = fmt(time)
  list.push({ ...d, tag, tagType, title, desc, level: level || 'normal', action })
}

async function load() {
  loading.value = true
  items.value = []
  try {
    // 1) 我的领养申请中的家访/接宠/回访节点
    const res = await request.get('/api/adoption/my', { params: { page: 1, size: 50 } })
    const records = res.data?.records || []
    for (const r of records) {
      if (r.status === '家访中' && r.visitTime) {
        pushItem(items.value, {
          time: r.visitTime,
          tag: '家访',
          tagType: 'primary',
          title: `家访 · 动物#${r.animalId}`,
          desc: r.visitNote || '请配合工作人员完成家访',
          level: 'upcoming'
        })
      }
      if (r.status === '家访通过') {
        pushItem(items.value, {
          time: r.updateTime || r.createTime,
          tag: '待签约',
          tagType: 'warning',
          title: `签署领养协议 · 申请#${r.id}`,
          desc: '家访已通过，请尽快在线签署协议',
          level: 'todo',
          action: () => router.push(`/adoption/${r.id}`)
        })
      }
      if (r.status === '已签署协议') {
        pushItem(items.value, {
          time: r.signTime,
          tag: '待接宠',
          tagType: 'success',
          title: `等待确认接宠 · 申请#${r.id}`,
          desc: '请保持电话畅通，按约定时间接宠'
        })
      }
      if (r.status === '已接宠' || r.status === '回访中') {
        const base = r.pickTime || r.updateTime
        // 回访提醒：接宠后 7 天
        const pick = r.pickTime ? new Date(r.pickTime) : null
        if (pick) {
          const remind = new Date(pick.getTime() + 7 * 24 * 3600 * 1000)
          pushItem(items.value, {
            time: remind.toISOString(),
            tag: '回访提醒',
            tagType: 'danger',
            title: `回访反馈 · 申请#${r.id}`,
            desc: '接宠满 7 天，请提交宠物适应情况',
            level: 'remind',
            action: () => router.push(`/adoption/${r.id}`)
          })
        }
        pushItem(items.value, {
          time: base,
          tag: '已接宠',
          tagType: 'success',
          title: `接宠完成 · 申请#${r.id}`,
          desc: '可随时提交回访反馈'
        })
      }
    }

    // 2) 工作人员：可参加的家访
    try {
      const hv = await request.get('/api/home-visits/my')
      const assigned = hv.data?.assigned || []
      const joined = hv.data?.joined || []
      for (const v of [...assigned, ...joined]) {
        pushItem(items.value, {
          time: v.visitTime,
          tag: v.isAssignee || v._role === '主责' ? '主责家访' : '家访任务',
          tagType: 'primary',
          title: `家访任务 · ${v.animalName || '动物#' + v.animalId}`,
          desc: v.address || v.shelterLocation || '',
          level: 'upcoming'
        })
      }
    } catch (e) {
      // 非工作人员忽略
    }

    // 3) 站内回访提醒消息（近 30 天）
    try {
      const msg = await request.get('/api/messages', { params: { page: 1, size: 20, type: 'ADOPTION' } })
      const msgs = msg.data?.records || []
      for (const m of msgs) {
        if (m.title && String(m.title).includes('回访')) {
          pushItem(items.value, {
            time: m.createTime,
            tag: '通知',
            tagType: 'warning',
            title: m.title,
            desc: (m.content || '').replace(/<[^>]*>/g, ''),
            action: () => router.push('/messages')
          })
        }
      }
    } catch (e) {}

    // 按时间排序
    items.value.sort((a, b) => String(a.day + a.hm).localeCompare(String(b.day + b.hm)))
  } catch (e) {
    console.error('[schedule]', e)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.body { padding: 12px; }
.sch-item {
  display: flex;
  gap: 12px;
  align-items: flex-start;
  background: #fff;
  border-radius: 10px;
  padding: 12px;
  margin-bottom: 10px;
  box-shadow: 0 1px 4px rgba(0,0,0,.04);
  border-left: 3px solid #2f6b4f;
}
.sch-item.remind { border-left-color: #ee0a24; }
.sch-item.todo { border-left-color: #e6a23c; }
.sch-date { width: 56px; text-align: center; color: #2f6b4f; }
.sch-date .day { font-size: 16px; font-weight: 600; }
.sch-date .hm { font-size: 12px; color: #969799; }
.sch-main { flex: 1; }
.sch-title { display: flex; align-items: center; gap: 6px; margin-bottom: 4px; }
.sch-title .t { font-size: 14px; font-weight: 500; }
.sch-desc { margin: 0; font-size: 12px; color: #666; line-height: 1.5; }
</style>
