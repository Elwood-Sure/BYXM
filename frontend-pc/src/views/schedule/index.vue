<template>
  <div class="schedule-page">
    <el-page-header @back="$router.back()" class="page-header">
      <template #content>我的预约日程</template>
    </el-page-header>
    <el-timeline v-if="items.length" class="tl">
      <el-timeline-item
        v-for="(item, i) in items"
        :key="i"
        :timestamp="item.timeText"
        :type="item.tlType"
        placement="top"
      >
        <el-card shadow="never">
          <div class="row">
            <el-tag size="small" :type="item.tagType">{{ item.tag }}</el-tag>
            <span class="title">{{ item.title }}</span>
          </div>
          <p class="desc">{{ item.desc }}</p>
          <el-button v-if="item.to" size="small" type="primary" text @click="$router.push(item.to)">去处理</el-button>
        </el-card>
      </el-timeline-item>
    </el-timeline>
    <el-empty v-else description="暂无预约日程" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/api/request'

const items = ref([])

function fmt(t) {
  return t ? String(t).replace('T', ' ').slice(0, 16) : '待定'
}

function add(list, o) {
  list.push({
    timeText: fmt(o.time),
    tag: o.tag,
    tagType: o.tagType || 'primary',
    tlType: o.tlType || 'primary',
    title: o.title,
    desc: o.desc,
    to: o.to
  })
}

async function load() {
  items.value = []
  try {
    const res = await request.get('/api/adoption/my', { params: { page: 1, size: 50 } })
    const records = res.data?.records || []
    for (const r of records) {
      if (r.status === '家访中' && r.visitTime) {
        add(items.value, { time: r.visitTime, tag: '家访', title: `家访 · 动物#${r.animalId}`, desc: r.visitNote || '请配合完成家访' })
      }
      if (r.status === '家访通过') {
        add(items.value, { time: r.updateTime, tag: '待签约', tagType: 'warning', tlType: 'warning', title: `签署协议 · 申请#${r.id}`, desc: '请在线签署领养协议', to: '/profile' })
      }
      if (r.status === '已签署协议') {
        add(items.value, { time: r.signTime, tag: '待接宠', tagType: 'success', tlType: 'success', title: `等待接宠 · 申请#${r.id}`, desc: '请保持电话畅通' })
      }
      if (r.status === '已接宠' || r.status === '回访中') {
        const pick = r.pickTime ? new Date(r.pickTime) : null
        if (pick) {
          const remind = new Date(pick.getTime() + 7 * 24 * 3600 * 1000)
          add(items.value, {
            time: remind.toISOString(),
            tag: '回访提醒',
            tagType: 'danger',
            tlType: 'danger',
            title: `回访反馈 · 申请#${r.id}`,
            desc: '接宠满 7 天，请提交宠物近况',
            to: '/profile'
          })
        }
        add(items.value, { time: r.pickTime, tag: '已接宠', tagType: 'success', title: `接宠完成 · 申请#${r.id}`, desc: '可提交回访反馈' })
      }
    }
    // 工作人员家访任务
    try {
      const hv = await request.get('/api/home-visits/my')
      for (const v of [...(hv.data?.assigned || []), ...(hv.data?.joined || [])]) {
        add(items.value, {
          time: v.visitTime,
          tag: '家访任务',
          title: `家访 · ${v.animalName || '动物#' + v.animalId}`,
          desc: v.address || v.shelterLocation || '',
          to: '/volunteer/work'
        })
      }
    } catch (e) {}
    items.value.sort((a, b) => a.timeText.localeCompare(b.timeText))
  } catch (e) {
    console.error(e)
  }
}

onMounted(load)
</script>

<style scoped>
.schedule-page { padding: 20px; max-width: 800px; margin: 0 auto; }
.page-header { margin-bottom: 16px; }
.row { display: flex; align-items: center; gap: 8px; }
.title { font-weight: 600; }
.desc { margin: 8px 0 0; color: #666; font-size: 13px; }
</style>
