# Story 01: 体验官管理 — 功能规格说明书（Spec）

> **遵循 Superpowers 工作流标准编写**
> 
> 状态：已实现 ✅ | 最后更新：2026-05-22 | 负责人：AI 辅助编写

---

## 1. 用户故事

**作为** 系统管理员，
**我想要** 维护一线体验官的基础信息（增删改查、批量导入导出、接口人标记），
**以便** 在其他业务模块（工单、评审、培训）中准确关联到具体人员，并追踪数据操作历史。

**业务价值：**
- 体验官是系统的核心主数据，所有业务单据（工单、评审、培训）都依赖此数据
- 接口人标记用于区分各区域的联络责任人，影响看板统计和通知逻辑
- 操作日志满足数据审计合规要求

---

## 2. 验收标准（Acceptance Criteria）

### AC-1: 分页查询体验官
```gherkin
Given 系统中已存在体验官数据
When 管理员访问体验官管理页面
Then 页面默认展示第 1 页，每页 10 条记录
And 列表按"接口人优先 > 地市升序 > 姓名升序"排序
```

**筛选条件：**
| 条件字段 | 匹配方式 | 说明 |
|---------|---------|------|
| 地市 | 精确匹配 | 下拉选择江苏省 13 个地市 |
| 姓名 | 模糊匹配（LIKE） | 支持部分匹配 |
| 电话 | 模糊匹配（LIKE） | 支持部分匹配 |
| 是否接口人 | 精确匹配 | 是/否/不限 |

### AC-2: 新增体验官
```gherkin
Given 管理员填写体验官表单
When 提交表单时
Then 系统校验：地市必填、姓名必填（纯中文字符）、电话格式（11 位手机号，可选但建议填写）、邮箱格式（可选）、**手机号全局唯一**
And 保存成功后记录操作日志（操作类型=新增）
And 接口人字段默认为"否"
And 如果设置为接口人，自动清除该地市其他人的接口人标识
```

### AC-3: 编辑体验官
```gherkin
Given 管理员选择一条体验官记录点击编辑
When 修改信息后提交
Then 系统校验与新增相同规则（含手机号判重，编辑时排除自身）
And 更新成功后记录操作日志（操作类型=编辑，记录的是**变更后**的数据快照）
And 保留原有创建时间，更新更新时间
```

### AC-4: 删除体验官
```gherkin
Given 管理员点击单条记录的删除按钮
When 确认删除后
Then 系统物理删除该记录
And 记录操作日志（操作类型=删除，包含删除前完整数据快照）
```

### AC-5: 批量删除
```gherkin
Given 管理员勾选多条记录
When 点击批量删除并确认
Then 系统批量删除选中记录
And 为每条记录生成独立操作日志
```

### AC-6: 接口人标记
```gherkin
Given 管理员点击"设为接口人"或"取消接口人"
When 操作成功
Then 该体验官的接口人状态实时切换
And 同一地市仅允许一个接口人（自动清除其他人的接口人标识）
And 列表排序自动更新（接口人置顶）
```

**注意：** 接口人切换操作当前**不记录**操作日志（如需审计，需扩展 `setContact` 方法）。

### AC-7: Excel 批量导入
```gherkin
Given 管理员下载导入模板并填写数据
When 上传 Excel 文件（.xlsx/.xls）
Then 系统逐行校验：地市有效性、姓名非空、电话格式
And 返回导入结果：成功条数、失败条数及具体失败原因
And 每成功导入一条记录生成操作日志（操作类型=批量新增）
```

**导入模板字段：**
| 字段 | 必填 | 格式校验 |
|------|------|---------|
| 地市 | 是 | 江苏省 13 个地市之一 |
| 姓名 | 是 | 纯中文字符 |
| 电话 | 是 | 11 位手机号，1 开头 |
| 邮箱 | 否 | 标准邮箱格式 |
| 角色 | 否 | 文本，≤50 字符 |
| 备注 | 否 | 文本，≤500 字符 |

**前后端校验差异说明：**
- 前端表单：电话**必填**（`required: true`）
- 后端新增/编辑 API：电话**可选**（只在有值时校验格式和判重）
- 后端导入：电话**必填**（空值直接失败）
- 建议：统一为必填，避免前后端不一致导致的困惑

