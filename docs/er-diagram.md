# 数据库 ER 图

## 实体关系总览

```mermaid
erDiagram
    USER ||--o{ ADOPTION_APPLY : "提交"
    USER ||--o{ RESCUE_REPORT : "上报"
    USER ||--o{ LOG : "产生"
    USER |o--o{ ADOPTION_APPLY : "审核(reviewer)"
    USER |o--o{ RESCUE_REPORT : "处理(handler)"
    ANIMAL ||--o{ ADOPTION_APPLY : "被申请"

    USER {
        bigint id PK "用户ID，自增主键"
        varchar username UK "用户名，唯一"
        varchar password "BCrypt加密密码"
        varchar phone "手机号"
        varchar email "邮箱"
        varchar avatar_url "头像URL"
        varchar role "角色: USER/ADMIN/SUPER_ADMIN"
        varchar status "状态: 正常/禁用"
        datetime last_login_time "最后登录时间"
        datetime create_time "创建时间 ← 自动填充"
        datetime update_time "更新时间 ← 自动填充"
        tinyint is_deleted "逻辑删除: 0正常/1删除"
    }

    ANIMAL {
        bigint id PK "动物ID，自增主键"
        varchar name "动物名称"
        varchar species "物种: 猫/狗/其他"
        varchar breed "品种"
        int age "年龄（岁）"
        varchar gender "性别: 公/母/未知"
        varchar size "体型: 小型/中型/大型"
        varchar health_status "健康状况描述"
        varchar vaccinated "疫苗: 是/否"
        varchar sterilized "绝育: 是/否"
        text description "详细描述"
        text image_urls "图片URL，逗号分隔"
        varchar status "状态: 待领养/已领养"
        varchar shelter_location "收容地点"
        decimal lng "救助站经度(可空)"
        decimal lat "救助站纬度(可空)"
        datetime create_time "创建时间 ← 自动填充"
        datetime update_time "更新时间 ← 自动填充"
        tinyint is_deleted "逻辑删除: 0正常/1删除"
    }

    ADOPTION_APPLY {
        bigint id PK "申请ID，自增主键"
        bigint animal_id FK "关联动物ID → animal.id"
        bigint user_id FK "申请人ID → user.id"
        varchar applicant_name "申请人姓名"
        varchar phone "联系电话"
        varchar email "联系邮箱"
        varchar address "居住地址"
        varchar housing_type "住房类型: 自有/租赁/宿舍"
        varchar has_experience "养宠经验: 是/否"
        text reason "领养理由"
        varchar status "状态: 待审核/审核通过/已拒绝/已签署协议"
        text review_comment "审核意见"
        bigint reviewer_id FK "审核人ID → user.id"
        datetime create_time "申请时间 ← 自动填充"
        datetime review_time "审核时间"
        datetime update_time "更新时间 ← 自动填充"
    }

    RESCUE_REPORT {
        bigint id PK "救助ID，自增主键"
        bigint user_id FK "上报人ID → user.id"
        varchar location "发现地点"
        decimal lng "救助点经度(可空)"
        decimal lat "救助点纬度(可空)"
        text description "情况描述"
        text images "图片URL，逗号分隔"
        int animal_count "动物数量"
        varchar status "状态: 待处理/处理中/已救助/已结案/无法处理"
        bigint handler_id FK "处理人ID → user.id"
        text follow_notes "跟进记录/处理备注"
        datetime create_time "上报时间 ← 自动填充"
        datetime resolve_time "解决时间"
        datetime update_time "更新时间 ← 自动填充"
        tinyint is_deleted "逻辑删除: 0正常/1删除"
    }

    LOG {
        bigint id PK "日志ID，自增主键"
        bigint user_id FK "操作人ID → user.id"
        varchar username "操作人用户名"
        varchar action "操作类型: 审核领养/删除动物/禁启用用户/处理救助/发布资讯"
        varchar target_type "操作目标类型"
        bigint target_id "操作目标ID"
        text detail "操作详情"
        varchar ip_address "操作IP地址"
        datetime create_time "操作时间 ← 自动填充"
    }
```

---

## 表关系说明

| 关系 | 类型 | 说明 |
|------|------|------|
| USER → ADOPTION_APPLY | 1:N | 一个用户可以提交多份领养申请 |
| USER → ADOPTION_APPLY (reviewer) | 1:N | 一个管理员可以审核多份申请 |
| USER → RESCUE_REPORT | 1:N | 一个用户可以上报多条救助信息 |
| USER → RESCUE_REPORT (handler) | 1:N | 一个管理员可以处理多条救助 |
| ANIMAL → ADOPTION_APPLY | 1:N | 一个动物可以被多次申请（被拒绝后可重新申请） |
| USER → LOG | 1:N | 一个用户的操作可以产生多条日志 |

---

## 索引设计

| 表 | 索引字段 | 索引类型 | 说明 |
|----|----------|----------|------|
| `animal` | `status` | 普通索引 | 列表频繁按状态筛选（待领养/已领养） |
| `adoption_apply` | `animal_id` | 普通索引 | 按动物查询申请记录 |
| `adoption_apply` | `user_id` | 普通索引 | 按用户查询申请记录 |
| `adoption_apply` | `status` | 普通索引 | 按审核状态筛选 |
| `rescue_report` | `status` | 普通索引 | 按救助状态筛选 |
| `user` | `username` | 唯一索引 | 用户名唯一性校验 |
| `log` | `create_time` | 普通索引 | 按时间范围查询 |

---

## 枚举值定义

| 字段 | 所属表 | 可选值 |
|------|--------|--------|
| `species` | animal | `猫`、`狗`、`其他` |
| `gender` | animal | `公`、`母`、`未知` |
| `size` | animal | `小型`、`中型`、`大型` |
| `vaccinated` | animal | `是`、`否` |
| `sterilized` | animal | `是`、`否` |
| `status` | animal | `待领养`、`已领养` |
| `housing_type` | adoption_apply | `自有`、`租赁`、`宿舍` |
| `has_experience` | adoption_apply | `是`、`否` |
| `status` | adoption_apply | `待审核`、`审核通过`、`已拒绝`、`已签署协议` |
| `status` | rescue_report | `待处理`、`处理中`、`已救助`、`已结案`、`无法处理` |
| `role` | user | `USER`、`ADMIN`、`SUPER_ADMIN` |
| `status` | user | `正常`、`禁用` |
| `action` | log | `审核领养`、`删除动物`、`禁启用用户`、`处理救助`、`发布资讯` |

---

## 设计规范总结

- 主键统一使用 `BIGINT AUTO_INCREMENT`
- 所有时间字段类型为 `datetime`，命名后缀 `_time`
- `create_time` 和 `update_time` 由 MyBatis-Plus `MetaObjectHandler` 自动填充
- 逻辑删除字段 `is_deleted`：`0` = 正常，`1` = 已删除
- 动物图片 URL 以逗号分隔存储于 `image_urls` 字段（`TEXT` 类型）
- 枚举字段在数据库中以字符串形式存储，MyBatis-Plus 通过 `@EnumValue` 注解自动映射
- SQL 脚本位于 `sql/init.sql`（建表 + 初始数据）和 `sql/seed.sql`（测试数据）