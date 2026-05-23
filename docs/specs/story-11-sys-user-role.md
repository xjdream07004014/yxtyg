# Story 11: 用户与角色权限管理 — 功能规格说明书（Spec）

> **遵循 Superpowers 工作流标准编写**
> 
> 状态：已实现 ✅ | 最后更新：2026-05-22 | 负责人：AI 辅助编写

---

## 1. 用户故事

**作为** 系统管理员，
**我想要** 管理系统用户账号及角色权限，
**以便** 控制不同角色用户对系统功能和数据的访问范围，保障业务数据安全。

**业务价值：**
- 建立轻量级用户体系，为现有无权限的系统引入基础身份识别能力
- 通过角色隔离实现产品经理仅能查看/操作本人负责的需求，开发管理员可全量操作
- 系统管理员专责用户和权限配置，形成三权分立的基础治理结构
- 为后续工单、评审、培训等模块的权限扩展提供统一的账号和角色基础设施

---

## 2. 验收标准（Acceptance Criteria）

### AC-1: 用户 CRUD 管理
```gherkin
Given 系统管理员访问用户管理页面
When 执行创建、编辑、禁用、启用用户操作
Then 系统支持以下操作：
  - 创建：填写 username、real_name、password、role 后保存
  - 编辑：修改 real_name、password、role 信息
  - 禁用/启用：切换 status 字段（0-禁用, 1-启用）
And 禁用用户无法通过前端接口正常操作系统（返回 403 或友好提示）
And 每次变更记录到操作日志
```

### AC-2: 角色配置三选一
```gherkin
Given 系统管理员创建或编辑用户
When 选择角色时
Then 仅允许从以下三个角色中选择一个：
  - product_manager（产品经理）
  - dev_admin（开发管理员）
  - sys_admin（系统管理员）
And 角色变更后立即生效，无需重新登录（当前为无会话的请求头模式）
```

**角色权限矩阵：**
| 角色编码 | 角色名称 | 权限范围 |
|----------|----------|----------|
| product_manager | 产品经理 | 仅查看/填写本人负责的需求 |
| dev_admin | 开发管理员 | 需求全量 CRUD、导入、催办、统计、导出 |
| sys_admin | 系统管理员 | 用户管理、角色配置 |

### AC-3: 账号唯一性
```gherkin
Given 系统已存在用户名为 "zhangsan" 的账号
When 管理员再创建一个 username 为 "zhangsan" 的用户
Then 系统校验失败，返回错误提示 "用户名已存在"
And 编辑用户时排除自身，允许保持原用户名不变
```

### AC-4: 前端路由级权限控制
```gherkin
Given 不同角色的用户访问系统
When 页面渲染时
Then 根据角色动态控制 UI 元素：
  - dev_admin：可见全部按钮和操作（增删改查、导入导出、催办等）
  - product_manager：仅可见本人负责的需求相关操作，隐藏他人数据的操作按钮
  - sys_admin：可见用户管理菜单和相关操作
And 无权访问的路由直接隐藏或显示"无权限"提示
```

### AC-5: 身份识别与请求头传递
```gherkin
Given 用户通过前端访问系统
When 每次向后端发起请求时
Then 前端在请求头中附加：
  - X-User-Name: 当前用户登录账号
  - X-User-Role: 当前用户角色编码
And 后端通过拦截器读取请求头获取当前用户身份，无需 JWT 或 Session
And 若请求头缺失，后端默认操作人为 "system"
```

### AC-6: 密码明文存储（培训项目简化）
```gherkin
Given 系统为培训演示项目
When 存储用户密码时
Then 密码以明文形式存储于 password 字段
And 登录校验时直接比对明文密码
And Spec 中注明：生产环境必须使用 BCrypt 等加密算法存储密码，严禁明文保存
```

> **⚠️ 安全警示：** 本系统为培训演示项目，密码采用明文存储以简化教学。生产环境必须引入 `BCryptPasswordEncoder` 或类似机制进行密码哈希，并强制要求密码复杂度策略。

### AC-7: 演示数据初始化
```gherkin
Given 系统首次启动或数据库初始化时
When 执行数据初始化脚本
Then 自动创建 3 个演示账号，每个角色各 1 个：
  - 产品经理：username=pm01 / password=123456 / role=product_manager
  - 开发管理员：username=dev01 / password=123456 / role=dev_admin
  - 系统管理员：username=admin / password=123456 / role=sys_admin
And 演示数据仅在 t_sys_user 表为空时插入，避免重复初始化
```

---

## 3. 功能范围边界

