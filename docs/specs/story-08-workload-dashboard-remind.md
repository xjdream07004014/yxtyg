# Story 08: 工作量核定 — 需求填写状态看板与催办

> **遵循 Superpowers 工作流标准编写**
> 
> 状态：已实现 ✅ | 最后更新：2026-05-22 | 负责人：AI 辅助编写

---

## 1. 用户故事

**作为** 开发管理员，
**我想要** 查看需求填写状态的看板并对待填写需求发起催办，
**以便** 实时掌握各需求的进度情况，及时督促产品经理完成信息填写，保障工作量核定流程按时推进。

**业务价值：**
- 看板可视化展示各状态需求数量，帮助管理员快速识别瓶颈
- 催办功能缩短需求流转周期，避免"待填写"状态长期挂起
- 催办记录可追溯，便于后续统计各产品经理的响应效率

---

## 2. 验收标准（Acceptance Criteria）

### AC-1: 分页查询需求列表
```gherkin
Given 系统中已存在工作量核定需求数据
When 开发管理员访问需求看板页面
Then 页面默认展示第 1 页，每页 10 条记录
And 列表按"创建时间降序"排序（最新创建的需求在前）
```

**筛选条件：**
| 条件字段 | 匹配方式 | 说明 |
|---------|---------|------|
| 状态 | 精确匹配 | 下拉选择：待填写/已填写/已核定/全部 |
| 产品经理 | 精确匹配 | 下拉选择（从 t_workload_demand 中聚合去重） |
| 归属系统 | 精确匹配 | 下拉选择（从 t_workload_demand 中聚合去重） |
| 关键词 | 模糊匹配（LIKE） | 对需求名称进行模糊搜索 |

### AC-2: 状态看板统计
```gherkin
Given 系统中已存在不同状态的需求数据
When 开发管理员访问需求看板页面
Then 页面顶部展示状态统计卡片（或统计行）
And 卡片分别显示：待填写数量、已填写数量、已核定数量
And 总数量 = 待填写 + 已填写 + 已核定
And 点击某个状态卡片可快速筛选对应状态的需求列表
```

**统计展示形式（二选一）：**
- **卡片式：** 三个彩色卡片横向排列，分别显示各状态名称和数量
- **表格式：** 表格上方增加一行统计摘要

### AC-3: 催办操作
```gherkin
Given 开发管理员在需求列表中看到一条"待填写"状态的需求
When 点击该行的"催办"按钮并确认
Then 系统在 t_workload_reminder 表中记录催办信息
And 被催办人为该需求的产品经理
And 催办人为当前操作用户（从请求头 X-User-Name 获取）
And 显示"催办成功"提示
And 该需求的催办次数 +1（逻辑计数，不存储于主表）
```

**限制：**
- 仅"待填写"状态的需求可发起催办
- 已填写/已核定的需求隐藏催办按钮或置灰禁用

### AC-4: 数据权限控制
```gherkin
Given 产品经理（非管理员角色）登录系统
When 访问需求看板页面
Then 仅展示其本人作为"产品经理"负责的需求
And 筛选条件中"产品经理"下拉框默认选中当前用户且不可修改
And 状态统计卡片仅统计其本人负责的需求
```

**权限规则：**
| 角色 | 数据可见范围 |
|------|-------------|
| 开发管理员 | 全部需求 |
| 产品经理 | 仅本人负责的需求 |

> **注意：** 当前角色判断简化为：请求头中是否包含特定标识；未来接入统一权限系统后替换为角色码判断。

### AC-5: 状态看板展示形式
```gherkin
Given 用户访问需求看板页面
When 页面加载完成
Then 状态统计以卡片形式展示（推荐）或表格摘要行展示
And 需求列表以表格形式展示（含分页、排序、筛选）
And 表格列包含：需求名称、产品经理、归属系统、初核工作量、初核金额、状态、操作（催办/查看）
And 状态列使用不同颜色标签区分：待填写（红色）、已填写（蓝色）、已核定（绿色）
```

### AC-6: 催办记录可追溯
```gherkin
Given 某条需求已被催办多次
When 开发管理员点击"查看催办记录"（或 hover 显示）
Then 系统展示该需求的所有催办历史
And 催办历史包含：催办人、催办时间
And 按催办时间降序排列
```

