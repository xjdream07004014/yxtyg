# Story 10: 核减工作量自动核算与报表导出 — 功能规格说明书（Spec）

> **遵循 Superpowers 工作流标准编写**
> 
> 状态：已实现 ✅ | 最后更新：2026-05-22 | 负责人：AI 辅助编写

---

## 1. 用户故事

**作为** 系统管理员，
**我想要** 系统自动计算核减工作量并支持核算结果报表导出，
**以便** 掌握各需求的资源偏差情况，为项目成本控制和绩效考核提供数据支撑。

**业务价值：**
- 核减工作量是衡量需求估算准确性的核心指标，直接反映项目资源管理效能
- 报表导出功能满足定期汇报、审计归档及线下分析的业务场景
- 自动核算避免人工计算错误，提升数据准确性和处理效率

---

## 2. 验收标准（Acceptance Criteria）

### AC-1: 核减工作量自动计算
```gherkin
Given 某条需求的初核工作量为 initial_workload，最终核定工作量为 final_workload
When 最终核定工作量被填写或更新
Then 系统自动计算 reduced_workload = initial_workload - final_workload
And 计算结果精确到小数点后两位
```

### AC-2: 列表/详情页展示核减工作量
```gherkin
Given 用户进入工作量核定管理列表页或详情页
When 页面加载完成
Then 列表中展示每条需求的核减工作量字段
And 详情弹窗/页面同步展示核减工作量
And 核减工作量为正数时显示红色（预警），为负数或零时显示正常颜色
```

### AC-3: 核算结果报表导出（Excel）
```gherkin
Given 管理员设置筛选条件或全量导出
When 点击导出按钮
Then 系统生成 Excel 报表，包含以下字段：
  - 需求名称
  - 产品经理
  - 归属系统
  - 初核工作量（人天）
  - 最终核定工作量（人天）
  - 核减工作量（人天）
  - 状态
And 文件名为"工作量核算报表_YYYYMMDD_HHMMSS.xlsx"
And 导出数据与当前筛选结果一致
```

### AC-4: 导出支持筛选
```gherkin
Given 管理员在报表导出前设置筛选条件
When 按状态筛选（待填写/已填写/已核定）或按产品经理筛选
Then 导出的 Excel 仅包含符合条件的数据
And 支持状态与产品经理组合筛选
And 无筛选条件时默认导出全部数据
```

### AC-5: 导出数量限制
```gherkin
Given 系统中存在超过 50000 条工作量需求数据
When 管理员发起全量导出
Then 系统仅导出前 50000 条记录
And 在导出文件中第一行或响应提示中注明："数据量超过 50000 条，仅导出前 50000 条"
```

### AC-6: 核减工作量数据库持久化
```gherkin
Given 产品经理更新某条需求的最终核定工作量
When 数据更新事务提交
Then reduced_workload 字段同步写入数据库
And 若后续 final_workload 被修改，reduced_workload 重新计算并更新
And 数据库中的 reduced_workload 始终与 initial_workload 和 final_workload 保持一致
```

---

## 3. 功能范围边界

### 3.1 在范围内（In Scope）
- ✅ 核减工作量自动计算公式实现（reduced_workload = initial_workload - final_workload）
- ✅ 列表页/详情页核减工作量字段展示（含正数红色预警样式）
- ✅ 核算结果 Excel 报表导出（含固定字段和自动命名）
- ✅ 导出支持按状态、产品经理筛选（组合筛选）
- ✅ 导出最大条数限制（50000 条）及超限提示
- ✅ 核减工作量数据库持久化及同步更新
- ✅ 导出 Excel 基础样式（表头加粗、列宽自适应、数值格式保留两位小数）

### 3.2 不在范围内（Out of Scope）
- ❌ 最终核定工作量的填写入口（见 Story 09）
- ❌ 初核工作量/初核金额的录入与修改
- ❌ 状态的"已核定"流转操作（由管理员复核模块负责）
- ❌ 报表的定时自动发送/邮件推送
- ❌ 报表的多 Sheet 汇总统计（如按系统汇总、按产品经理汇总）
- ❌ PDF 或其他格式导出
- ❌ 图表可视化展示（如核减工作量趋势图）
- ❌ 异步导出/下载中心（大文件等待场景）

---

## 4. 技术方案

### 4.1 架构概览

