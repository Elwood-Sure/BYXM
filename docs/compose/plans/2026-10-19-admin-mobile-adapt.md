# 管理端移动适配（一期 M1+M2） Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use compose:subagent (recommended) or compose:execute to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 手机（≤768px）可完成领养审核、救助处理，并改善登录/看板体验；桌面无回归。

**Architecture:** 在 `frontend-admin` 内 CSS 渐进增强：扩展 `AdminLayout` 媒体查询，P0 页面接入 `useMobile`，弹窗 `:fullscreen`，筛选两列网格，表格横向滚动。

**Tech Stack:** Vue 3 + Element Plus + Vite（不引入 Vant、不改 API）

## Global Constraints

- 断点固定 `max-width: 768px`，复用 `composables/useMobile.js`
- 不改 `src/api/**`、`src/router/**` 业务语义
- 桌面布局（>768px）视觉与交互保持现状
- 每任务结束：`cd frontend-admin && npm run build` 通过后 commit
- 相关 spec：`docs/compose/specs/2026-10-19-admin-mobile-adapt-design.md`

## File Structure

```
frontend-admin/src/
  layouts/AdminLayout.vue          # 全局移动样式、表格/弹窗工具类
  composables/useMobile.js         # isMobile（已有，本计划不改逻辑）
  components/TableWrap.vue         # 新建：overflow-x 包装
  views/login/index.vue            # 登录移动样式
  views/admin/dashboard/index.vue  # 卡片/图表自适应
  views/admin/adoptions/index.vue  # 领养审核 P0
  views/admin/rescues/index.vue    # 救助处理 P0
```

---

### Task 1: 全局移动样式 + TableWrap（M1 基座）

**Covers:** [S3], [S4]

**Files:**
- Modify: `frontend-admin/src/layouts/AdminLayout.vue`（style 段）
- Create: `frontend-admin/src/components/TableWrap.vue`

**Interfaces:**
- Produces: CSS 类 `.table-wrap`、`.filter-grid-mobile`、`.mobile-full-dialog`；组件 `<TableWrap>` 默认插槽

- [ ] **Step 1: 创建 TableWrap**

`frontend-admin/src/components/TableWrap.vue`：

```vue
<template>
  <div class="table-wrap">
    <slot />
  </div>
</template>

<style scoped>
.table-wrap {
  width: 100%;
  overflow-x: auto;
  -webkit-overflow-scrolling: touch;
}
</style>
```

- [ ] **Step 2: AdminLayout 扩展媒体查询**

在 `AdminLayout.vue` 现有 `@media (max-width: 768px)` 块内追加（替换整段）：

```css
@media (max-width: 768px) {
  .admin-header { padding: 0 12px; }
  .admin-main { padding: 12px; }
  .header-title { font-size: 14px; }
  .user-info > .el-icon:first-child { display: none; }

  /* 表格横向滚动 */
  :deep(.table-wrap) {
    width: 100%;
    overflow-x: auto;
    -webkit-overflow-scrolling: touch;
  }

  /* 筛选两列 */
  :deep(.filter-grid-mobile) {
    display: grid !important;
    grid-template-columns: 1fr 1fr !important;
    gap: 8px;
  }
  :deep(.filter-grid-mobile .el-form-item) {
    margin-right: 0;
    margin-bottom: 8px;
  }
  :deep(.filter-grid-mobile .el-form-item__content),
  :deep(.filter-grid-mobile .el-select),
  :deep(.filter-grid-mobile .el-input) {
    width: 100%;
  }

  /* 弹窗触控 */
  :deep(.el-dialog) {
    margin: 8px auto !important;
  }
  :deep(.mobile-full-dialog) {
    --el-dialog-padding-primary: 12px;
  }

  /* 主操作按钮加大 */
  :deep(.mobile-primary-btn),
  :deep(.el-button--primary:not(.is-link):not(.is-text)) {
    min-height: 40px;
  }

  /* 分页精简时的间距 */
  :deep(.el-pagination) {
    margin-top: 8px;
    flex-wrap: wrap;
  }
}
```

- [ ] **Step 3: 构建**

Run: `cd frontend-admin && npm run build`
Expected: `✓ built`

- [ ] **Step 4: Commit**

```bash
git add frontend-admin/src/layouts/AdminLayout.vue frontend-admin/src/components/TableWrap.vue
git commit -m "feat(admin): mobile base styles and TableWrap component"
```

---

### Task 2: 登录 + 看板移动适配（M1）

**Covers:** [S3], [S4]

**Files:**
- Modify: `frontend-admin/src/views/login/index.vue`
- Modify: `frontend-admin/src/views/admin/dashboard/index.vue`

**Interfaces:**
- Consumes: 全局样式来自 Task 1；`useMobile()` 用于 dashboard 图表高度

- [ ] **Step 1: 登录页移动样式**

在 `login/index.vue` 的 `<style>` 追加：

```css
@media (max-width: 768px) {
  .login-container {
    padding: 16px;
  }
  .login-card {
    width: 100% !important;
    max-width: 100%;
    margin: 0;
    padding: 20px 16px;
  }
  .login-title {
    font-size: 20px;
  }
  .captcha-row {
    flex-wrap: nowrap;
  }
  .captcha-img {
    height: 40px;
    min-width: 110px;
  }
  .login-btn {
    width: 100%;
  }
}
```

（若 `.login-card` 原有固定宽度，用上式覆盖。）

- [ ] **Step 2: 看板卡片与图表**

`dashboard/index.vue` script：

```js
import { useMobile } from '@/composables/useMobile'
const { isMobile } = useMobile()
```

在 style 追加：

