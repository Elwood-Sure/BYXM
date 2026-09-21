# API 接口文档

## 概述

- **基础路径**: `/api`
- **认证方式**: JWT Bearer Token（请求头 `Authorization: Bearer <token>`）
- **响应格式**: 统一使用 `Result<T>` 结构
- **分页响应**: `{ total, page, size, records: [...] }`

### 通用响应结构

```json
{
  "code": 200,
  "message": "success",
  "data": { ... }
}
```

### 错误响应示例

```json
{
  "code": 4001,
  "message": "该动物已被领养，无法重复申请",
  "data": null
}
```

```json
{
  "code": 401,
  "message": "token已过期，请重新登录",
  "data": null
}
```

---

## 一、认证接口 `/api/auth/*`

无需认证。

### 1.1 用户注册

| 属性 | 值 |
|------|-----|
| **方法** | `POST` |
| **路径** | `/api/auth/register` |
| **认证** | 无 |

**请求体**:

```json
{
  "username": "zhangsan",
  "password": "Abc@123456",
  "phone": "13800138000",
  "email": "zhangsan@example.com"
}
```

**响应**:

```json
{ "code": 200, "message": "注册成功", "data": null }
```

---

### 1.2 用户登录

| 属性 | 值 |
|------|-----|
| **方法** | `POST` |
| **路径** | `/api/auth/login` |
| **认证** | 无 |

**请求体**:

```json
{
  "username": "zhangsan",
  "password": "Abc@123456"
}
```

**响应**:

```json
{
  "code": 200,
  "message": "登录成功",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiIs...",
    "user": {
      "id": 1,
      "username": "zhangsan",
      "phone": "13800138000",
      "email": "zhangsan@example.com",
      "avatarUrl": "/uploads/avatars/xxx.jpg",
      "role": "USER"
    }
  }
}
```

---

### 1.3 Token 刷新

| 属性 | 值 |
|------|-----|
| **方法** | `POST` |
| **路径** | `/api/auth/refresh` |
| **认证** | Bearer Token（旧 token） |

**响应**:

```json
{
  "code": 200,
  "message": "token刷新成功",
  "data": { "token": "eyJhbGciOiJI..." }
}
```

---

## 二、公开动物接口 `/api/public/animals`

无需认证。

### 2.1 动物分页列表

| 属性 | 值 |
|------|-----|
| **方法** | `GET` |
| **路径** | `/api/public/animals` |
| **认证** | 无 |

**Query 参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `page` | int | 否 | 页码（默认 1） |
| `size` | int | 否 | 每页条数（默认 10） |
| `status` | string | 否 | 状态筛选：`待领养` / `已领养` |
| `species` | string | 否 | 物种筛选：`猫` / `狗` / `其他` |
| `keyword` | string | 否 | 搜索关键词（名称 / 品种） |
| `sortField` | string | 否 | 排序字段（默认 `create_time`） |
| `sortOrder` | string | 否 | 排序方向：`asc` / `desc` |

**响应**:

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 100,
    "page": 1,
    "size": 10,
    "records": [
      {
        "id": 1,
        "name": "小白",
        "species": "猫",
        "breed": "中华田园猫",
        "age": 2,
        "gender": "母",
        "size": "小型",
        "healthStatus": "健康",
        "vaccinated": "是",
        "sterilized": "是",
        "description": "一只温顺的白色猫咪",
        "imageUrls": ["/uploads/animals/xxx.jpg", "/uploads/animals/yyy.jpg"],
        "status": "待领养",
        "shelterLocation": "北京市朝阳区",
        "createTime": "2024-01-01T12:00:00",
        "updateTime": "2024-01-01T12:00:00"
      }
    ]
  }
}
```

---

### 2.2 动物详情

| 属性 | 值 |
|------|-----|
| **方法** | `GET` |
| **路径** | `/api/public/animals/{id}` |
| **认证** | 无 |

**路径参数**:

| 参数 | 类型 | 说明 |
|------|------|------|
| `id` | long | 动物 ID |

**响应**:

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "name": "小白",
    "species": "猫",
    "breed": "中华田园猫",
    "age": 2,
    "gender": "母",
    "size": "小型",
    "healthStatus": "健康",
    "vaccinated": "是",
    "sterilized": "是",
    "description": "一只温顺的白色猫咪，已做过绝育手术，性格粘人。",
    "imageUrls": ["/uploads/animals/xxx.jpg", "/uploads/animals/yyy.jpg"],
    "status": "待领养",
    "shelterLocation": "北京市朝阳区",
    "createTime": "2024-01-01T12:00:00",
    "updateTime": "2024-01-01T12:00:00"
  }
}
```

---

## 三、用户端接口 `/api/*`

