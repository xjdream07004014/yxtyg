# Story 02: 需求提单 — 功能规格说明书（Spec）

> **遵循 Superpowers 工作流标准编写**
> 
> 状态：已实现 ✅ | 最后更新：2026-05-22 | 负责人：AI 辅助编写

---

## 1. 用户故事

**作为** 系统管理员，
**我想要** 导入和管理一线体验官提交的需求工单（BOMC 流水号），查看工单详情及解决方案历史，
**以便** 追踪问题处理进度、统计各地市工单量，并为 AI 智能分析提供数据基础。

**业务价值：**
- 需求工单是"一线体验官专项数据分析系统"的核心业务数据之一
- 工单数据直接驱动月度看板的"需求提单统计"（达标标准：≥6 次/月）
- 工单内容导入向量库后，支持智能推荐和语义搜索

---

## 2. 验收标准（Acceptance Criteria）

### AC-1: 分页查询工单列表
```gherkin
Given 系统中已存在工单数据
When 管理员访问需求提单页面
Then 页面默认展示第 1 页，每页 10 条记录
And 列表按"状态优先级（非关闭 > 已回复 > 关闭）> 问题编号降序 > 地市升序"排序
```

**筛选条件：**
| 条件字段 | 匹配方式 | 说明 |
|---------|---------|------|
| 编号 | 模糊匹配（LIKE） | BOMC 流水号部分匹配 |
| 发起人 | 模糊匹配（LIKE） | 发起人姓名部分匹配 |
| 地市 | 精确匹配 | 江苏省 13 个地市之一 |
| 月份 | 前缀匹配（LIKE 'yyyyMM%'） | 问题编号前 6 位匹配 |
| 状态 | 精确匹配 | 工单状态 |
| 关键词 | 多字段 OR 模糊匹配 | 工单内容、编号、发起人 |

### AC-2: 查看工单详情
```gherkin
Given 管理员点击工单列表中的编号链接
When 弹窗展示详情
Then 显示：基本信息（BOMC 流水号、申告电话、处理单位、处理人、地市、创建时间、发起人、状态、满意度评分、不满意原因、工单内容）
And 显示：解决方案历史（时间轴形式，按 sort_order 排序）
And 无解决方案历史时显示空状态提示
```

### AC-3: Excel 批量导入工单（新增场景）
```gherkin
Given 管理员上传包含新工单的 Excel 文件
When 系统解析并处理每一行
Then 以 BOMC 流水号（order_no）为唯一标识
And 流水号不存在时：新增工单记录 + 解析解决方案历史 + 同步向量库
And 返回导入结果：新增条数、更新条数、跳过条数、失败条数
```

### AC-4: Excel 批量导入工单（更新场景）
```gherkin
Given 管理员上传包含已存在工单的 Excel 文件
When 系统检测到相同流水号的工单已存在
Then 逐字段对比：申告电话、处理单位、处理人、地市、创建时间、发起人、满意度评分、不满意原因、状态、解决方案历史、工单内容
And 所有字段均无变化时：跳过该记录
And 任一字段有变化时：更新工单记录 + 刷新解决方案历史 + 同步向量库
```

### AC-5: 解决方案历史解析
```gherkin
Given 工单包含解决方案历史原始字符串
When 导入或更新工单时
Then 系统按"|"分隔符拆分多条记录
And 每条记录按"处理人处理意见: 意见内容"格式解析
And 将解析结果存入 t_solution_history 表（关联 work_order_id）
```

### AC-6: 删除工单
```gherkin
Given 管理员点击单条记录的删除按钮
When 确认删除后
Then 系统先删除关联的解决方案历史记录
And 再删除工单主记录
And 异步从向量库中移除该工单的向量数据
```

### AC-7: 批量删除工单
```gherkin
Given 管理员勾选多条记录
When 点击批量删除并确认
Then 系统逐条删除各工单的解决方案历史
And 批量删除工单主记录
And 异步从向量库中批量移除对应向量数据
```

### AC-8: 向量库同步
```gherkin
Given 工单发生新增、更新或删除
When 当前数据库事务提交成功后
Then 系统异步触发向量库同步
And 新增/更新：将工单内容向量化后写入本地向量库（data/vectors/vector-store.json）
And 删除：从向量库中移除对应向量
```