### AC-8: Excel 导出
```gherkin
Given 管理员设置筛选条件或全量
When 点击导出按钮
Then 系统生成带样式的 Excel 文件
And 文件名为固定名称"体验官列表"
And 导出数据与当前筛选结果一致
```

### AC-9: 操作日志审计
```gherkin
Given 任何体验官数据发生变更
When 变更操作完成
Then 系统在 t_experimenter_log 表中记录：
  - 操作类型（新增/编辑/删除/批量新增/批量删除）
  - 操作人（从请求头 X-User-Name 获取，缺省为"系统管理员"）
  - 操作时间
  - 数据快照（**删除**记录变更**前**快照；**编辑**记录变更**后**快照；**新增**记录新增后的数据）
```

### AC-10: 前端复制功能
```gherkin
Given 用户悬停或点击表格中的邮箱、角色、备注字段
When 点击该字段
Then 内容被复制到剪贴板
And 显示复制成功提示
```

---

## 3. 功能范围边界

### 3.1 在范围内（In Scope）
- ✅ 体验官 CRUD（增删改查）
- ✅ 分页列表展示（含排序、筛选）
- ✅ 批量导入（Excel，含校验和错误反馈）
- ✅ 批量导出（Excel，含样式）
- ✅ 接口人快速标记/取消
- ✅ 操作日志自动记录
- ✅ 前端一键复制文本
- ✅ 全量下拉查询（供其他模块使用 `/api/experimenter/all`）

### 3.2 不在范围内（Out of Scope）
- ❌ 用户登录/权限系统（当前从请求头取操作人）
- ❌ 数据权限（如地市隔离，当前所有用户可见全部数据）
- ❌ 体验官与工单/评审/培训的自动关联逻辑
- ❌ 体验官活跃度统计
- ❌ 操作日志的前端查询页面
- ❌ 导入的异步队列（大文件可能超时）
- ❌ 接口人切换操作日志（`setContact` 未调用日志服务）

---

## 4. 技术方案

### 4.1 架构概览

```
前端 (Vue 2)                          后端 (Spring Boot 2.7)
├─ Experimenter.vue  ───────────────► ├─ ExperimenterController
├─ api/experimenter.js                │   ├─ /list     → queryPage
│   ├─ request.js (Axios)             │   ├─ /all      → listAll
│   │   └─ baseURL: /api              │   ├─ /{id}     → getById
│   │                                 │   ├─ /add      → saveExperimenter
│   │                                 │   ├─ /update   → saveExperimenter
│   │                                 │   ├─ /delete   → deleteExperimenter
│   │                                 │   ├─ /batchDelete
│   │                                 │   ├─ /export   → exportExcel
│   │                                 │   ├─ /import   → importExcel
│   │                                 │   ├─ /template → downloadTemplate
│   │                                 │   └─ /setContact/{id} → setContact
│   │                                 │
│   │                                 ├─ ExperimenterServiceImpl
│   │                                 │   ├─ queryPage (MyBatis-Plus 分页)
│   │                                 │   ├─ saveExperimenter (新增/编辑)
│   │                                 │   ├─ deleteExperimenter (含日志)
│   │                                 │   ├─ importExperimenters (Excel)
│   │                                 │   ├─ exportExcel (EasyExcel)
│   │                                 │   └─ setContact (接口人切换)
│   │                                 │
│   │                                 ├─ ExperimenterLogServiceImpl
│   │                                 │   └─ 操作日志写入
│   │                                 │
│   │                                 └─ ExperimenterMapper (MyBatis-Plus)
│   │
└─ 前端路由: /experimenter           └─ 数据库: t_experimenter + t_experimenter_log
```

### 4.2 关键技术决策