```css
@media (max-width: 768px) {
  .stat-row :deep(.el-col) {
    margin-bottom: 8px;
  }
  .stat-card {
    margin-bottom: 8px;
  }
  /* 若使用 el-row gutter，手机上单列或双列均可，双列示例： */
  .stat-row :deep(.el-col-6),
  .stat-row :deep(.el-col-4) {
    max-width: 50%;
    flex: 0 0 50%;
  }
}
```

图表初始化处（`initTrendChart` / `initPieChart` / `initUserChart`）在 `echarts.init` 前设置容器高度（已有 resize 则保留）：

```js
// init 前对 ref 元素设置手机高度，避免图表压扁
if (isMobile.value && trendChartRef.value) {
  trendChartRef.value.style.height = '260px'
}
```

对 `pieChartRef`、`userChartRef` 同样处理；`onMounted` 后已有 `window` resize 监听的保持。

- [ ] **Step 3: 构建 + Commit**

```bash
cd frontend-admin && npm run build
git add frontend-admin/src/views/login/index.vue frontend-admin/src/views/admin/dashboard/index.vue
git commit -m "feat(admin): mobile login and dashboard"
```

---

### Task 3: 领养审核页（M2）

**Covers:** [S1], [S3], [S4]

**Files:**
- Modify: `frontend-admin/src/views/admin/adoptions/index.vue`

**Interfaces:**
- Consumes: `useMobile`、`.filter-grid-mobile`、`TableWrap`

- [ ] **Step 1: script 接入 useMobile 与 TableWrap**

```js
import { useMobile } from '@/composables/useMobile'
import TableWrap from '@/components/TableWrap.vue'
const { isMobile } = useMobile()
```

- [ ] **Step 2: 筛选区加 class**

筛选 `el-form`（或筛选容器）加 `class="filter-grid-mobile"`。若有「查询/重置」按钮行，在手机上保持占满整行（可包在无 grid 的操作行里）。

- [ ] **Step 3: 表格包 TableWrap**

```vue
<TableWrap>
  <el-table :data="list" ...>...</el-table>
</TableWrap>
```

- [ ] **Step 4: 弹窗 fullscreen**

所有 `el-dialog`（详情/审核）加：

```vue
:fullscreen="isMobile"
```

审核确认类若用 `ElMessageBox`，无需改；若是自定义 dialog 则同样绑定。

- [ ] **Step 5: 分页 layout**

```vue
<el-pagination
  v-model:current-page="page"
  v-model:page-size="size"
  :total="total"
  :layout="isMobile ? 'total, prev, pager, next' : 'total, sizes, prev, pager, next, jumper'"
  @current-change="fetchList"
  @size-change="handleSizeChange"
/>
```

- [ ] **Step 6: 构建 + Commit**

```bash
cd frontend-admin && npm run build
git add frontend-admin/src/views/admin/adoptions/index.vue
git commit -m "feat(admin): mobile adopt review page"
```

---

### Task 4: 救助处理页（M2）

**Covers:** [S1], [S3], [S4]

**Files:**
- Modify: `frontend-admin/src/views/admin/rescues/index.vue`

**Interfaces:**
- Consumes: 同 Task 3 的 `useMobile` / `TableWrap` / 分页 layout 约定

- [ ] **Step 1: 同 Task 3 套路**

- script：`useMobile` + `TableWrap`
- 筛选 `filter-grid-mobile`
- 列表 `TableWrap` 包裹
- 详情/处理弹窗 `:fullscreen="isMobile"`
- 分页 layout 按 `isMobile` 切换

- [ ] **Step 2: 地图容器限高**

地图相关容器（如 `.map-container` 或 inline style）增加：

```css
@media (max-width: 768px) {
  :deep(.map-view),
  :deep(.map-container),
  :deep(.amap) {
    width: 100% !important;
    height: 280px !important;
    max-height: 50vh;
  }
}
```

（类名以文件内实际为准；保证 `width:100%` 与 `height` 限高即可。）

- [ ] **Step 3: 操作按钮触控**

接单/结案等主按钮 class 加 `mobile-primary-btn`（或依赖 Task 1 对 `--primary` 的全局 min-height）。

- [ ] **Step 4: 构建 + Commit**

```bash
cd frontend-admin && npm run build
git add frontend-admin/src/views/admin/rescues/index.vue
git commit -m "feat(admin): mobile rescue handling page"
```

---

### Task 5: 回归验证（S6）

**Covers:** [S6]

**Files:** 无新改动（只验证）

- [ ] **Step 1: 生产构建**

```bash
cd frontend-admin && npm run build
```
Expected: `✓ built in …`

- [ ] **Step 2: 手测清单（浏览器 DevTools 375px + 1280px）**

| 场景 | 期望 |
|------|------|
| 375px 登录 | 表单全宽可提交 |
| 375px 看板 | 卡片不溢出，图表可见 |
| 375px 领养审核 | 筛选可填、表格可横滑、详情/通过/拒绝可完成 |
| 375px 救助 | 接单/结案可点，地图限高 |
| 1280px 上述页面 | 与改前一致 |
| 抽屉菜单 | 375px 可打开/关闭 |

- [ ] **Step 3: 汇报**

列出改动文件与手测结果；若未做浏览器手测，明确写「未手测，仅 build 验证」。

---

## Self-Review

1. **Spec 覆盖**：S1→Task 3/4；S3→Task 1–4；S4→Task 1–4；S6→Task 5。S2/S5/S7 为约束与非目标，无独立任务。
2. **占位符**：无 TBD；地图类名注明「以文件内实际为准」。
3. **一致性**：`useMobile` / `TableWrap` / `filter-grid-mobile` / `isMobile` 命名一致。