### AC-9: 状态标签展示
```gherkin
Given 工单列表展示状态字段
When 渲染时
Then 不同状态显示不同颜色的 Element UI Tag
And "关闭"状态显示为 info（灰色）样式
And "已回复"状态显示为 success（绿色）样式
And 其他状态显示为默认（蓝色）样式
And 空状态显示为 info（灰色）样式
```

### AC-10: 工单内容截断展示
```gherkin
Given 工单内容较长
When 在列表中展示时
Then 单行截断显示，超出部分显示省略号
And 鼠标悬停时通过 Tooltip 展示完整内容（延迟 500ms 触发）
```

---

## 3. 功能范围边界

### 3.1 在范围内（In Scope）
- ✅ 工单分页列表查询（多条件筛选、复合排序）
- ✅ 工单详情查看（含解决方案历史时间轴）
- ✅ Excel 批量导入（增量更新：新增/更新/跳过）
- ✅ 解决方案历史自动解析与存储
- ✅ 工单删除（单条/批量）
- ✅ 向量库异步同步（事务提交后触发）
- ✅ 状态标签颜色区分
- ✅ 工单内容 Tooltip 展示

### 3.2 不在范围内（Out of Scope）
- ❌ 工单手动新增/编辑页面（当前仅支持 Excel 导入）
- ❌ 工单导出功能（当前未实现）
- ❌ 工单流转/审批流程
- ❌ 满意度评分的数值校验（当前为字符串存储）
- ❌ 解决方案历史的独立编辑
- ❌ 向量库的实时一致性保证（异步同步，极端情况下可能短暂不一致）

---

## 4. 技术方案

### 4.1 架构概览

```
前端 (Vue 2)                          后端 (Spring Boot 2.7)
├─ WorkOrder.vue  ─────────────────► ├─ WorkOrderController
├─ api/workorder.js                   │   ├─ /list       → queryPage
│   └─ request.js (Axios)             │   ├─ /detail/{id} → getDetail
│       └─ baseURL: /api              │   ├─ /import     → importExcel
│                                     │   ├─ /{id}       → delete (DELETE)
│                                     │   └─ /batchDelete → batchDelete (POST)
│                                     │
│                                     ├─ WorkOrderServiceImpl
│                                     │   ├─ queryPage (MyBatis-Plus 分页)
│                                     │   ├─ getDetail (含 SolutionHistory)
│                                     │   ├─ importExcel (增量更新核心逻辑)
│                                     │   ├─ deleteWorkOrder (含向量清理)
│                                     │   ├─ batchDeleteWorkOrder
│                                     │   ├─ hasWorkOrderChanged (字段对比)
│                                     │   ├─ refreshSolutionHistory (解析存储)
│                                     │   └─ runAfterCommit (事务后异步)
│                                     │
│                                     ├─ WorkOrderExcelParser
│                                     │   ├─ parse (EasyExcel 流式解析)
│                                     │   └─ parseSolutionHistory (文本拆分)
│                                     │
│                                     ├─ SolutionHistoryServiceImpl
│                                     │   └─ 解决方案历史 CRUD
│                                     │
│                                     ├─ VectorStoreServiceImpl
│                                     │   └─ 向量库同步/移除
│                                     │
│                                     └─ WorkOrderMapper (MyBatis-Plus)
│
└─ 前端路由: /workorder             └─ 数据库: t_work_order + t_solution_history
```

### 4.2 关键技术决策

| 决策 | 选型 | 理由 |
|------|------|------|
| 唯一标识 | BOMC 流水号（order_no） | 业务主键，Excel 中天然存在 |
| 增量更新策略 | 全字段对比 + 覆盖更新 | 简单可靠，适合全量 Excel 反复导入的场景 |
| 解决方案历史存储 | 原始字符串 + 结构化拆分 | `solution_history_str` 保留原始文本，`t_solution_history` 提供结构化查询 |
| 向量同步时机 | 事务提交后（afterCommit） | 保证数据先落库，再同步向量；失败不影响主业务 |
| 排序规则 | SQL CASE WHEN | 状态优先级：非关闭(0) > 已回复(1) > 关闭(2) |
| 空行处理 | 跳过 order_no 为空的行 | Excel 中常见末尾空行，避免误导入 |

---

## 5. 接口契约