| 决策 | 选型 | 理由 |
|------|------|------|
| ORM | MyBatis-Plus | 简化分页、CRUD，与现有技术栈一致 |
| Excel 处理 | EasyExcel (Alibaba) | 流式读写，大文件不 OOM，自动样式 |
| 排序规则 | SQL `ORDER BY is_contact DESC, city ASC, name ASC` | 接口人优先展示，同地市聚类 |
| 日志记录 | `@Async` 异步写入 | 避免阻塞主业务线程；注意：异步不在同一事务中，极端情况下可能出现数据已改但日志未写 |
| 删除策略 | 物理删除 + 日志快照 | `removeById()` 物理删除，日志在删除前记录完整快照；误删后可通过日志手动恢复 |
| 接口人互斥 | 同一地市仅一个接口人 | `clearOtherContact()` 在设置接口人前自动清除该地市其他人的接口人标识 |

---

## 5. 接口契约

### 5.1 接口清单

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/experimenter/list` | 分页查询 |
| GET | `/api/experimenter/all` | 获取全部（下拉用） |
| GET | `/api/experimenter/{id}` | 根据 ID 获取 |
| POST | `/api/experimenter/add` | 新增 |
| PUT | `/api/experimenter/update` | 更新 |
| DELETE | `/api/experimenter/delete/{id}` | 删除 |
| DELETE | `/api/experimenter/batchDelete` | 批量删除 |
| GET | `/api/experimenter/export` | 导出 Excel |
| GET | `/api/experimenter/template` | 下载导入模板 |
| POST | `/api/experimenter/import` | 批量导入 |
| PUT | `/api/experimenter/setContact/{id}?isContact={0\|1}` | 设置接口人 |

### 5.2 请求/响应示例

**分页查询：**
```http
GET /api/experimenter/list?city=苏州&name=张&current=1&size=10
```
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [
      {
        "id": 1,
        "city": "苏州",
        "name": "张三",
        "phone": "13800138000",
        "email": "zhangsan@example.com",
        "role": "高级工程师",
        "remark": "负责苏州区域",
        "isContact": 1,
        "createTime": "2026-05-20T10:00:00",
        "updateTime": "2026-05-20T10:00:00"
      }
    ],
    "total": 1,
    "current": 1,
    "size": 10
  }
}
```

**新增体验官：**
```http
POST /api/experimenter/add
Content-Type: application/json
X-User-Name: admin

{
  "city": "南京",
  "name": "李四",
  "phone": "13900139000",
  "email": "lisi@example.com",
  "role": "产品经理",
  "remark": "",
  "isContact": 0
}
```

**导入响应：**
```json
{
  "code": 200,
  "message": "success",
  "data": "导入完成：成功 15 条，失败 2 条。失败原因：第3行姓名格式错误；第8行电话格式不正确。"
}
```

---

## 6. 数据模型

### 6.1 体验官表 `t_experimenter`

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 主键 |
| city | VARCHAR(20) | NOT NULL | 地市（江苏省 13 地市之一） |
| name | VARCHAR(50) | NOT NULL | 姓名（2-20 位中文） |
| phone | VARCHAR(20) | NULL | 电话（11 位手机号） |
| email | VARCHAR(100) | NULL | 邮箱 |
| role | VARCHAR(50) | NULL | 角色 |
| remark | VARCHAR(500) | NULL | 备注 |
| is_contact | TINYINT | DEFAULT 0 | 是否接口人（0-否，1-是） |
| create_time | DATETIME | DEFAULT CURRENT_TIMESTAMP | 创建时间 |
| update_time | DATETIME | ON UPDATE CURRENT_TIMESTAMP | 更新时间 |

**索引：**
- `idx_city` — 地市筛选
- `idx_name` — 姓名筛选
- `idx_is_contact` — 接口人筛选

### 6.2 操作日志表 `t_experimenter_log`

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT PK | 主键 |
| operation_type | VARCHAR(20) | 操作类型 |
| operator | VARCHAR(50) | 操作人 |
| operation_time | DATETIME | 操作时间 |
| experimenter_id | BIGINT | 体验官 ID |
| city, name, phone, email, role, remark | — | 删除/编辑时的数据快照 |
| is_contact | TINYINT | 接口人状态快照 |
| detail | VARCHAR(500) | 操作详情 |

---

## 7. 测试策略

### 7.1 单元测试（后端 Service 层）