```
前端 (Vue 2)                          后端 (Spring Boot 2.7)
├─ WorkloadCalculation.vue  ────────► ├─ WorkloadDemandController
├─ api/workloadDemand.js              │   ├─ /list      → queryPage (含 reduced_workload)
│   ├─ request.js (Axios)             │   ├─ /{id}      → getById (含 reduced_workload)
│   │   └─ baseURL: /api              │   └─ /export    → exportCalculationReport
│   │                                 │
│   │                                 ├─ WorkloadDemandServiceImpl
│   │                                 │   ├─ queryPage (MyBatis-Plus 分页，含 reduced_workload)
│   │                                 │   ├─ getById
│   │                                 │   └─ exportCalculationReport (EasyExcel)
│   │                                 │
│   │                                 ├─ WorkloadDemandFillServiceImpl
│   │                                 │   └─ fillFinalWorkload (更新 final 时触发 reduced 计算)
│   │                                 │
│   │                                 └─ WorkloadDemandMapper (MyBatis-Plus)
│   │
└─ 前端路由: /workload/calculation    └─ 数据库: t_workload_demand
```

### 4.2 关键技术决策

| 决策 | 选型 | 理由 |
|------|------|------|
| 核减计算时机 | 在 final_workload 更新时同步计算 | 与 Story 09 保持一致，保证数据实时一致性 |
| Excel 处理 | EasyExcel (Alibaba) | 流式读写，大文件不 OOM，自动样式，与现有技术栈一致 |
| 导出限制 | 服务端 LIMIT 50000 | 防止内存溢出，兼顾大多数业务场景 |
| 数值精度 | `BigDecimal` | 避免浮点数精度问题，与数据库 DECIMAL(10,2) 对应 |
| 预警样式 | 前端根据 reduced_workload > 0 渲染红色 | 减轻服务端负担，样式职责归前端 |
| 持久化策略 | 物理字段存储，非虚拟计算 | 避免每次查询重复计算，提升列表页性能；支持直接 SQL 筛选/排序 |

---

## 5. 接口契约

### 5.1 接口清单

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/workloadDemand/list` | 分页查询工作量需求列表（含核减工作量） |
| GET | `/api/workloadDemand/{id}` | 根据 ID 获取详情（含核减工作量） |
| GET | `/api/workloadDemand/export` | 导出核算结果报表（Excel） |

### 5.2 请求/响应示例

**分页查询（含筛选）：**
```http
GET /api/workloadDemand/list?status=已填写&productManager=张三&current=1&size=10
```
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [
      {
        "id": 1,
        "demandName": "一线体验官工单系统优化",
        "demandDesc": "优化工单流转与派单逻辑",
        "productManager": "张三",
        "systemName": "体验官管理系统",
        "initialWorkload": 15.50,
        "initialAmount": 15500.00,
        "finalWorkload": 12.00,
        "reducedWorkload": 3.50,
        "status": "已填写",
        "createTime": "2026-05-20T10:00:00",
        "updateTime": "2026-05-20T14:30:00"
      }
    ],
    "total": 1,
    "current": 1,
    "size": 10
  }
}
```

**导出报表：**
```http
GET /api/workloadDemand/export?status=已填写&productManager=张三
```

**响应：**
- Content-Type: `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`
- Content-Disposition: `attachment; filename="工作量核算报表_20260522_143000.xlsx"`

**导出 Excel 字段：**
| 列名 | 对应字段 | 格式 |
|------|---------|------|
| 需求名称 | demand_name | 文本 |
| 产品经理 | product_manager | 文本 |
| 归属系统 | system_name | 文本 |
| 初核工作量（人天） | initial_workload | 数值，保留两位小数 |
| 最终核定工作量（人天） | final_workload | 数值，保留两位小数 |
| 核减工作量（人天） | reduced_workload | 数值，保留两位小数 |
| 状态 | status | 文本 |

---

## 6. 数据模型

### 6.1 工作量需求表 `t_workload_demand`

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
| reduced_workload | DECIMAL(10,2) | NULL | 核减工作量（人天），自动计算持久化 |
| status | VARCHAR(20) | DEFAULT '待填写' | 状态：待填写/已填写/已核定 |
| create_time | DATETIME | DEFAULT CURRENT_TIMESTAMP | 创建时间 |
| update_time | DATETIME | ON UPDATE CURRENT_TIMESTAMP | 更新时间 |

**索引：**
- `idx_status` — 状态筛选
- `idx_product_manager` — 产品经理筛选

**数据一致性约束：**
- 当 `final_workload` 非 NULL 时，`reduced_workload` 必须等于 `initial_workload - final_workload`
- 数据库层面不强制约束（避免复杂触发器），由应用层保证一致性

---

## 7. 测试策略

### 7.1 单元测试（后端 Service 层）