### 5.1 接口清单

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/workorder/list` | 分页查询 |
| GET | `/api/workorder/detail/{id}` | 工单详情 |
| POST | `/api/workorder/import` | Excel 批量导入 |
| DELETE | `/api/workorder/{id}` | 删除工单 |
| POST | `/api/workorder/batchDelete` | 批量删除 |

### 5.2 请求/响应示例

**分页查询：**
```http
GET /api/workorder/list?city=苏州&month=202605&status=已回复&current=1&size=10
```
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [
      {
        "id": 1,
        "orderNo": "202605123456",
        "initiatorName": "张三",
        "city": "苏州",
        "content": "系统登录缓慢...",
        "status": "已回复"
      }
    ],
    "total": 1,
    "current": 1,
    "size": 10
  }
}
```

**导入响应：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "success": true,
    "insertCount": 15,
    "updateCount": 3,
    "skipCount": 2,
    "failCount": 0,
    "failMessages": [],
    "message": "导入完成！新增15条，更新3条，跳过2条，失败0条"
  }
}
```

**详情响应：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "orderNo": "202605123456",
    "declarePhone": "13800138000",
    "handleUnit": "运维部",
    "handlerName": "李四",
    "city": "苏州",
    "createTimeStr": "2026-05-20 10:00:00",
    "initiatorName": "张三",
    "handleSatisfactionScore": "5",
    "dispatchSatisfactionScore": "4",
    "unsatisfiedReason": "",
    "status": "已回复",
    "content": "系统登录缓慢，影响使用体验",
    "solutionHistoryList": [
      {
        "id": 1,
        "handlerName": "李四",
        "opinionContent": "已优化登录接口响应时间，请验证",
        "sortOrder": 0
      }
    ]
  }
}
```

---

## 6. 数据模型

### 6.1 工单主表 `t_work_order`

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 主键 |
| order_no | VARCHAR(50) | NOT NULL | BOMC 流水号（业务唯一标识） |
| declare_phone | VARCHAR(20) | NULL | 申告电话 |
| handle_unit | VARCHAR(100) | NULL | 处理单位 |
| handler_name | VARCHAR(50) | NULL | 处理人 |
| city | VARCHAR(50) | NULL | 申告地市 |
| create_time_str | VARCHAR(50) | NULL | 创建时间（原始字符串） |
| initiator_name | VARCHAR(50) | NULL | 发起人姓名 |
| handle_satisfaction_score | VARCHAR(20) | NULL | 处理满意度评分 |
| dispatch_satisfaction_score | VARCHAR(20) | NULL | 派单满意度评分 |
| unsatisfied_reason | VARCHAR(500) | NULL | 不满意原因 |
| status | VARCHAR(50) | NULL | 状态 |
| solution_history_str | TEXT | NULL | 解决方案历史原始字符串 |
| content | TEXT | NULL | 工单内容 |
| created_at | DATETIME | DEFAULT CURRENT_TIMESTAMP | 记录创建时间 |
| updated_at | DATETIME | ON UPDATE CURRENT_TIMESTAMP | 记录更新时间 |

**索引：**
- `uk_order_status` — 唯一索引（order_no + status），**注意：同一流水号不同状态可共存**
- `idx_order_no` — 流水号查询
- `idx_city` — 地市筛选
- `idx_status` — 状态筛选
- `idx_create_time` — 时间范围查询

**⚠️ 重要设计决策：**
- 数据库唯一索引是 `(order_no, status)` 而非仅 `order_no`，这意味着**同一 BOMC 流水号在不同状态下可以存在多条记录**
- 但导入逻辑中 `getOne(wrapper.eq(WorkOrder::getOrderNo, orderNo).last("LIMIT 1"))` 只取最新一条，实际业务上应以流水号唯一
- 建议：评估是否应将唯一索引改为仅 `order_no`，避免同一流水号多状态重复

### 6.2 解决方案历史表 `t_solution_history`

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 主键 |
| work_order_id | BIGINT | NOT NULL, FK | 关联工单 ID |
| order_no | VARCHAR(50) | NOT NULL | BOMC 流水号（冗余） |
| handler_name | VARCHAR(50) | NULL | 处理人 |
| opinion_content | TEXT | NULL | 意见内容 |
| sort_order | INT | DEFAULT 0 | 排序序号 |
| created_at | DATETIME | DEFAULT CURRENT_TIMESTAMP | 创建时间 |

**索引：**
- `idx_work_order_id` — 关联查询
- `idx_order_no` — 流水号查询

---

## 7. 测试策略

### 7.1 单元测试（后端 Service 层）