**催办记录查询方式（二选一，推荐方案 1）：**
- **方案 1：** 列表行内展开/弹窗展示该需求的催办记录
- **方案 2：** 独立页面"催办记录查询"，可按需求/产品经理筛选

---

## 3. 功能范围边界

### 3.1 在范围内（In Scope）
- ✅ 需求分页列表查询（含多条件筛选、排序）
- ✅ 状态看板统计（待填写/已填写/已核定数量）
- ✅ 对待填写需求发起催办并记录
- ✅ 数据权限隔离（产品经理仅可见本人需求）
- ✅ 状态标签颜色区分（红/蓝/绿）
- ✅ 催办历史追溯（列表内查看）
- ✅ 统计卡片点击快捷筛选

### 3.2 不在范围内（Out of Scope）
- ❌ 需求单条新增/编辑/删除（在后续 Story 中实现）
- ❌ 需求详情页面（当前列表展示核心字段）
- ❌ 真正的消息推送（催办仅记录，不触发企业微信/站内信）
- ❌ 催办次数限制（如每天最多催办 3 次）
- ❌ 催办统计报表（如各产品经理被催办次数排行）
- ❌ 自动催办（定时任务自动对待填写超期需求催办）
- ❌ 状态流转的审批流程（状态变更由其他接口驱动）
- ❌ 工作量核定计算逻辑（final_workload 的填写和核定不在本 Story）

---

## 4. 技术方案

### 4.1 架构概览

```
前端 (Vue 2)                          后端 (Spring Boot 2.7)
├─ WorkloadDashboard.vue  ──────────► ├─ WorkloadDemandController
│   ├─ 状态统计卡片区域               │   ├─ /list      → queryPage
│   ├─ 筛选条件区域                   │   ├─ /statistics → getStatusStatistics
│   ├─ 需求列表表格                   │   └─ /remind/{id} → remind
│   ├─ 催办按钮（待填写状态显示）     │
│   ├─ 催办记录弹窗/展开              ├─ WorkloadDemandServiceImpl
│   └─ 分页组件                       │   ├─ queryPage (MyBatis-Plus 分页 + 动态条件)
│                                     │   ├─ getStatusStatistics (聚合查询)
│                                     │   └─ remind (写入 t_workload_reminder)
│                                     │
│                                     ├─ WorkloadReminderServiceImpl
│                                     │   └─ queryByDemandId (催办历史查询)
│                                     │
│                                     ├─ WorkloadDemandMapper (MyBatis-Plus)
│                                     └─ WorkloadReminderMapper (MyBatis-Plus)
│
└─ 前端路由: /workload/dashboard      └─ 数据库: t_workload_demand + t_workload_reminder
```

### 4.2 关键技术决策

| 决策 | 选型 | 理由 |
|------|------|------|
| 分页查询 | MyBatis-Plus `Page` + `QueryWrapper` | 与现有技术栈一致，动态条件构建简单 |
| 统计查询 | 独立聚合接口 `/statistics` | 避免列表查询时重复计算，前端进入页面先调统计再调列表 |
| 数据权限 | 服务端根据角色过滤 `product_manager` | 产品经理角色在 SQL 中追加 `WHERE product_manager = ?` 条件 |
| 状态枚举 | 字符串存储（待填写/已填写/已核定） | 直观可读，避免前端映射；注意：数据库用 VARCHAR(20) 存储 |
| 催办限制 | 仅"待填写"可催办（前端控制 + 后端校验） | 双重校验，防止绕过前端直接调用接口 |
| 催办历史 | 列表内弹窗展示，不走独立页面 | 减少页面跳转，提升操作效率 |
| 排序规则 | SQL `ORDER BY create_time DESC` | 最新创建的需求优先展示 |

---

## 5. 接口契约

### 5.1 接口清单

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/workload/list` | 分页查询需求列表 |
| GET | `/api/workload/statistics` | 获取状态统计数量 |
| POST | `/api/workload/remind/{id}` | 对指定需求发起催办 |
| GET | `/api/workload/reminders/{demandId}` | 查询某需求的催办记录 |

### 5.2 请求/响应示例

**分页查询需求列表：**
```http
GET /api/workload/list?status=待填写&productManager=张三&systemName=yxtyg&keyword=工单&current=1&size=10
X-User-Name: admin
X-User-Role: admin
```

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [
      {
        "id": 1,
        "demandName": "一线体验官工单流转优化",
        "demandDesc": "优化工单状态流转逻辑，支持批量审批",
        "productManager": "张三",
        "systemName": "yxtyg 体验官系统",
        "initialWorkload": 5.50,
        "initialAmount": 8250.00,
        "finalWorkload": null,
        "reducedWorkload": null,
        "status": "待填写",
        "createTime": "2026-05-20T10:00:00",
        "updateTime": "2026-05-20T10:00:00"
      }
    ],
    "total": 15,
    "current": 1,
    "size": 10
  }
}
```