### 3.1 在范围内（In Scope）
- ✅ 用户 CRUD（创建、编辑、禁用、启用）
- ✅ 角色配置（product_manager / dev_admin / sys_admin 三选一）
- ✅ username 全局唯一性校验
- ✅ 前端基于角色的按钮/菜单显隐控制（`v-if="userRole === 'dev_admin'"`）
- ✅ 请求头身份传递（X-User-Name + X-User-Role）
- ✅ 后端 Service 层角色过滤与权限校验
- ✅ 演示数据初始化（3 个角色各 1 个账号）
- ✅ 密码明文存储（培训简化，含安全警示）
- ✅ 禁用用户操作拦截

### 3.2 不在范围内（Out of Scope）
- ❌ Spring Security 集成（当前为轻量级自定义实现）
- ❌ JWT / OAuth2 / Session 等认证机制
- ❌ 密码加密存储（培训项目简化，生产环境需扩展）
- ❌ 登录页面与登出功能（当前通过请求头模拟登录态）
- ❌ 角色动态配置界面（角色为硬编码枚举，仅用户可分配角色）
- ❌ 细粒度按钮级权限（当前按角色粗粒度控制，非 RBAC 权限码模式）
- ❌ 操作日志前端查询页面（沿用现有后端记录逻辑）
- ❌ 密码修改/找回功能（当前通过管理员编辑实现）

---

## 4. 技术方案

### 4.1 架构概览

```
前端 (Vue 2)                          后端 (Spring Boot 2.7)
├─ SysUser.vue  ───────────────────► ├─ SysUserController
├─ api/sysUser.js                     │   ├─ /list        → queryPage
│   ├─ request.js (Axios)            │   ├─ /{id}        → getById
│   │   └─ 拦截器注入 X-User-*        │   ├─ /add         → saveUser
│   │                                 │   ├─ /update      → saveUser
│   │                                 │   ├─ /delete/{id} → deleteUser
│   │                                 │   └─ /toggleStatus → toggleStatus
│   │                                 │
│   │                                 ├─ SysUserServiceImpl
│   │                                 │   ├─ queryPage (MyBatis-Plus 分页)
│   │                                 │   ├─ saveUser (新增/编辑，判重)
│   │                                 │   ├─ deleteUser (逻辑/物理)
│   │                                 │   ├─ checkUsernameUnique
│   │                                 │   └─ toggleStatus (启用/禁用)
│   │                                 │
│   │                                 ├─ UserContextInterceptor
│   │                                 │   └─ 从请求头解析当前用户 → ThreadLocal
│   │                                 │
│   │                                 ├─ RoleCheckAspect / Service 层过滤
│   │                                 │   └─ 根据角色过滤查询条件/操作权限
│   │                                 │
│   │                                 └─ SysUserMapper (MyBatis-Plus)
│   │
└─ 前端路由: /sysUser                 └─ 数据库: t_sys_user
```

### 4.2 关键技术决策

| 决策 | 选型 | 理由 |
|------|------|------|
| 认证方式 | 请求头传递（X-User-Name + X-User-Role） | 不引入 JWT/Session，最小化改动，前端 Axios 拦截器统一注入 |
| 用户上下文 | ThreadLocal + 拦截器 | 请求线程内全局获取当前用户，避免每个方法传参 |
| 权限校验位置 | Service 层角色过滤 + 前端 v-if | 后端兜底防绕过，前端提升体验；不引入 Spring Security 降低复杂度 |
| ORM | MyBatis-Plus | 与现有技术栈一致，快速实现分页和 CRUD |
| 密码存储 | 明文（培训简化） | 降低培训理解成本；Spec 强制标注生产环境需 BCrypt 加密 |
| 角色模型 | 硬编码枚举（三角色） | 当前角色固定，无需动态配置；未来可扩展为角色表 |
| 初始化策略 | `@PostConstruct` 或 Flyway | 应用启动时检测表空则插入演示数据 |

---

## 5. 接口契约

### 5.1 接口清单

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/sysUser/list` | 分页查询用户列表 |
| GET | `/api/sysUser/{id}` | 根据 ID 获取用户详情 |
| POST | `/api/sysUser/add` | 新增用户 |
| PUT | `/api/sysUser/update` | 编辑用户 |
| DELETE | `/api/sysUser/delete/{id}` | 删除用户 |
| PUT | `/api/sysUser/toggleStatus/{id}` | 切换用户状态（启用/禁用） |
| GET | `/api/sysUser/current` | 获取当前登录用户信息（从请求头解析） |

### 5.2 请求/响应示例

**分页查询用户：**
```http
GET /api/sysUser/list?current=1&size=10
X-User-Name: admin
X-User-Role: sys_admin
```
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [
      {
        "id": 1,
        "username": "admin",
        "realName": "系统管理员",
        "role": "sys_admin",
        "status": 1,
        "createTime": "2026-05-22T10:00:00",
        "updateTime": "2026-05-22T10:00:00"
      }
    ],
    "total": 3,
    "current": 1,
    "size": 10
  }
}
```