| 测试场景 | 输入 | 预期结果 |
|---------|------|---------|
| 核减计算-正常 | initial=15.50, final=12.00 | reduced=3.50 |
| 核减计算-等于初核 | initial=15.50, final=15.50 | reduced=0.00 |
| 核减计算-大于初核 | initial=15.50, final=20.00 | reduced=-4.50 |
| 核减计算-高精度 | initial=10.333, final=5.111 | reduced=5.22（保留两位小数） |
| 列表查询-含筛选 | status="已填写", productManager="张三" | 仅返回符合条件记录，含 reduced_workload |
| 列表查询-无筛选 | 无参数 | 返回全部记录，含 reduced_workload |
| 导出-正常筛选 | status="已填写" | Excel 内容正确，字段顺序一致 |
| 导出-组合筛选 | status="已核定", productManager="李四" | Excel 仅含同时满足两个条件的记录 |
| 导出-超限 | 数据量 60000 条 | 仅导出前 50000 条，提示信息正确 |
| 导出-无数据 | 筛选条件无匹配 | 导出空 Excel（仅表头）或返回提示 |
| 详情查询-含核减 | id=1 | 返回完整数据，含 reduced_workload |
| 持久化验证 | 更新 final_workload | 数据库中 reduced_workload 同步更新 |

### 7.2 集成测试（Controller + Service + DB）

| 场景 | 验证点 |
|------|--------|
| 端到端导出流程 | 请求 → 数据库查询 → Excel 生成 → 文件下载全链路 |
| 大数据量导出 | 50000 条导出响应时间 < 10s，不 OOM |
| 核减计算事务一致性 | final_workload 和 reduced_workload 同时成功/失败 |
| 数值精度 | 极端小数位输入时，保留两位小数正确 |

### 7.3 前端 E2E 测试（关键路径）

| 场景 | 操作步骤 |
|------|---------|
| 列表核减展示 | 进入列表页 → 已填写/已核定需求展示 reduced_workload → 正值显示红色 |
| 详情核减展示 | 点击详情 → 弹窗/页面展示 reduced_workload → 数值正确 |
| 导出-全量 | 点击导出 → 下载 Excel → 打开验证字段完整、数据正确 |
| 导出-按状态筛选 | 选择状态="已填写" → 点击导出 → Excel 仅含已填写 |
| 导出-按产品经理筛选 | 选择产品经理="张三" → 点击导出 → Excel 仅含张三 |
| 导出-组合筛选 | 同时选择状态和产品经理 → 导出结果满足两个条件 |
| 导出-超限提示 | 全量导出时若数据量 > 50000 → 查看提示信息 |

---

## 8. 已知限制与风险

| 限制/风险 | 影响 | 缓解措施 |
|----------|------|---------|
| 导出 50000 条上限 | 超大数据量无法一次性导出 | 提供筛选条件缩小范围；未来可扩展异步导出/分片下载 |
| 核减计算在应用层 | 若绕过应用直接修改数据库，可能出现数据不一致 | 业务上禁止直接改库；未来可加数据库触发器兜底 |
| 无汇总统计 Sheet | 当前导出仅为明细数据，缺乏按系统/人员汇总 | 报表需求中明确仅需明细；未来可扩展多 Sheet 汇总 |
| 导出文件无密码保护 | 敏感数据（金额）直接明文导出 | 当前为内网系统，风险可控；未来可加密码保护或水印 |
| 前端红色预警样式 | 色弱用户可能无法区分 | 可辅以图标（如 ↑ 箭头）增强辨识度 |

---

## 9. 依赖关系

### 上游依赖（本 Story 依赖的）
- 数据库 `t_workload_demand` 表已初始化（含 reduced_workload 字段）
- Story 09：最终核定工作量填写（产生 final_workload 和 reduced_workload 数据）
- MyBatis-Plus 分页插件已配置
- EasyExcel 依赖已引入（与 Story 01 共用）
- 前端 Vue 2 项目基础框架及 Axios 封装已完成

### 下游依赖（依赖本 Story 的）
- 管理员复核模块（可能依赖报表导出结果进行人工核对）
- 看板/统计模块（可能依赖 reduced_workload 进行汇总分析）
- 绩效考核模块（可能依赖核减工作量数据进行评估）

---

## 10. 完成定义（Definition of Done）

- [ ] 所有 AC（AC-1 至 AC-6）通过手动验证
- [ ] Service 层核心方法单元测试覆盖率 ≥ 80%
- [ ] 接口响应时间：列表查询 < 200ms（1000 条数据）；导出 10000 条 < 5s
- [ ] Excel 导出在 Chrome/Edge 浏览器验证通过，文件可正常打开
- [ ] 导出字段顺序、格式、命名符合需求定义
- [ ] 核减工作量计算精度正确（BigDecimal 运算，保留两位小数）
- [ ] 导出超限 50000 条时提示信息正确显示
- [ ] 代码符合 AGENTS.md 中的后端规范（分层、Result 包装、异常处理）
- [ ] 前端布局符合 `docs/frontend-layout-guidelines.md`
- [ ] 数据库变更已同步到 `yxtyg-admin/src/main/resources/db/init.sql`