所有接口需携带 JWT Bearer Token，角色为 `USER` 及以上。

### 3.1 个人信息获取

| 属性 | 值 |
|------|-----|
| **方法** | `GET` |
| **路径** | `/api/user/profile` |
| **认证** | Bearer Token |

**响应**:

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "username": "zhangsan",
    "phone": "13800138000",
    "email": "zhangsan@example.com",
    "avatarUrl": "/uploads/avatars/xxx.jpg",
    "role": "USER",
    "status": "正常",
    "lastLoginTime": "2024-06-01T10:00:00",
    "createTime": "2024-01-01T08:00:00"
  }
}
```

---

### 3.2 编辑个人信息

| 属性 | 值 |
|------|-----|
| **方法** | `PUT` |
| **路径** | `/api/user/profile` |
| **认证** | Bearer Token |

**请求体**:

```json
{
  "phone": "13900139000",
  "email": "newemail@example.com",
  "avatarUrl": "/uploads/avatars/new.jpg"
}
```

**响应**:

```json
{ "code": 200, "message": "修改成功", "data": null }
```

---

### 3.3 修改密码

| 属性 | 值 |
|------|-----|
| **方法** | `PUT` |
| **路径** | `/api/user/password` |
| **认证** | Bearer Token |

**请求体**:

```json
{
  "oldPassword": "Abc@123456",
  "newPassword": "NewPwd@789"
}
```

**响应**:

```json
{ "code": 200, "message": "密码修改成功", "data": null }
```

---

### 3.4 提交领养申请

| 属性 | 值 |
|------|-----|
| **方法** | `POST` |
| **路径** | `/api/adoption/apply` |
| **认证** | Bearer Token |

**请求体**:

```json
{
  "animalId": 1,
  "applicantName": "张三",
  "phone": "13800138000",
  "email": "zhangsan@example.com",
  "address": "北京市朝阳区某某小区 3-502",
  "housingType": "自有",
  "hasExperience": "是",
  "reason": "我有养猫经验，家中已有猫粮、猫砂等基础设备，可以提供良好的生活环境。"
}
```

**响应**:

```json
{
  "code": 200,
  "message": "申请已提交，请等待审核",
  "data": { "id": 10 }
}
```

---

### 3.5 我的领养申请列表

| 属性 | 值 |
|------|-----|
| **方法** | `GET` |
| **路径** | `/api/adoption/my-applications` |
| **认证** | Bearer Token |

**Query 参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `page` | int | 否 | 页码（默认 1） |
| `size` | int | 否 | 每页条数（默认 10） |
| `status` | string | 否 | 状态筛选：`待审核` / `审核通过` / `已拒绝` / `已签署协议` |

**响应**:

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 3,
    "page": 1,
    "size": 10,
    "records": [
      {
        "id": 10,
        "animalId": 1,
        "animalName": "小白",
        "animalImage": "/uploads/animals/xxx.jpg",
        "applicantName": "张三",
        "phone": "13800138000",
        "status": "待审核",
        "reviewComment": null,
        "createTime": "2024-06-01T10:30:00",
        "reviewTime": null
      }
    ]
  }
}
```

---

### 3.6 领养申请详情

| 属性 | 值 |
|------|-----|
| **方法** | `GET` |
| **路径** | `/api/adoption/my-applications/{id}` |
| **认证** | Bearer Token |

---

### 3.7 发布救助信息

| 属性 | 值 |
|------|-----|
| **方法** | `POST` |
| **路径** | `/api/rescue/report` |
| **认证** | Bearer Token |

**请求体**:

```json
{
  "location": "北京市海淀区中关村大街 50 号",
  "description": "在路边发现一只受伤的橘猫，右后腿疑似骨折，需要紧急救助。",
  "images": ["/uploads/rescues/xxx.jpg"],
  "animalCount": 1
}
```

**响应**:

```json
{
  "code": 200,
  "message": "救助信息已上报",
  "data": { "id": 5 }
}
```

---

### 3.8 我的救助上报列表

| 属性 | 值 |
|------|-----|
| **方法** | `GET` |
| **路径** | `/api/rescue/my-reports` |
| **认证** | Bearer Token |

**Query 参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `page` | int | 否 | 页码（默认 1） |
| `size` | int | 否 | 每页条数（默认 10） |
| `status` | string | 否 | 状态筛选 |

---

### 3.9 救助详情

| 属性 | 值 |
|------|-----|
| **方法** | `GET` |
| **路径** | `/api/rescue/my-reports/{id}` |
| **认证** | Bearer Token |

---

### 3.10 文件上传（图片）