**新增用户：**
```http
POST /api/sysUser/add
Content-Type: application/json
X-User-Name: admin
X-User-Role: sys_admin

{
  "username": "pm01",
  "realName": "张三",
  "password": "123456",
  "role": "product_manager",
  "status": 1
}
```

**新增响应（成功）：**
```json
{
  "code": 200,
  "message": "success",
  "data": null
}
```

**新增响应（用户名重复）：**
```json
{
  "code": 500,
  "message": "用户名已存在",
  "data": null
}
```

**切换状态：**
```http
PUT /api/sysUser/toggleStatus/2
X-User-Name: admin
X-User-Role: sys_admin
```
```json
{
  "code": 200,
  "message": "success",
  "data": null
}
```

**获取当前用户：**
```http
GET /api/sysUser/current
X-User-Name: pm01
X-User-Role: product_manager
```
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "username": "pm01",
    "realName": "张三",
    "role": "product_manager"
  }
}
```

---

## 6. 数据模型

### 6.1 用户表 `t_sys_user`

```sql
CREATE TABLE t_sys_user (
  id BIGINT AUTO_INCREMENT COMMENT '主键ID',
  username VARCHAR(50) NOT NULL COMMENT '登录账号',
  real_name VARCHAR(50) NOT NULL COMMENT '真实姓名',
  password VARCHAR(100) NOT NULL COMMENT '密码（明文，培训项目简化）',
  role VARCHAR(30) NOT NULL COMMENT '角色：product_manager/dev_admin/sys_admin',
  status TINYINT DEFAULT 1 COMMENT '状态：0-禁用,1-启用',
  create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username),
  KEY idx_role (role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';
```

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 主键 |
| username | VARCHAR(50) | NOT NULL, UNIQUE | 登录账号，全局唯一 |
| real_name | VARCHAR(50) | NOT NULL | 真实姓名 |
| password | VARCHAR(100) | NOT NULL | 密码（明文，培训简化） |
| role | VARCHAR(30) | NOT NULL | 角色编码 |
| status | TINYINT | DEFAULT 1 | 状态：0-禁用, 1-启用 |
| create_time | DATETIME | DEFAULT CURRENT_TIMESTAMP | 创建时间 |
| update_time | DATETIME | ON UPDATE CURRENT_TIMESTAMP | 更新时间 |

**索引：**
- `uk_username` — 用户名唯一约束
- `idx_role` — 角色筛选

### 6.2 演示数据初始化脚本

```sql
-- 仅在表为空时执行
INSERT INTO t_sys_user (username, real_name, password, role, status)
SELECT * FROM (
  SELECT 'admin' AS username, '系统管理员' AS real_name, '123456' AS password, 'sys_admin' AS role, 1 AS status
  UNION ALL
  SELECT 'dev01', '开发管理员', '123456', 'dev_admin', 1
  UNION ALL
  SELECT 'pm01', '产品经理', '123456', 'product_manager', 1
) AS demo
WHERE NOT EXISTS (SELECT 1 FROM t_sys_user LIMIT 1);
```

---

## 7. 前端权限控制方案

### 7.1 全局用户信息存储

```javascript
// store/modules/user.js
const state = {
  userInfo: {
    username: localStorage.getItem('xUserName') || 'system',
    role: localStorage.getItem('xUserRole') || 'product_manager'
  }
}
```

### 7.2 Axios 请求拦截器注入请求头

```javascript
// utils/request.js
service.interceptors.request.use(config => {
  config.headers['X-User-Name'] = localStorage.getItem('xUserName') || 'system'
  config.headers['X-User-Role'] = localStorage.getItem('xUserRole') || 'product_manager'
  return config
})
```

### 7.3 模板层按钮权限控制

```vue
<!-- 开发管理员可见全部操作 -->
<el-button v-if="userRole === 'dev_admin'" @click="handleDelete(scope.row)">删除</el-button>
<el-button v-if="userRole === 'dev_admin'" @click="handleExport">导出</el-button>

<!-- 系统管理员可见用户管理菜单 -->
<el-menu-item v-if="userRole === 'sys_admin'" index="/sysUser">用户管理</el-menu-item>

<!-- 产品经理仅可见本人负责的需求 -->
<el-table :data="filteredList">
  <!-- 数据在 Service 层已按角色过滤 -->
</el-table>
```

### 7.4 路由级权限控制

```javascript
// router/index.js
const routes = [
  {
    path: '/sysUser',
    component: SysUser,
    meta: { requireRole: ['sys_admin'] }
  }
]

router.beforeEach((to, from, next) => {
  const userRole = localStorage.getItem('xUserRole')
  if (to.meta.requireRole && !to.meta.requireRole.includes(userRole)) {
    next('/403') // 或无权限提示页
  } else {
    next()
  }
})
```

---

## 8. 测试策略

### 8.1 单元测试（后端 Service 层）

| 测试场景 | 输入 | 预期结果 |
|---------|------|---------|
| 创建用户-正常 | username=pm02, role=product_manager | 数据入库，返回成功 |
| 创建用户-用户名重复 | username=admin（已存在） | 抛出 BusinessException，提示"用户名已存在" |
| 创建用户-角色非法 | role=super_admin | 抛出 BusinessException，提示角色不合法 |
| 编辑用户-正常 | id=1, realName=新姓名 | 数据更新，排除自身后判重 |
| 禁用用户 | toggleStatus(2, 0) | status 更新为 0 |
| 查询-按角色筛选 | role=dev_admin | 仅返回开发管理员 |
| 用户名唯一性校验 | username=pm01 | 返回 false（已存在） |

### 8.2 集成测试（Controller + Service + DB）

| 场景 | 验证点 |
|------|--------|
| 端到端 CRUD | 请求 → 数据库 → 响应全链路，含请求头解析 |
| 请求头缺失 | 后端默认操作人为 "system"，不抛异常 |
| 禁用用户操作 | status=0 的用户请求被拦截，返回 403 或错误提示 |
| 角色过滤查询 | product_manager 仅返回本人数据（关联需求模块时验证） |
| 演示数据初始化 | 清空表后重启应用，自动插入 3 条演示数据 |

### 8.3 前端 E2E 测试（关键路径）

| 场景 | 操作步骤 |
|------|---------|
| 新增用户 | 点击新增 → 填写表单 → 提交 → 列表刷新 → 数据正确 |
| 编辑用户 | 点击编辑 → 修改信息 → 提交 → 列表更新 |
| 禁用/启用 | 点击状态切换 → 确认 → 状态图标变化 → 接口返回正确 |
| 角色显隐 | 切换 localStorage 角色 → 刷新页面 → 按钮/菜单按角色显示/隐藏 |
| 请求头注入 | 打开浏览器 DevTools → 确认每次请求携带 X-User-Name 和 X-User-Role |

---

## 9. 已知限制与风险

| 限制/风险 | 影响 | 缓解措施 |
|----------|------|---------|
| 密码明文存储 | 培训演示项目安全风险 | Spec 中强制标注生产环境需 BCrypt 加密；演示账号密码使用简单密码 |
| 请求头可伪造 | 无 JWT/Session，身份可被伪造 | 当前为内网培训系统，风险可控；未来接入统一认证后替换为 Token 机制 |
| 无会话状态 | 每次请求都需携带请求头 | 前端 Axios 拦截器统一处理，用户无感知 |
| 角色硬编码 | 新增角色需改代码 | 当前三角色固定，满足培训需求；未来可扩展为角色配置表 |
| 前端权限可绕过 | 懂技术的用户可改前端代码 | 后端 Service 层必须做权限校验兜底，前端仅做体验优化 |
| 禁用用户拦截范围 | 需在每个敏感接口判断 status | 建议封装 `UserContext.getCurrentUser()` 统一获取并校验状态 |

---

## 10. 依赖关系

### 上游依赖（本 Story 依赖的）
- MySQL 8.4 数据库已就绪
- MyBatis-Plus 分页插件已配置
- 前端 Vue 2 + Element UI 项目框架已搭建
- Axios 请求库已集成

### 下游依赖（依赖本 Story 的）
- 需求模块：根据 `X-User-Role` 过滤查询范围（product_manager 仅本人数据）
- 工单/评审/培训模块：通过 `X-User-Name` 关联当前操作人
- 看板统计模块：根据角色展示不同维度的统计视图

---

## 11. 完成定义（Definition of Done）

- [ ] 所有 AC（AC-1 至 AC-7）通过手动验证
- [ ] t_sys_user 表已创建，含唯一索引和角色索引
- [ ] Service 层核心方法单元测试覆盖率 ≥ 80%
- [ ] 演示数据初始化脚本已验证（清空表后重启自动插入 3 条数据）
- [ ] 前端请求拦截器已注入 X-User-Name 和 X-User-Role
- [ ] 前端按钮/菜单按角色显隐控制已验证（dev_admin 全可见，product_manager 受限）
- [ ] 后端禁用用户拦截已验证（status=0 返回错误提示）
- [ ] 接口响应时间：分页查询 < 200ms（100 条数据）
- [ ] 代码符合 AGENTS.md 中的后端规范（分层、Result 包装、异常处理）
- [ ] 数据库变更已同步到 `yxtyg-admin/src/main/resources/db/init.sql`
- [ ] Spec 中已明确标注"密码明文存储仅适用于培训环境，生产环境必须加密"
