# 工作人员 + 家访派遣 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use compose:subagent (recommended) or compose:execute to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 志愿者申请通过者即工作人员；修复管理端家访/接宠按钮；安排家访可指派工作人员与日期；工作人员可在工作台报名参加家访。

**Architecture:** 复用 `volunteer_apply.status=已通过` 作为工作人员凭证（不改 user.role）。`adoption_apply` 增加 `visit_assignee_id`；新表 `home_visit_signup` 记录报名。管理端弹窗派遣；H5/PC 志愿者入口改为工作台。

**Tech Stack:** SpringBoot 3 + MyBatis-Plus + MySQL；Vue3 + Vant/Element Plus。

## Global Constraints

- API 契约兼容 + 最小改动；分页 `{total,page,size,records}` 不变。
- 状态字面量：领养流转不变；报名 `已报名|已取消`。
- 管理端交互后 `messageService.sendMessage` 通知相关 userId。
- Vue 模板禁止非贪婪正则 splice；新节点放根模板尾。

---

### Task 1: 修管理端 handleVisit / handleVisitResult / handlePickup

**Files:** `frontend-admin/src/views/admin/adoptions/index.vue`

补三个缺失处理函数 + 安排家访弹窗（工作人员下拉、日期、备注）。

### Task 2: 后端派遣与报名

**Files:**
- `backend/.../entity/AdoptionApply.java` 增 `visitAssigneeId`
- 新建 `HomeVisitSignup` + Mapper + Service
- `AdminAdoptionController.scheduleVisit` 接收 `assigneeId`
- 用户端 `GET /api/home-visits`、`POST /api/home-visits/{applyId}/signup`、`DELETE .../signup`

### Task 3: 工作台（H5/PC）

**Files:** `frontend-h5|pc/src/views/volunteer/work.vue`（或扩展）、入口文案「工作台」

- 我被指派的家访 / 我报名的 / 可报名的
- 报名 / 取消报名

### Task 4: 消息通知

指派、报名、取消 → sendMessage。

---

执行方式：Inline（任务 API 耦合紧）。