| 测试场景 | 输入 | 预期结果 |
|---------|------|---------|
| 分页查询-无条件 | current=1, size=10 | 返回全部数据，按接口人+地市+姓名排序 |
| 分页查询-按地市 | city="苏州" | 仅返回苏州数据 |
| 分页查询-按姓名模糊 | name="张" | 返回姓名含"张"的记录 |
| 新增-正常 | 完整合法数据 | 数据入库，生成日志，返回成功 |
| 新增-姓名为空 | name="" | 抛出 BusinessException，数据不入库 |
| 新增-电话格式错误 | phone="123" | 抛出 BusinessException |
| 编辑-正常 | 修改后的合法数据 | 数据更新，生成编辑日志 |
| 删除-正常 | id=1 | 记录删除，生成删除日志（含快照） |
| 批量删除 | ids=[1,2,3] | 3 条记录删除，3 条日志 |
| 导入-全部成功 | 15 行合法数据 | 15 条记录入库，15 条日志 |
| 导入-部分失败 | 2 行非法 + 3 行合法 | 3 条成功，2 条失败反馈 |
| 接口人切换 | id=1, isContact=1 | is_contact 字段更新为 1 |

### 7.2 集成测试（Controller + Service + DB）

| 场景 | 验证点 |
|------|--------|
| 端到端 CRUD | 请求 → 数据库 → 响应全链路 |
| Excel 导入导出 | 文件格式、数据一致性、样式 |
| 并发编辑 | 无乐观锁，验证最后写入生效 |
| 大数据量分页 | 万级数据分页响应时间 < 500ms |

### 7.3 前端 E2E 测试（关键路径）

| 场景 | 操作步骤 |
|------|---------|
| 新增流程 | 点击新增 → 填写表单 → 提交 → 列表刷新 → 数据正确 |
| 编辑流程 | 点击编辑 → 修改数据 → 提交 → 列表更新 |
| 导入流程 | 下载模板 → 填写 → 上传 → 查看结果提示 → 列表刷新 |
| 接口人标记 | 点击设为接口人 → 状态切换 → 列表排序更新 |
| 复制功能 | 点击邮箱 → 提示复制成功 → 剪贴板内容正确 |

---

## 8. 已知限制与风险

| 限制/风险 | 影响 | 缓解措施 |
|----------|------|---------|
| 无乐观锁 | 并发编辑可能覆盖 | 当前业务并发低，暂不加锁；未来可加 version 字段 |
| 导入大文件超时 | 前端超时 60s，超大 Excel 可能失败 | 限制单文件 5000 行；未来可改异步队列 |
| 操作人无认证 | 从请求头取 X-User-Name，可被伪造 | 未来接入统一认证后替换 |
| 物理删除 | 误删后只能通过日志恢复 | 操作日志保留完整快照，可手动恢复 |
| 无数据权限 | 所有用户可见全部地市数据 | 当前为内网系统，风险可控 |

---

## 9. 依赖关系

### 上游依赖（本 Story 依赖的）
- 数据库 `t_experimenter` 和 `t_experimenter_log` 表已初始化
- MyBatis-Plus 分页插件已配置
- EasyExcel 依赖已引入

### 下游依赖（依赖本 Story 的）
- 工单模块：通过 `ExperimenterService.getByNameAndCity()` 关联体验官
- 看板模块：通过 `dashboardMapper.getAllCities()` 获取地市列表（间接依赖体验官数据）
- 评审/培训模块：可能通过姓名关联体验官

---

## 10. 完成定义（Definition of Done）

- [ ] 所有 AC（AC-1 至 AC-10）通过手动验证
- [ ] Service 层核心方法单元测试覆盖率 ≥ 80%
- [ ] 接口响应时间：分页查询 < 200ms（1000 条数据）
- [ ] Excel 导入/导出功能在 Chrome/Edge 浏览器验证通过
- [ ] 操作日志在每次数据变更后正确记录
- [ ] 代码符合 AGENTS.md 中的后端规范（分层、Result 包装、异常处理）
- [ ] 前端布局符合 `docs/frontend-layout-guidelines.md`
- [ ] 数据库变更已同步到 `yxtyg-admin/src/main/resources/db/init.sql`
