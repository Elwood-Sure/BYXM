<template>
  <div>
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <van-list
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多了"
        @load="onLoad"
      >
        <van-card
          v-for="animal in list"
          :key="animal.id"
          :title="animal.name"
          :desc="`${animal.species} · ${animal.breed || '未知'} · ${animal.age || '未知'}龄`"
          :thumb="assetUrl(String(animal.imageUrls || '').split(',')[0])"
          @click="goDetail(animal.id)"
        >
          <template #tags>
            <van-tag :type="animal.status === '待领养' ? 'primary' : 'success'" size="small">
              {{ animal.status }}
            </van-tag>
          </template>
          <template #footer>
            <van-button size="small" @click.stop="goDetail(animal.id)">查看详情</van-button>
          </template>
        </van-card>
      </van-list>
    </van-pull-refresh>
    <van-empty v-if="error && list.length === 0" description="加载失败">
      <van-button type="primary" size="small" @click="onRefresh">点击重试</van-button>
    </van-empty>
    <van-empty v-else-if="!loading && list.length === 0" description="暂无动物信息" />
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { getAnimalListApi } from '@/api/animal'
import { assetUrl } from '@/utils/assetUrl'

const props = defineProps({
  status: { type: String, default: null },
  keyword: { type: String, default: '' },
  species: { type: String, default: '' },
  gender: { type: String, default: '' },
  ageMin: { type: [String, Number], default: '' },
  ageMax: { type: [String, Number], default: '' }
})

const router = useRouter()
const list = ref([])
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)
const page = ref(1)
const error = ref(false)
let loadSeq = 0

function onLoad() {
  const seq = ++loadSeq
  loading.value = true
  error.value = false
  const params = { page: page.value, size: 10 }
  if (props.status) params.status = props.status
  if (props.keyword) params.keyword = props.keyword
  if (props.species) params.species = props.species
  if (props.gender) params.gender = props.gender
  if (props.ageMin !== '' && props.ageMin !== null && props.ageMin !== undefined) {
    params.ageMin = props.ageMin
  }
  if (props.ageMax !== '' && props.ageMax !== null && props.ageMax !== undefined) {
    params.ageMax = props.ageMax
  }

  getAnimalListApi(params)
    .then((res) => {
      if (seq !== loadSeq) return
      if (res.code === 200) {
        const data = res.data
        if (refreshing.value) {
          list.value = []
          refreshing.value = false
        }
        list.value.push(...data.records)
        if (data.records.length < 10) {
          finished.value = true
        } else {
          page.value++
        }
      }
    })
    .catch(() => {
      if (seq !== loadSeq) return
      error.value = true
    })
    .finally(() => {
      if (seq !== loadSeq) return
      loading.value = false
    })
}

function onRefresh() {
  finished.value = false
  page.value = 1
  onLoad()
}

function refresh() {
  page.value = 1
  list.value = []
  finished.value = false
  onLoad()
}

function goDetail(id) {
  router.push(`/animals/${id}`)
}

// 监听筛选条件变化，自动刷新
watch(
  () => [props.species, props.gender, props.ageMin, props.ageMax],
  () => {
    refresh()
  }
)

defineExpose({ refresh })
</script>