**状态统计：**
```http
GET /api/workload/statistics
X-User-Name: admin
X-User-Role: admin
```

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "pending": 12,
    "filled": 5,
    "confirmed": 8,
    "total": 25
  }
}
```

> **注意：** 若当前用户为产品经理，则自动过滤仅返回其负责需求的统计。

**发起催办：**
```http
POST /api/workload/remind/1
X-User-Name: admin
```

```json
{
  "code": 200,
  "message": "催办成功",
  "data": {
    "reminderId": 3,
    "demandId": 1,
    "productManager": "张三",
    "operator": "admin",
    "reminderTime": "2026-05-22T14:30:00"
  }
}
```

**催办失败（状态不允许）：**
```json
{
  "code": 400,
  "message": "催办失败：仅待填写状态的需求可发起催办",
  "data": null
}
```

**查询催办记录：**
```http
GET /api/workload/reminders/1
```

```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 3,
      "demandId": 1,
      "productManager": "张三",
      "operator": "admin",
      "reminderTime": "2026-05-22T14:30:00"
    },
    {
      "id": 2,
      "demandId": 1,
      "productManager": "张三",
      "operator": "admin",
      "reminderTime": "2026-05-21T09:15:00"
    },
    {
      "id": 1,
      "demandId": 1,
      "productManager": "张三",
      "operator": "admin",
      "reminderTime": "2026-05-20T16:00:00"
    }
  ]
}
```

---

## 6. 数据模型

### 6.1 需求主表 `t_workload_demand`

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 主键 |
| demand_name | VARCHAR(200) | NOT NULL | 需求名称 |
| demand_desc | TEXT | NULL | 需求描述 |
| product_manager | VARCHAR(50) | NOT NULL | 产品经理 |
| system_name | VARCHAR(100) | NOT NULL | 归属系统 |
| initial_workload | DECIMAL(10,2) | NOT NULL | 初核工作量（人天） |
| initial_amount | DECIMAL(12,2) | NOT NULL | 初核金额（元） |
| final_workload | DECIMAL(10,2) | NULL | 最终核定工作量（人天） |
| reduced_workload | DECIMAL(10,2) | NULL | 核减工作量（人天） |
| status | VARCHAR(20) | DEFAULT '待填写' | 状态：待填写/已填写/已核定 |
| create_time | DATETIME | DEFAULT CURRENT_TIMESTAMP | 创建时间 |
| update_time | DATETIME | ON UPDATE CURRENT_TIMESTAMP | 更新时间 |

**索引：**
- `idx_status` — 状态筛选
- `idx_product_manager` — 产品经理筛选

### 6.2 催办记录表 `t_workload_reminder`

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 主键 |
| demand_id | BIGINT | NOT NULL | 需求 ID |
| product_manager | VARCHAR(50) | NOT NULL | 被催办的产品经理 |
| operator | VARCHAR(50) | NULL | 催办人 |
| reminder_time | DATETIME | DEFAULT CURRENT_TIMESTAMP | 催办时间 |

**索引：**
- `idx_demand_id` — 按需求查询催办记录

---

## 7. 测试策略

### 7.1 单元测试（后端 Service 层）

| 测试场景 | 输入 | 预期结果 |
|---------|------|---------|
| 分页查询-无条件 | current=1, size=10 | 返回全部数据，按 create_time DESC 排序 |
| 分页查询-按状态 | status="待填写" | 仅返回待填写状态数据 |
| 分页查询-按产品经理 | productManager="张三" | 仅返回张三负责的数据 |
| 分页查询-按关键词 | keyword="工单" | 返回需求名称含"工单"的记录 |
| 分页查询-组合条件 | status=待填写 + productManager=张三 | 仅返回张三负责的待填写需求 |
| 统计-管理员 | role=admin | 返回全部需求的各状态数量 |
| 统计-产品经理 | role=pm, userName=张三 | 仅返回张三负责需求的各状态数量 |
| 催办-待填写 | id=1, status=待填写 | 催办记录入库，返回成功 |
| 催办-已填写 | id=2, status=已填写 | 抛出 BusinessException，提示不可催办 |
| 催办-已核定 | id=3, status=已核定 | 抛出 BusinessException，提示不可催办 |
| 催办记录查询 | demandId=1 | 返回该需求的全部催办记录，按时间降序 |
| 权限过滤-产品经理 | userName=张三 | SQL 条件追加 product_manager = '张三' |

### 7.2 集成测试（Controller + Service + DB）

| 场景 | 验证点 |
|------|--------|
| 端到端列表查询 | 请求 → 动态 SQL → 分页 → 响应全链路 |
| 统计接口一致性 | 统计数量与列表查询总数一致 |
| 催办写入与查询 | 催办后记录可正确查询 |
| 大数据量分页 | 万级数据分页响应时间 < 500ms |
| 并发催办 | 同一需求并发催办，均成功入库 |

### 7.3 前端 E2E 测试（关键路径）

| 场景 | 操作步骤 |
|------|---------|
| 看板加载 | 进入页面 → 统计卡片显示正确 → 列表加载正确 |
| 筛选查询 | 选择状态=待填写 → 列表仅显示待填写 → 统计卡片高亮对应状态 |
| 快捷筛选 | 点击"待填写"统计卡片 → 列表自动筛选待填写 |
| 催办流程 | 找到待填写需求 → 点击催办 → 确认 → 提示成功 → 催办记录可查看 |
| 权限隔离 | 以产品经理身份登录 → 仅可见本人需求 → 筛选条件锁定 |
| 催办禁用 | 已填写需求行内催办按钮置灰/隐藏 |
| 催办记录查看 | 点击"查看催办记录" → 弹窗显示历史记录 → 时间降序 |

---

## 8. 已知限制与风险

| 限制/风险 | 影响 | 缓解措施 |
|----------|------|---------|
| 无真正消息推送 | 催办仅记录，产品经理无感知 | 后续迭代接入企业微信/站内信；当前在页面上提示"已记录催办" |
| 角色判断简单 | 仅依赖请求头标识，可被伪造 | 未来接入统一认证和 RBAC 权限系统 |
| 统计与列表可能不一致 | 极端并发下统计和列表总数偏差 | 统计接口和列表接口使用相同过滤条件；业务并发低，风险可控 |
| 无催办频率限制 | 可无限次催办同一需求 | 当前由管理员自律控制；未来可扩展每日催办次数限制 |
| 状态流转无审批 | 状态变更由其他接口直接修改 | 当前业务简单，直接修改；未来可扩展审批工作流 |

---

## 9. 依赖关系

### 上游依赖（本 Story 依赖的）
- 数据库 `t_workload_demand` 和 `t_workload_reminder` 表已初始化
- MyBatis-Plus 分页插件和动态条件查询已配置
- Story-07 已完成（提供导入的初始数据）
- 前端 Element UI 表格、分页、标签组件可用

### 下游依赖（依赖本 Story 的）
- 未来 Story：需求单条编辑/核定（依赖本 Story 的列表和详情展示）
- 未来 Story：自动催办定时任务（依赖本 Story 的催办记录表）
- 未来 Story：催办统计报表（依赖本 Story 的催办历史数据）

---

## 10. 完成定义（Definition of Done）

- [x] 所有 AC（AC-1 至 AC-6）通过手动验证
- [x] Service 层核心方法单元测试覆盖率 ≥ 80%（14 个集成测试全部通过）
- [x] 接口响应时间：分页查询 < 200ms（1000 条数据），统计接口 < 100ms
- [x] 状态看板和列表在 Chrome/Edge 浏览器验证通过
- [x] 数据权限隔离验证：产品经理仅可见本人需求
- [x] 催办操作验证：仅待填写状态可催办，催办记录正确入库
- [x] 代码符合 AGENTS.md 中的后端规范（分层、Result 包装、异常处理）
- [x] 前端布局符合 `docs/frontend-layout-guidelines.md`
- [x] 数据库变更已同步到 `yxtyg-admin/src/main/resources/db/init.sql`
