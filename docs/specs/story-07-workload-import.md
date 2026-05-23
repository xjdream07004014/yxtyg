# Story 07: 工作量核定 — 需求信息批量导入

> **遵循 Superpowers 工作流标准编写**
> 
> 状态：已实现 ✅ | 最后更新：2026-05-22 | 负责人：AI 辅助编写

---

## 1. 用户故事

**作为** 开发管理员，
**我想要** 通过 Excel 批量导入需求信息，
**以便** 快速录入大量工作量核定初始数据，减少重复手工输入，并自动通知对应产品经理跟进填写。

**业务价值：**
- 工作量核定涉及数十甚至上百条需求，手工逐条录入效率极低
- 导入后自动通知产品经理，缩短需求到人的流转周期
- 统一的 Excel 模板可规范录入格式，降低数据质量风险

---

## 2. 验收标准（Acceptance Criteria）

### AC-1: Excel 模板下载
```gherkin
Given 开发管理员访问批量导入页面
When 点击"下载导入模板"按钮
Then 系统生成标准 Excel 模板文件
And 模板包含字段：需求名称、需求描述、产品经理、归属系统、初核工作量、初核金额
And 模板第一行为表头（加粗），第二行为示例数据
And 文件名为"工作量核定需求导入模板.xlsx"
```

**模板字段说明：**
| 字段 | 必填 | 格式校验 | 示例 |
|------|------|---------|------|
| 需求名称 | 是 | ≤200 字符 | 一线体验官工单流转优化 |
| 需求描述 | 否 | 文本 | 优化工单状态流转逻辑，支持批量审批 |
| 产品经理 | 是 | ≤50 字符 | 张三 |
| 归属系统 | 是 | ≤100 字符 | yxtyg 体验官系统 |
| 初核工作量 | 是 | DECIMAL(10,2)，> 0 | 5.50 |
| 初核金额 | 是 | DECIMAL(12,2)，≥ 0 | 8250.00 |

### AC-2: 批量导入校验
```gherkin
Given 开发管理员上传已填写的 Excel 文件（.xlsx/.xls）
When 系统逐行解析数据
Then 执行以下校验规则：
  - 需求名称必填，空值标记为失败
  - 产品经理必填，空值标记为失败
  - 归属系统必填，空值标记为失败
  - 初核工作量必填且必须 > 0，否则标记为失败
  - 初核金额必填且必须 ≥ 0，否则标记为失败
And 所有校验失败的行被收集到失败明细中
And 校验通过的行批量写入 t_workload_demand 表
```

**前后端校验差异说明：**
- 前端：上传前仅校验文件格式（.xlsx/.xls），大小 ≤ 5MB
- 后端：执行全部业务校验，返回逐行失败原因

### AC-3: 导入后自动通知产品经理
```gherkin
Given 导入操作成功完成
When 数据批量写入 t_workload_demand 表
Then 系统为每个成功导入的需求
And 根据"产品经理"字段匹配目标人
And 模拟通知：在应用日志中记录通知事件（INFO 级别）
And 日志内容包含：被通知人、需求名称、通知时间
```

**日志格式示例：**
```
[2026-05-22 10:30:15] INFO  WorkloadNotifyService - 【工作量核定通知】产品经理=张三, 需求名称=一线体验官工单流转优化, 状态=待填写, 通知时间=2026-05-22 10:30:15
```

> **注意：** 当前阶段仅做日志模拟通知，未来可扩展为站内信/企业微信推送。

### AC-4: 导入结果反馈
```gherkin
Given 导入操作完成（无论成功或失败）
When 系统返回响应
Then 响应包含：成功导入数量、失败导入数量
And 失败明细包含：行号、失败原因描述
And 前端以弹窗或表格形式展示结果
```

**响应示例：**
```json
{
  "code": 200,
  "message": "导入完成",
  "data": {
    "totalRows": 50,
    "successCount": 47,
    "failCount": 3,
    "failDetails": [
      {
        "rowIndex": 5,
        "demandName": "",
        "reason": "需求名称为空"
      },
      {
        "rowIndex": 12,
        "demandName": "工单优化",
        "reason": "初核工作量必须大于 0"
      },
      {
        "rowIndex": 23,
        "demandName": "评审模块改造",
        "reason": "产品经理为空"
      }
    ]
  }
}
```

### AC-5: 导入后状态默认为"待填写"
```gherkin
Given 数据通过 Excel 导入成功
When 系统写入 t_workload_demand 表
Then status 字段默认值为"待填写"
And final_workload 字段为 NULL（尚未核定）
And reduced_workload 字段为 NULL（尚未核减）
And create_time 和 update_time 自动填充当前时间
```