| 测试场景 | 输入 | 预期结果 |
|---------|------|---------|
| 分页查询-无条件 | current=1, size=10 | 按状态优先级 + 编号降序返回 |
| 分页查询-按地市 | city="苏州" | 仅返回苏州数据 |
| 分页查询-按月份 | month="202605" | order_no LIKE '202605%' |
| 分页查询-关键词搜索 | keyword="登录" | content 或 order_no 或 initiator_name 匹配 |
| 导入-新增 | 新流水号 5 条 | insertCount=5, updateCount=0, skipCount=0 |
| 导入-更新 | 已有流水号，字段变化 | insertCount=0, updateCount=1, skipCount=0 |
| 导入-跳过 | 已有流水号，字段无变化 | insertCount=0, updateCount=0, skipCount=1 |
| 导入-混合 | 2 新 + 1 更新 + 1 跳过 | insertCount=2, updateCount=1, skipCount=1 |
| 导入-空行 | Excel 含 order_no 为空行 | 自动跳过，不影响其他数据 |
| 删除-正常 | id=1 | 工单删除，solution_history 删除，向量移除 |
| 详情-正常 | id=1 | 返回工单 + 解决方案历史列表 |
| 详情-不存在 | id=999999 | 返回 null，Controller 返回错误提示 |

### 7.2 集成测试（导入全流程）

| 场景 | 验证点 |
|------|--------|
| 端到端导入 | 上传 Excel → 解析 → 入库 → 向量同步全链路 |
| 重复导入 | 同一文件导入两次，第二次全部 skip |
| 增量导入 | 先导入 v1，再导入 v2（部分修改），验证更新行为 |
| 大数据量 | 1000 条工单的导入性能和内存占用 |

### 7.3 前端 E2E 测试（关键路径）

| 场景 | 操作步骤 |
|------|---------|
| 查询流程 | 设置筛选条件 → 点击搜索 → 列表刷新 → 数据正确 |
| 详情查看 | 点击编号链接 → 弹窗展示 → 信息完整 → 关闭弹窗 |
| 导入流程 | 选择 Excel → 上传 → 查看结果提示 → 列表刷新 |
| 删除流程 | 点击删除 → 确认 → 列表更新 → 数据移除 |

---

## 8. 已知限制与风险

| 限制/风险 | 影响 | 缓解措施 |
|----------|------|---------|
| 无手动编辑 | 只能通过 Excel 修改工单，灵活性低 | 当前业务以批量导入为主，需求可控 |
| 唯一索引为 (order_no, status) | 同一流水号不同状态可重复，可能导致数据冗余 | 导入逻辑取最新一条，但建议评估改为仅 order_no 唯一 |
| 向量同步异步 | 删除后向量库可能短暂存在已删数据 | 业务可接受，极端情况可手动清理向量文件 |
| 满意度评分为字符串 | 无法进行数值统计（如平均分） | 当前看板仅做计数统计，如需数值分析需改类型 |
| 无导出功能 | 无法将系统数据导出为 Excel | 当前需求未要求，如需可复用 EasyExcel 实现 |
| 解决方案历史文本解析脆弱 | 依赖固定格式"处理人处理意见: 内容\|..." | 导入模板需严格规范格式，异常格式可能导致解析失败 |

---

## 9. 依赖关系

### 上游依赖（本 Story 依赖的）
- 数据库 `t_work_order` 和 `t_solution_history` 表已初始化
- MyBatis-Plus 分页插件已配置
- EasyExcel 依赖已引入
- VectorStoreService 已实现（向量文件读写）

### 下游依赖（依赖本 Story 的）
- 月度看板：`DashboardServiceImpl.buildDemandStatistics()` 统计各地市工单量
- 智能推荐：VectorStoreService 依赖工单向量数据进行语义检索
- 向量搜索：基于工单内容的向量匹配

---

## 10. 完成定义（Definition of Done）

- [ ] 所有 AC（AC-1 至 AC-10）通过手动验证
- [ ] 导入功能验证：新增/更新/跳过/失败场景全覆盖
- [ ] Service 层核心方法单元测试覆盖率 ≥ 80%
- [ ] 接口响应时间：分页查询 < 200ms（1000 条数据），导入 < 30s（1000 条）
- [ ] 向量同步在导入/删除后正确执行
- [ ] 代码符合 AGENTS.md 中的后端规范
- [ ] 前端布局符合 `docs/frontend-layout-guidelines.md`
- [ ] 数据库变更已同步到 `yxtyg-admin/src/main/resources/db/init.sql`