| 属性 | 值 |
|------|-----|
| **方法** | `POST` |
| **路径** | `/api/upload/image` |
| **认证** | Bearer Token |
| **Content-Type** | `multipart/form-data` |

**约束**:
- 仅允许 `jpg`、`jpeg`、`png`、`webp` 格式
- 单张不超过 5MB
- 单次请求不超过 20MB

**响应**:

```json
{
  "code": 200,
  "message": "上传成功",
  "data": { "url": "/uploads/2024/06/xxxxx.jpg" }
}
```

---

## 四、管理端接口 `/api/admin/*`

所有接口需携带 JWT Bearer Token，角色为 `ADMIN` 或 `SUPER_ADMIN`。

### 4.1 动物管理 CRUD

#### 4.1.1 动物列表（含已删除）

| 属性 | 值 |
|------|-----|
| **方法** | `GET` |
| **路径** | `/api/admin/animals` |
| **认证** | Bearer Token（ADMIN） |

**Query 参数**: 同公开列表，额外支持 `isDeleted` 筛选。

---

#### 4.1.2 新增动物

| 属性 | 值 |
|------|-----|
| **方法** | `POST` |
| **路径** | `/api/admin/animals` |
| **认证** | Bearer Token（ADMIN） |

**请求体**:

```json
{
  "name": "小黑",
  "species": "狗",
  "breed": "拉布拉多",
  "age": 1,
  "gender": "公",
  "size": "大型",
  "healthStatus": "健康",
  "vaccinated": "是",
  "sterilized": "否",
  "description": "活泼好动的黑色拉布拉多幼犬",
  "imageUrls": ["/uploads/animals/dog1.jpg"],
  "status": "待领养",
  "shelterLocation": "北京市朝阳区救助站"
}
```

**响应**:

```json
{
  "code": 200,
  "message": "新增成功",
  "data": { "id": 20 }
}
```

---

#### 4.1.3 编辑动物

| 属性 | 值 |
|------|-----|
| **方法** | `PUT` |
| **路径** | `/api/admin/animals/{id}` |
| **认证** | Bearer Token（ADMIN） |

---

#### 4.1.4 删除动物（逻辑删除）

| 属性 | 值 |
|------|-----|
| **方法** | `DELETE` |
| **路径** | `/api/admin/animals/{id}` |
| **认证** | Bearer Token（ADMIN） |

**响应**:

```json
{ "code": 200, "message": "删除成功", "data": null }
```

---

#### 4.1.5 动物状态变更

| 属性 | 值 |
|------|-----|
| **方法** | `PATCH` |
| **路径** | `/api/admin/animals/{id}/status` |
| **认证** | Bearer Token（ADMIN） |

**请求体**:

```json
{ "status": "已领养" }
```

---

#### 4.1.6 动物图片上传

| 属性 | 值 |
|------|-----|
| **方法** | `POST` |
| **路径** | `/api/admin/animals/upload` |
| **认证** | Bearer Token（ADMIN） |
| **Content-Type** | `multipart/form-data` |

---

#### 4.1.7 批量删除动物

| 属性 | 值 |
|------|-----|
| **方法** | `POST` |
| **路径** | `/api/admin/animals/batch-delete` |
| **认证** | Bearer Token（ADMIN） |

**请求体**:

```json
{ "ids": [1, 2, 3] }
```

---

### 4.2 领养审核

#### 4.2.1 领养申请列表

| 属性 | 值 |
|------|-----|
| **方法** | `GET` |
| **路径** | `/api/admin/adoption/list` |
| **认证** | Bearer Token（ADMIN） |

**Query 参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `page` | int | 否 | 页码 |
| `size` | int | 否 | 每页条数 |
| `status` | string | 否 | 状态筛选 |
| `keyword` | string | 否 | 申请人姓名/电话搜索 |

---

#### 4.2.2 领养申请详情

| 属性 | 值 |
|------|-----|
| **方法** | `GET` |
| **路径** | `/api/admin/adoption/{id}` |
| **认证** | Bearer Token（ADMIN） |

---

#### 4.2.3 审核领养申请

| 属性 | 值 |
|------|-----|
| **方法** | `POST` |
| **路径** | `/api/admin/adoption/{id}/review` |
| **认证** | Bearer Token（ADMIN） |

**请求体**:

```json
{
  "status": "审核通过",
  "comment": "经核实，申请人具备领养条件，同意领养。"
}
```

或

```json
{
  "status": "已拒绝",
  "comment": "申请人居住条件不符合领养要求。"
}
```

**约束**:
- 拒绝时必须填写 `comment`
- 审核通过后系统自动将动物状态变更为「已领养」
- 操作写入日志表

---

### 4.3 救助管理

#### 4.3.1 救助信息列表