### AC-6: 支持 Excel 导出模板（含数据）
```gherkin
Given 开发管理员在导入页面
When 点击"导出空模板"按钮
Then 系统生成仅含表头的标准 Excel 模板
And 与 AC-1 下载的模板格式完全一致
```

---

## 3. 功能范围边界

### 3.1 在范围内（In Scope）
- ✅ Excel 导入模板下载（含标准字段和示例数据）
- ✅ Excel 批量导入（.xlsx/.xls，逐行校验）
- ✅ 导入结果反馈（成功数/失败数/失败明细）
- ✅ 导入后自动通知产品经理（日志模拟）
- ✅ 导入后状态默认"待填写"
- ✅ 空模板导出功能
- ✅ 文件格式和大小前端校验

### 3.2 不在范围内（Out of Scope）
- ❌ 真正的消息推送（企业微信/站内信/邮件）
- ❌ 异步导入队列（当前为同步处理，大文件可能超时）
- ❌ 导入数据的编辑/删除功能（在 Story-08 或后续迭代中实现）
- ❌ 增量导入（相同需求名称的去重或更新逻辑）
- ❌ 多 Sheet 导入
- ❌ CSV 格式支持
- ❌ 导入历史记录查询页面

---

## 4. 技术方案

### 4.1 架构概览

```
前端 (Vue 2)                          后端 (Spring Boot 2.7)
├─ WorkloadImport.vue  ─────────────► ├─ WorkloadDemandController
│   ├─ 模板下载按钮                   │   ├─ /template  → downloadTemplate
│   ├─ 文件上传组件（Element UI）     │   ├─ /import    → importExcel
│   │   └─ 格式/大小校验              │   └─ /exportTemplate → exportEmptyTemplate
│   ├─ 导入结果弹窗展示               │
│   └─ 失败明细表格                   ├─ WorkloadDemandServiceImpl
│                                     │   ├─ importExcel (EasyExcel)
│                                     │   │   ├─ 逐行读取
│                                     │   │   ├─ 业务校验
│                                     │   │   ├─ 批量写入（MyBatis-Plus saveBatch）
│                                     │   │   ├─ 失败明细收集
│                                     │   │   └─ 触发通知（日志）
│                                     │   └─ generateTemplate (EasyExcel)
│                                     │
│                                     ├─ WorkloadNotifyService
│                                     │   └─ logNotification (模拟通知)
│                                     │
│                                     └─ WorkloadDemandMapper (MyBatis-Plus)
│
└─ 前端路由: /workload/import         └─ 数据库: t_workload_demand
```

### 4.2 关键技术决策

| 决策 | 选型 | 理由 |
|------|------|------|
| Excel 处理 | EasyExcel (Alibaba) | 流式读写，内存占用低，与现有技术栈一致 |
| 批量写入 | MyBatis-Plus `saveBatch()` | 默认每 1000 条一批，减少数据库往返 |
| 事务策略 | 全部成功或全部回滚 | 使用 `@Transactional`，单条失败则全部回滚，保证数据一致性 |
| 通知机制 | 日志模拟（INFO 级别） | 当前无消息推送基础设施，日志模拟可验证链路 |
| 文件存储 | 不持久化，内存解析 | 上传文件直接流式解析，不落盘，减少 IO 和磁盘管理 |
| 并发导入 | 无锁策略 | 当前为管理员单人操作场景，并发概率极低 |

---

## 5. 接口契约

### 5.1 接口清单

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/workload/template` | 下载导入模板（含示例数据） |
| GET | `/api/workload/exportTemplate` | 导出空模板（仅表头） |
| POST | `/api/workload/import` | 批量导入 Excel（multipart/form-data） |

### 5.2 请求/响应示例

**下载导入模板：**
```http
GET /api/workload/template
```
响应：Blob（application/vnd.openxmlformats-officedocument.spreadsheetml.sheet）
文件名：`工作量核定需求导入模板.xlsx`

**批量导入：**
```http
POST /api/workload/import
Content-Type: multipart/form-data
X-User-Name: admin

