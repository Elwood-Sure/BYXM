# 流浪动物救助领养平台 — Skills 仓库推荐清单

> 基于 CLAUDE.md 技术栈精准匹配，剔除综合类项目，仅保留官方仓库与专项工具。

---

## 一、后端核心（SpringBoot 3.x + Java 17）

| 序号 | 仓库地址 | 用途说明 | 匹配理由 |
|------|---------|---------|---------|
| 1 | **https://github.com/baomidou/mybatis-plus** | MyBatis-Plus 官方仓库 | 逻辑删除 @TableLogic、自动填充 MetaObjectHandler、分页 Page<T> 的权威文档与示例 |
| 2 | **https://github.com/spring-projects/spring-security** | Spring Security 官方仓库 | JWT 无状态认证、BCrypt PasswordEncoder、方法级权限控制的规范实现 |
| 3 | **https://github.com/spring-projects/spring-petclinic** | SpringBoot 官方宠物诊所示例 | 动物实体 CRUD、数据库迁移、安全配置的 Spring 官方最佳实践 |
| 4 | **https://github.com/redisson/redisson** | Redisson Redis 客户端 | SpringBoot 集成 Redis 缓存、JWT 黑名单、验证码存储功能 |
| 5 | **https://github.com/xiaoymin/knife4j** | Knife4j（Swagger 增强） | 自动生成 RESTful API 文档，与 SpringBoot 3.x 深度集成 |

---

## 二、前端三端通用（Vue 3 + Vite）

| 序号 | 仓库地址 | 用途说明 | 匹配理由 |
|------|---------|---------|---------|
| 6 | **https://github.com/vuejs/create-vue** | Vue 3 官方脚手架 | 三端 Vite + Pinia + Vue Router 4 工程的初始化模板 |
| 7 | **https://github.com/axios/axios** | Axios HTTP 客户端 | 三端统一 Axios 实例封装（请求/响应拦截器、token 自动注入）的权威文档 |
| 8 | **https://github.com/unplugin/unplugin-vue-components** | Vue 组件自动按需导入 | H5 端 Vant UI、PC 端 Element Plus 的自动按需引入方案 |
| 9 | **https://github.com/vuejs/pinia** | Pinia 状态管理官方仓库 | 用户状态、动物列表缓存、管理端数据刷新标记的状态管理模式 |
| 10 | **https://github.com/vuejs/router** | Vue Router 4 官方仓库 | 路由守卫 beforeEnter、懒加载、导航守卫的官方文档 |

---

## 三、H5 移动用户端专属（Vue 3 + Vant UI）

| 序号 | 仓库地址 | 用途说明 | 匹配理由 |
|------|---------|---------|---------|
| 11 | **https://github.com/youzan/vant** | Vant UI 组件库官方仓库 | H5 端核心 UI 库，含 Lazyload 懒加载、SwipeCell 滑动操作、List 触底加载、ImagePreview 图片预览 |
| 12 | **https://github.com/youzan/vant-demo** | Vant 官方示例项目集合 | 移动端表单（type="tel"/"digit"）、列表触底加载、图片上传等场景的直接代码参考 |
| 13 | **https://github.com/evrone/postcss-px-to-viewport** | postcss-px-to-viewport 插件 | 375px 设计稿 → vw 自动转换，CLAUDE.md 明确要求的移动端适配方案 |

---

## 四、PC 端专属（Element Plus + ECharts）

| 序号 | 仓库地址 | 用途说明 | 匹配理由 |
|------|---------|---------|---------|
| 14 | **https://github.com/element-plus/element-plus** | Element Plus 官方仓库 | PC 用户端 + 管理后台核心 UI 库：数据表格、表单校验、图片上传、弹窗确认 |
| 15 | **https://github.com/apache/echarts** | Apache ECharts 图表库 | 管理后台数据看板：动物趋势折线图、领养率饼图、用户增长柱状图 |

---

## 五、基础设施与部署

| 序号 | 仓库地址 | 用途说明 | 匹配理由 |
|------|---------|---------|---------|
| 16 | **https://github.com/docker/awesome-compose** | Docker Compose 官方示例集 | SpringBoot + MySQL + Redis + Nginx 多容器编排的标准模板，直接改造为 docker-compose.yml |
| 17 | **https://github.com/nginx/nginx** | Nginx 官方仓库 | 动静分离（前端静态资源 + API 反代）、HTTPS 配置、gzip 压缩的权威参考 |

---

## 使用优先级

| 阶段 | 优先 clone 的仓库 | 用途 |
|------|------------------|------|
| 第 1-2 周（基础设施） | `spring-petclinic` `create-vue` `mybatis-plus` `knife4j` `pinia` `axios` | 搭建三端工程骨架、统一 API 调用规范 |
| 第 3-4 周（业务开发） | `spring-security` `redisson` `vant` `vant-demo` `element-plus` `vue-router` | 实现认证授权、移动端交互、PC 端表单与审核流程 |
| 第 5-6 周（部署收尾） | `awesome-compose` `nginx` `echarts` `postcss-px-to-viewport` `unplugin-vue-components` | 容器编排部署、管理端图表看板、移动端适配校验 |

---

> 共计 17 个官方/专项仓库，不含综合类项目模板，每个仓库均直接对应 CLAUDE.md 中的具体技术点。
