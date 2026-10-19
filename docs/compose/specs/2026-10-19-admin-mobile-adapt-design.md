# 管理端移动适配设计（一期）

- **日期**：2026-10-19
- **范围**：`frontend-admin/` 仅 CSS/交互适配，不改 API 与路由结构
- **策略**：CSS 响应式渐进增强 + 现有 `useMobile`（断点 768px）

## [S1] Problem

管理端为桌面 Element Plus 后台，手机上侧栏已抽屉化，但列表/筛选/弹窗/看板仍按桌面布局，**领养审核与救助处理**在窄屏上难以操作。需求：手机上以审批/处理为主可用，桌面不回退；不做独立移动路由或双模板。

## [S2] Solution overview

单代码库、媒体查询渐进增强：

1. 扩展 `AdminLayout` 全局移动样式（表格横向滚动、弹窗全屏、触控尺寸）
2. P0 页面接入 `useMobile`，弹窗 `:fullscreen="isMobile"`
3. 筛选区手机两列网格；分页隐藏 sizes/jumper
4. 看板卡片/图表自适应

**一期（M1+M2）**：Layout、登录、看板、领养审核、救助处理  
**二期（M3，可选）**：动物/用户/资讯/轮播/日志/设置 统一表格溢出与全屏弹窗

## [S3] Interaction rules

| 元素 | 手机（≤768px） | 桌面 |
|------|----------------|------|
| 筛选表单 | 两列 grid，间距 8px | 现状 |
| 表格 | `overflow-x:auto` 包裹；操作列 sticky 右 | 现状 |
| 弹窗（编辑/审核/详情） | `fullscreen=true` | 现状 |
| 主操作按钮 | min-height 44px / large | 现状 |
| 分页 | `total, prev, pager, next` | 全量 layout |
| 图表/地图 | 宽 100%，高 `min(50vh, 320px)` | 现状 |

断点沿用 `composables/useMobile.js` 的 `matchMedia('(max-width: 768px)')`。

## [S4] Components / files

| 文件 | 改动 |
|------|------|
| `layouts/AdminLayout.vue` | 扩展 `@media`：`.page-container` padding、`.table-wrap` overflow-x、`.el-dialog` 触控 |
| `composables/useMobile.js` | 保持；可补 `matchMedia` 变化时响应（resize） |
| `views/login/index.vue` | 表单全宽、字号/间距 |
| `views/admin/dashboard/index.vue` | stat 卡片 1/2 列、echarts resize |
| `views/admin/adoptions/index.vue` | useMobile + 筛选 grid + 弹窗 fullscreen + 分页 layout |
| `views/admin/rescues/index.vue` | 同上 + 地图容器限高 |
| （可选）`components/TableWrap.vue` | 仅 overflow 包装，避免每页重复 |

**不改**：`api/*`、`router/*`、桌面布局、不引入 Vant。

## [S5] Error handling

- 无接口变更；错误提示沿用拦截器 toast
- 弹窗全屏时保留关闭/返回；筛选在手机上支持一键重置

## [S6] Testing

| 检查 | 期望 |
|------|------|
| `npm run build` | 通过 |
| 375px 领养审核 | 筛选可填、列表可滑、详情/通过/拒绝可完成 |
| 375px 救助处理 | 接单/结案按钮可点，地图不溢出 |
| 375px 看板/登录 | 无横向溢出 |
| 1280px 桌面 | 与现状一致 |

## [S7] Out of scope

- 独立 `/admin/m` 路由、卡片列表双模板
- 二期全页面深度适配（仅列在 M3 可选）
- 性能优化、PWA、离线