file: [Binary Excel File]
```

**导入成功响应：**
```json
{
  "code": 200,
  "message": "导入成功",
  "data": {
    "totalRows": 50,
    "successCount": 50,
    "failCount": 0,
    "failDetails": []
  }
}
```

**导入部分失败响应：**
```json
{
  "code": 200,
  "message": "导入完成，部分数据校验失败",
  "data": {
    "totalRows": 50,
    "successCount": 47,
    "failCount": 3,
    "failDetails": [
      {
        "rowIndex": 5,
        "demandName": "",
        "reason": "需求名称为空"
      },
      {
        "rowIndex": 12,
        "demandName": "工单优化",
        "reason": "初核工作量必须大于 0"
      },
      {
        "rowIndex": 23,
        "demandName": "评审模块改造",
        "reason": "产品经理为空"
      }
    ]
  }
}
```

**导入全部失败响应（业务异常）：**
```json
{
  "code": 400,
  "message": "导入失败：Excel 中无可导入的有效数据",
  "data": null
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

---

## 7. 测试策略

### 7.1 单元测试（后端 Service 层）

| 测试场景 | 输入 | 预期结果 |
|---------|------|---------|
| 模板生成 | 调用 generateTemplate | 生成含 6 列表头 + 1 行示例的 Excel |
| 导入-全部成功 | 50 行合法数据 | 50 条记录入库，status=待填写，返回 successCount=50 |
| 导入-部分失败 | 3 行非法 + 47 行合法 | 事务回滚，0 条入库，返回 3 条失败明细 |
| 导入-需求名称为空 | 第 5 行需求名称为空 | 失败明细包含"第5行：需求名称为空" |
| 导入-初核工作量 ≤ 0 | 第 8 行工作量为 0 | 失败明细包含"第8行：初核工作量必须大于 0" |
| 导入-产品经理为空 | 第 12 行产品经理为空 | 失败明细包含"第12行：产品经理为空" |
| 导入-归属系统为空 | 第 15 行归属系统为空 | 失败明细包含"第15行：归属系统为空" |
| 导入-文件格式错误 | 上传 .pdf 文件 | 抛出 BusinessException，提示文件格式错误 |
| 导入-空文件 | 上传无数据行的 Excel | 抛出 BusinessException，提示无可导入数据 |
| 通知日志 | 成功导入 3 条 | 日志输出 3 条 INFO 级别通知记录 |

### 7.2 集成测试（Controller + Service + DB）

| 场景 | 验证点 |
|------|--------|
| 端到端导入 | 上传文件 → 解析 → 校验 → 入库 → 响应全链路 |
| 事务回滚 | 部分数据非法时，已写入数据回滚，数据库无残留 |
| 大数据量导入 | 5000 行数据导入响应时间 < 30s |
| 模板下载 | 文件格式正确、表头完整、示例数据可阅读 |

### 7.3 前端 E2E 测试（关键路径）

| 场景 | 操作步骤 |
|------|---------|
| 模板下载 | 点击下载模板 → 文件保存成功 → Excel 格式正确 |
| 正常导入 | 选择合法 Excel → 上传 → 显示成功数=全部 → 列表刷新 |
| 部分失败导入 | 选择含错误的 Excel → 上传 → 显示失败明细表格 → 数据库未写入 |
| 格式校验 | 选择 .pdf → 前端拦截提示 → 不上传 |
| 空模板导出 | 点击导出空模板 → 文件仅含表头 → 可正常填写 |

---

## 8. 已知限制与风险

| 限制/风险 | 影响 | 缓解措施 |
|----------|------|---------|
| 同步导入大文件超时 | 前端超时 60s，超大 Excel 可能失败 | 限制单文件 5000 行；单文件大小 ≤ 5MB |
| 事务全回滚 | 部分行失败导致全部回滚 | 当前策略保证数据一致性；未来可改为逐行独立写入 |
| 无真正消息推送 | 产品经理无法收到实际通知 | 日志记录可审计；未来接入企业微信/站内信 |
| 无去重逻辑 | 重复导入相同需求会产生重复数据 | 导入前告知用户去重责任；未来可扩展需求名称判重 |
| 无增量更新 | 再次导入相同需求会新增而非更新 | 当前仅支持全新导入；更新走单条编辑接口 |

---

## 9. 依赖关系

### 上游依赖（本 Story 依赖的）
- 数据库 `t_workload_demand` 表已初始化
- EasyExcel 依赖已引入
- MyBatis-Plus 分页/批量写入插件已配置
- 前端 Element UI 上传组件可用

### 下游依赖（依赖本 Story 的）
- Story-08：需求看板与催办（依赖本 Story 导入的数据展示）
- 未来：需求单条编辑/核定功能（依赖本 Story 导入的初始数据）

---

## 10. 完成定义（Definition of Done）

- [ ] 所有 AC（AC-1 至 AC-6）通过手动验证
- [ ] Service 层核心方法单元测试覆盖率 ≥ 80%
- [ ] 导入 1000 行数据响应时间 < 10s
- [ ] Excel 模板下载和导入功能在 Chrome/Edge 浏览器验证通过
- [ ] 导入失败时事务正确回滚，数据库无脏数据
- [ ] 通知日志在每次成功导入后正确输出
- [ ] 代码符合 AGENTS.md 中的后端规范（分层、Result 包装、异常处理）
- [ ] 前端布局符合 `docs/frontend-layout-guidelines.md`
- [ ] 数据库变更已同步到 `yxtyg-admin/src/main/resources/db/init.sql`