| 属性 | 值 |
|------|-----|
| **方法** | `GET` |
| **路径** | `/api/admin/rescues/list` |
| **认证** | Bearer Token（ADMIN） |

**Query 参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `page` | int | 否 | 页码 |
| `size` | int | 否 | 每页条数 |
| `status` | string | 否 | 状态筛选 |

---

#### 4.3.2 救助详情

| 属性 | 值 |
|------|-----|
| **方法** | `GET` |
| **路径** | `/api/admin/rescues/{id}` |
| **认证** | Bearer Token（ADMIN） |

---

#### 4.3.3 接单处理（状态变更）

| 属性 | 值 |
|------|-----|
| **方法** | `PATCH` |
| **路径** | `/api/admin/rescues/{id}/handle` |
| **认证** | Bearer Token（ADMIN） |

**请求体**:

```json
{
  "status": "处理中",
  "followNotes": "已联系上报人，派出救助小队前往现场。"
}
```

**状态流转**: `待处理` → `处理中` → `已救助` → `已结案` 或 `无法处理`

---

### 4.4 用户管理

#### 4.4.1 用户列表

| 属性 | 值 |
|------|-----|
| **方法** | `GET` |
| **路径** | `/api/admin/users` |
| **认证** | Bearer Token（ADMIN） |

**Query 参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `page` | int | 否 | 页码 |
| `size` | int | 否 | 每页条数 |
| `keyword` | string | 否 | 用户名/手机号搜索 |
| `status` | string | 否 | 状态筛选：`正常` / `禁用` |
| `role` | string | 否 | 角色筛选 |

---

#### 4.4.2 用户状态变更（禁用/启用）

| 属性 | 值 |
|------|-----|
| **方法** | `PATCH` |
| **路径** | `/api/admin/users/{id}/status` |
| **认证** | Bearer Token（ADMIN） |

**请求体**:

```json
{ "status": "禁用" }
```

**约束**: 操作写入日志表；不能禁用自己。

---

### 4.5 操作日志

#### 4.5.1 日志列表

| 属性 | 值 |
|------|-----|
| **方法** | `GET` |
| **路径** | `/api/admin/logs` |
| **认证** | Bearer Token（ADMIN） |

**Query 参数**:

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `page` | int | 否 | 页码 |
| `size` | int | 否 | 每页条数 |
| `username` | string | 否 | 操作人搜索 |
| `action` | string | 否 | 操作类型筛选 |
| `startTime` | string | 否 | 开始时间 |
| `endTime` | string | 否 | 结束时间 |

**响应**:

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "total": 50,
    "page": 1,
    "size": 10,
    "records": [
      {
        "id": 1,
        "userId": 2,
        "username": "admin",
        "action": "审核领养",
        "targetType": "adoption_apply",
        "targetId": 10,
        "detail": "审核通过领养申请 #10，动物「小白」",
        "ipAddress": "192.168.1.100",
        "createTime": "2024-06-01T14:30:00"
      }
    ]
  }
}
```

---

### 4.6 数据统计

#### 4.6.1 仪表盘统计

| 属性 | 值 |
|------|-----|
| **方法** | `GET` |
| **路径** | `/api/admin/statistics/dashboard` |
| **认证** | Bearer Token（ADMIN） |

**响应**:

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "totalAnimals": 120,
    "adoptedAnimals": 80,
    "adoptionRate": 66.7,
    "pendingAdoptions": 15,
    "pendingRescues": 8,
    "totalUsers": 300,
    "rescueCompletionRate": 75.0,
    "animalTrend": [
      { "month": "2024-01", "count": 10 },
      { "month": "2024-02", "count": 15 }
    ],
    "userGrowth": [
      { "month": "2024-01", "count": 50 },
      { "month": "2024-02", "count": 80 }
    ],
    "speciesDistribution": [
      { "species": "猫", "count": 60 },
      { "species": "狗", "count": 50 },
      { "species": "其他", "count": 10 }
    ]
  }
}
```

---

## 五、状态码速查

| 状态码 | 含义 |
|--------|------|
| `200` | 请求成功 |
| `400` | 请求参数校验失败 |
| `401` | 未认证 / token 过期 / 密码错误 |
| `403` | 无权限（角色不足） |
| `404` | 资源不存在 |
| `409` | 业务冲突（如动物已领养无法重复申请） |
| `4001` | 业务异常 |
| `500` | 服务器内部异常 |

---

## 六、WebSocket（可选）

可用于实时推送审核结果通知。

| 属性 | 值 |
|------|-----|
| 连接路径 | `/ws/notification` |
| 认证 | Bearer Token（query 参数 `token`） |
| 说明 | 管理员审核领养申请后，向申请人实时推送审核结果 |