---
name: h5-mobile-reference
description: H5 移动用户端开发参考手册。覆盖 Vant UI 组件库（Lazyload 懒加载、SwipeCell 滑动删除、List 滚动触底加载、ImagePreview 图片预览、移动端表单 input type）、postcss-px-to-viewport 375px→vw 适配方案、Vant 官方示例项目最佳实践。Make sure to use this skill whenever the user writes or modifies frontend-h5 code, configures mobile adaptation, uses Vant UI components, or mentions H5/移动端/Vant/postcss-px-to-viewport. Also trigger on mobile-specific features: touch interaction, lazy loading, bottom loading, swipe operations, image preview.
---

# H5 移动用户端开发参考手册

基于 CLAUDE.md H5 端技术栈（Vue 3 + Vant UI + postcss-px-to-viewport），整合以下 3 个官方仓库的核心知识。

---

## 一、仓库与用途

| 仓库 | 用途 | 本项目匹配点 |
|------|------|-------------|
| [youzan/vant](https://github.com/youzan/vant) | Vant UI 组件库官方仓库 | 轻量移动端 UI 组件：`Lazyload` 图片懒加载、`SwipeCell` 滑动操作、`List` + `PullRefresh` 触底加载、`ImagePreview` 图片预览、`Uploader` 文件上传、`Form` 表单组件、`ActionSheet` 上拉菜单 |
| [youzan/vant-demo](https://github.com/youzan/vant-demo) | Vant 官方示例项目 | 完整移动端场景代码：表单输入(type="tel"/"digit")、触底分页加载、图片上传预览、商品卡片列表 |
| [evrone/postcss-px-to-viewport](https://github.com/evrone/postcss-px-to-viewport) | px→vw 自动转换插件 | 375px 设计稿基准 → vw 单位自动转换，响应式适配主流手机屏幕 |

---

## 二、关键代码模式

### 2.1 postcss-px-to-viewport 移动端适配

```javascript
// vite.config.js
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import Components from 'unplugin-vue-components/vite'
import { VantResolver } from 'unplugin-vue-components/resolvers'
import postcssPxToViewport from 'postcss-px-to-viewport'

export default defineConfig({
  plugins: [
    vue(),
    Components({ resolvers: [VantResolver()] }),
  ],
  css: {
    postcss: {
      plugins: [
        postcssPxToViewport({
          viewportWidth: 375,     // 设计稿基准宽度
          unitPrecision: 5,       // vw 值精度
          viewportUnit: 'vw',     // 转换目标单位
          selectorBlackList: [],  // 不转换的选择器
          minPixelValue: 1,       // 最小转换像素值
          mediaQuery: false,      // 媒体查询中的 px 不转换
        }),
      ],
    },
  },
})
```

### 2.2 Vant Lazyload 图片懒加载

```javascript
// main.js
import { createApp } from 'vue'
import { Lazyload } from 'vant'

const app = createApp(App)

// 注册全局懒加载指令
app.use(Lazyload, {
  lazyComponent: true,  // 懒加载组件
  loading: '/placeholder.png',  // 加载中占位图
  error: '/error.png',          // 加载失败占位图
})

app.mount('#app')
```

```vue
<!-- animal-card.vue — 动物卡片组件 -->
<template>
  <div class="animal-card">
    <!-- v-lazy 指令实现图片懒加载 -->
    <img v-lazy="animal.imageUrl" alt="动物图片" class="animal-image" />
    <div class="animal-info">
      <h3>{{ animal.name }}</h3>
      <van-tag :type="statusType">{{ animal.status }}</van-tag>
    </div>
  </div>
</template>
```

### 2.3 Vant List 滚动触底加载（动物列表页）

```vue
<template>
  <div class="animal-list-page">
    <!-- 下拉刷新 -->
    <van-pull-refresh v-model="refreshing" @refresh="onRefresh">
      <!-- 触底加载列表 -->
      <van-list
        v-model:loading="loading"
        :finished="finished"
        finished-text="没有更多了"
        @load="onLoad"
      >
        <AnimalCard
          v-for="animal in animals"
          :key="animal.id"
          :animal="animal"
          @click="goDetail(animal.id)"
        />
      </van-list>
    </van-pull-refresh>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { getAnimalListApi } from '@/api/animal'
import AnimalCard from '@/components/AnimalCard.vue'

const animals = ref([])
const loading = ref(false)
const finished = ref(false)
const refreshing = ref(false)
const page = ref(1)
const pageSize = 10  // H5 端单页不超过 10 条

async function onLoad() {
  const res = await getAnimalListApi({ page: page.value, size: pageSize })
  animals.value.push(...res.data.records)
  page.value++
  if (res.data.records.length < pageSize) {
    finished.value = true  // 数据不足一页，标记全部加载完成
  }
}

async function onRefresh() {
  page.value = 1
  const res = await getAnimalListApi({ page: 1, size: pageSize })
  animals.value = res.data.records
  refreshing.value = false
  finished.value = res.data.records.length < pageSize
}
</script>
```

### 2.4 Vant SwipeCell 滑动删除操作

```vue
<template>
  <van-swipe-cell>
    <div class="item-content">
      <h4>{{ item.name }}</h4>
      <p>{{ item.description }}</p>
    </div>
    <template #right>
      <van-button square type="danger" text="删除" @click="handleDelete" />
    </template>
  </van-swipe-cell>
</template>

<script setup>
import { showConfirmDialog } from 'vant'

async function handleDelete() {
  await showConfirmDialog({ title: '确认删除', message: '删除后无法恢复' })
  // 调用删除接口
}
</script>
```

### 2.5 Vant ImagePreview 图片预览

```javascript
// utils/preview.js
import { showImagePreview } from 'vant'

export function previewImages(images, startIndex = 0) {
  showImagePreview({
    images,         // string[] — 图片 URL 数组
    startPosition: startIndex,
    closeable: true,
    swipeDuration: 300,
  })
}
```

```vue
<!-- animal-detail.vue — 动物详情页图片展示 -->
<template>
  <div class="animal-detail">
    <van-swipe :autoplay="3000" indicator-color="white">
      <van-swipe-item v-for="(img, idx) in images" :key="idx">
        <img :src="img" @click="previewImages(images, idx)" />
      </van-swipe-item>
    </van-swipe>
  </div>
</template>
```

### 2.6 Vant 移动端表单

```vue
<template>
  <van-form @submit="onSubmit">
    <!-- 文本输入 -->
    <van-field
      v-model="form.name"
      name="name"
      label="姓名"
      placeholder="请输入真实姓名"
      :rules="[{ required: true, message: '请填写姓名' }]"
    />

    <!-- 手机号 — 移动端数字键盘 -->
    <van-field
      v-model="form.phone"
      name="phone"
      label="手机号"
      type="tel"
      placeholder="请输入手机号"
      :rules="[
        { required: true, message: '请填写手机号' },
        { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确' },
      ]"
    />

    <!-- 数字输入 — 纯数字键盘 -->
    <van-field
      v-model="form.animalCount"
      name="animalCount"
      label="动物数量"
      type="digit"
      placeholder="请输入发现的动物数量"
    />

    <!-- 文本域 -->
    <van-field
      v-model="form.reason"
      name="reason"
      label="领养理由"
      type="textarea"
      rows="3"
      placeholder="请详细说明您的领养理由"
      :rules="[{ required: true, message: '请填写领养理由' }]"
    />

    <!-- 选择器 -->
    <van-field
      v-model="form.housingType"
      is-link
      readonly
      name="housingType"
      label="住房类型"
      placeholder="请选择"
      :rules="[{ required: true, message: '请选择住房类型' }]"
      @click="showHousingPicker = true"
    />
    <van-popup v-model:show="showHousingPicker" round position="bottom">
      <van-picker
        :columns="['自有', '租赁', '宿舍']"
        @confirm="val => { form.housingType = val; showHousingPicker = false }"
        @cancel="showHousingPicker = false"
      />
    </van-popup>

    <!-- 图片上传 -->
    <van-field name="images" label="图片">
      <template #input>
        <van-uploader v-model="form.images" :max-count="6" :max-size="5 * 1024 * 1024" />
      </template>
    </van-field>

    <!-- 提交按钮 -->
    <div style="margin: 16px">
      <van-button round block type="primary" native-type="submit">提交领养申请</van-button>
    </div>
  </van-form>
</template>
```

### 2.7 Vant Uploader 图片上传（前端预校验）

```vue
<template>
  <van-uploader
    v-model="fileList"
    :max-count="6"
    :max-size="5 * 1024 * 1024"
    :before-read="beforeRead"
    :after-read="afterRead"
    accept="image/jpg,image/jpeg,image/png,image/webp"
    result-type="file"
  />
</template>

<script setup>
import { ref } from 'vue'

const fileList = ref([])

// 上传前校验
function beforeRead(file) {
  const validTypes = ['image/jpeg', 'image/jpg', 'image/png', 'image/webp']
  if (!validTypes.includes(file.type)) {
    showNotify({ type: 'danger', message: '仅支持 jpg/jpeg/png/webp 格式' })
    return false
  }
  if (file.size > 5 * 1024 * 1024) {
    showNotify({ type: 'danger', message: '单张图片不能超过 5MB' })
    return false
  }
  return true
}
</script>
```

### 2.8 Vant 骨架屏加载态

```vue
<template>
  <div class="animal-list">
    <!-- 加载中骨架屏 -->
    <template v-if="loading">
      <van-skeleton v-for="i in 3" :key="i" title avatar :row="2" style="margin: 16px" />
    </template>
    <!-- 正常内容 -->
    <template v-else>
      <AnimalCard v-for="animal in animals" :key="animal.id" :animal="animal" />
    </template>
  </div>
</template>
```

---

## 三、H5 端特有约束

1. **禁止固定 px 宽度超出屏幕**：所有尺寸使用 px（由 postcss 自动转为 vw），或直接使用百分比/弹性布局。
2. **长列表触底加载**：使用 `van-list`，单页不超过 10 条。
3. **图片懒加载**：动物列表页所有图片使用 `v-lazy` 指令。
4. **移动端输入**：手机号用 `type="tel"`，纯数字用 `type="digit"`。
5. **触摸友好**：删除确认使用 `SwipeCell` 滑动操作 + `Dialog` 二次确认。
6. **Vant 按需引入**：使用 `unplugin-vue-components` + `VantResolver`，不全局注册。

---

## 四、使用时机

| 开发场景 | 参考章节 |
|---------|---------|
| 移动端适配配置 | 2.1 postcss-px-to-viewport |
| 图片懒加载 | 2.2 Vant Lazyload |
| 列表触底加载 + 下拉刷新 | 2.3 Vant List |
| 滑动删除操作 | 2.4 Vant SwipeCell |
| 图片预览 | 2.5 Vant ImagePreview |
| 移动端表单 + 校验 | 2.6 移动端表单 |
| 图片上传前端校验 | 2.7 Vant Uploader |
| 骨架屏加载态 | 2.8 Vant Skeleton |
| 移动端约束检查 | 三、H5 端特有约束 |