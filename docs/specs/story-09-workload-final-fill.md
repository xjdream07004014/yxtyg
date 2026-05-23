# Story 09: 最终核定工作量填写 — 功能规格说明书（Spec）

> **遵循 Superpowers 工作流标准编写**
> 
> 状态：已实现 ✅ | 最后更新：2026-05-22 | 负责人：AI 辅助编写

---

## 1. 用户故事

**作为** 产品经理，
**我想要** 在系统中填写本人负责需求的最终核定工作量，
**以便** 完成工作量核定流程，为后续核减工作量自动核算与报表统计提供数据基础。

**业务价值：**
- 最终核定工作量是工作量核减计算的核心输入，直接影响项目成本核算与资源评估
- 限定产品经理仅能看到并填写本人负责的待填写需求，避免误操作和数据混乱
- 状态流转（待填写 → 已填写）为后续管理员的复核确认提供清晰的阶段标识

---

## 2. 验收标准（Acceptance Criteria）

### AC-1: 列表仅展示本人负责的待填写需求
```gherkin
Given 系统中存在多条工作量需求数据
When 产品经理登录系统并进入最终核定工作量填写页面
Then 列表仅展示 product_manager 等于当前登录人且 status 为"待填写"的需求
And 列表按 create_time 降序排列（最新创建的需求在前）
```

### AC-2: 填写并提交最终核定工作量
```gherkin
Given 产品经理在填写页面选择一条待填写需求
When 输入最终核定工作量（数值 > 0）并点击提交
Then 系统将 final_workload 更新为提交值
And 状态自动从"待填写"变更为"已填写"
```

### AC-3: 核减工作量自动计算
```gherkin
Given 产品经理成功提交最终核定工作量
When 系统更新 final_workload 字段
Then 自动计算 reduced_workload = initial_workload - final_workload
And 将计算结果同步写入数据库 reduced_workload 字段
```

### AC-4: 已填写/已核定的需求不允许重复提交
```gherkin
Given 某条需求的状态已为"已填写"或"已核定"
When 产品经理尝试对该需求进行再次提交
Then 系统拦截请求并返回提示："该需求已填写/已核定，不允许重复提交"
And 数据库状态及数据保持不变
```

### AC-5: 前端表单校验
```gherkin
Given 产品经理打开最终工作量填写表单
When 未输入最终工作量或输入值 ≤ 0 时点击提交
Then 前端实时拦截提交行为
And 提示"最终核定工作量必填，且必须大于 0"
And 不向服务端发送请求
```

### AC-6: 数据一致性校验
```gherkin
Given 产品经理提交最终核定工作量
When 最终工作量 ≥ 初核工作量时
Then 系统允许提交（核减工作量计算结果为 0 或负数）
And 记录实际核减值（允许为负数，表示工作量追加）
```

---

## 3. 功能范围边界

### 3.1 在范围内（In Scope）
- ✅ 产品经理视角的需求列表查询（仅限本人 + 状态"待填写"）
- ✅ 最终核定工作量表单填写与提交
- ✅ 提交后状态自动流转（待填写 → 已填写）
- ✅ 核减工作量自动计算并持久化（reduced_workload = initial_workload - final_workload）
- ✅ 已填写/已核定状态的重复提交拦截
- ✅ 前端必填及数值范围校验
- ✅ 后端数据权限校验（防止通过接口绕过前端限制）

### 3.2 不在范围内（Out of Scope）
- ❌ 需求的新增、初核工作量录入（由上游模块负责）
- ❌ 状态的"已核定"流转（由管理员复核模块负责，属于后续 Story）
- ❌ 报表导出功能（见 Story 10）
- ❌ 按系统/时间等多维度筛选（当前仅按产品经理和状态过滤）
- ❌ 批量填写最终工作量（当前仅支持单条提交）
- ❌ 操作日志审计（如需，需后续扩展）

---

## 4. 技术方案

### 4.1 架构概览

```
前端 (Vue 2)                          后端 (Spring Boot 2.7)
├─ WorkloadFinalFill.vue  ──────────► ├─ WorkloadDemandController
├─ api/workloadDemand.js              │   ├─ /pendingList → queryPendingByProductManager
│   ├─ request.js (Axios)             │   └─ /fillFinal/{id} → fillFinalWorkload
│   │   └─ baseURL: /api              │
│   │                                 ├─ WorkloadDemandServiceImpl
│   │                                 │   ├─ queryPendingByProductManager (MyBatis-Plus)
│   │                                 │   └─ fillFinalWorkload (含校验 + 计算)
│   │                                 │
│   │                                 └─ WorkloadDemandMapper (MyBatis-Plus)
│   │
└─ 前端路由: /workload/final-fill     └─ 数据库: t_workload_demand
```

### 4.2 关键技术决策

| 决策 | 选型 | 理由 |
|------|------|------|
| ORM | MyBatis-Plus | 简化条件查询，与现有技术栈一致 |
| 状态流转 | 服务端硬编码状态变更 | 简单明确，避免引入状态机框架的过度设计 |
| 核减计算 | 服务端实时计算并写入 | 保证数据一致性，避免前端计算后传入 |
| 权限校验 | 双层校验：前端过滤 + 后端 product_manager 匹配 | 防止接口绕过，数据安全 |
| 事务 | `@Transactional` 包裹 fillFinalWorkload | 保证 final_workload、reduced_workload、status 三字段原子更新 |
| 数值精度 | `BigDecimal` | 避免浮点数精度问题，与数据库 DECIMAL 对应 |

---

## 5. 接口契约

### 5.1 接口清单

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/workloadDemand/pendingList` | 查询当前产品经理的待填写需求列表 |
| PUT | `/api/workloadDemand/fillFinal/{id}` | 提交最终核定工作量 |

### 5.2 请求/响应示例

**查询待填写列表：**
```http
GET /api/workloadDemand/pendingList?current=1&size=10
Headers:
  X-User-Name: 张三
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
        "status": "待填写",
        "createTime": "2026-05-20T10:00:00",
        "updateTime": "2026-05-20T10:00:00"
      }
    ],
    "total": 3,
    "current": 1,
    "size": 10
  }
}
```

**提交最终核定工作量：**
```http
PUT /api/workloadDemand/fillFinal/1
Content-Type: application/json
X-User-Name: 张三

{
  "finalWorkload": 12.00
}
```

**成功响应：**
```json
{
  "code": 200,
  "message": "提交成功",
  "data": {
    "id": 1,
    "finalWorkload": 12.00,
    "reducedWorkload": 3.50,
    "status": "已填写"
  }
}
```

**重复提交失败响应：**
```json
{
  "code": 400,
  "message": "该需求已填写/已核定，不允许重复提交",
  "data": null
}
```

**权限不足响应：**
```json
{
  "code": 403,
  "message": "您无权操作该需求",
  "data": null
}
```

---

## 6. 数据模型

### 6.1 工作量需求表 `t_workload_demand`

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 主键 |
| demand_name | VARCHAR(200) | NOT NULL | 需求名称 |
| demand_desc | TEXT | NULL | 需求描述 |
| product_manager | VARCHAR(50) | NOT NULL | 产品经理（权限过滤字段） |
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
| 查询待填写列表-正常 | X-User-Name="张三", status="待填写" | 仅返回张三的待填写需求 |
| 查询待填写列表-无数据 | X-User-Name="李四" | 返回空列表，total=0 |
| 填写最终工作量-正常 | id=1, finalWorkload=10.00 | final_workload=10.00, reduced_workload=5.50, status="已填写" |
| 填写最终工作量-等于初核 | id=1, finalWorkload=15.50 | reduced_workload=0.00, status="已填写" |
| 填写最终工作量-大于初核 | id=1, finalWorkload=20.00 | reduced_workload=-4.50, status="已填写" |
| 重复提交-已填写 | id=1（status="已填写"） | 抛出 BusinessException，数据不变 |
| 重复提交-已核定 | id=2（status="已核定"） | 抛出 BusinessException，数据不变 |
| 越权提交 | 当前用户="李四"，操作 id 属于"张三" | 抛出 BusinessException，提示无权操作 |
| finalWorkload 为 null | finalWorkload=null | 抛出 BusinessException，必填校验失败 |
| finalWorkload 为 0 | finalWorkload=0 | 抛出 BusinessException，必须大于 0 |
| finalWorkload 为负数 | finalWorkload=-1.00 | 抛出 BusinessException，必须大于 0 |

### 7.2 集成测试（Controller + Service + DB）

| 场景 | 验证点 |
|------|--------|
| 端到端填写流程 | 请求 → 数据库更新 → 响应全链路 |
| 事务一致性 | final_workload、reduced_workload、status 三字段同时成功/同时失败 |
| 并发重复提交 | 同一需求并发提交时，仅一条成功，其余被拦截 |

### 7.3 前端 E2E 测试（关键路径）

| 场景 | 操作步骤 |
|------|---------|
| 正常填写流程 | 进入列表 → 点击填写 → 输入最终工作量 → 提交 → 列表刷新 → 该需求消失 |
| 前端校验-为空 | 点击提交 → 提示"最终核定工作量必填" → 不发请求 |
| 前端校验-为0 | 输入 0 → 提示"必须大于 0" → 不发请求 |
| 前端校验-为负数 | 输入 -1 → 提示"必须大于 0" → 不发请求 |
| 重复提交拦截 | 通过浏览器回退再次提交 → 提示"不允许重复提交" |

---

## 8. 已知限制与风险

| 限制/风险 | 影响 | 缓解措施 |
|----------|------|---------|
| 无乐观锁 | 并发提交同一需求可能产生竞态条件 | 数据库层面通过状态条件更新（WHERE status='待填写'），仅更新成功表示竞争获胜 |
| 单条提交 | 需求量大时操作效率低 | 当前业务场景下单人待填写需求量通常 < 50 条，可接受；未来可扩展批量填写 |
| 用户身份从请求头获取 | 存在伪造风险 | 未来接入统一认证后替换为 JWT/Session 鉴权 |
| 核减量为负值 | 业务上表示工作量追加，需报表侧正确解读 | 在报表展示时保留正负号，Excel 导出格式统一为数值型 |

---

## 9. 依赖关系

### 上游依赖（本 Story 依赖的）
- 数据库 `t_workload_demand` 表已初始化
- 初核工作量录入模块已完成（产生"待填写"状态的数据）
- MyBatis-Plus 分页插件已配置
- 前端 Vue 2 项目基础框架及 Axios 封装已完成

### 下游依赖（依赖本 Story 的）
- Story 10：核减工作量自动核算与报表导出（依赖本 Story 产生的 final_workload 和 reduced_workload）
- 管理员复核模块（依赖本 Story 将状态更新为"已填写"，作为复核触发条件）

---

## 10. 完成定义（Definition of Done）

- [ ] 所有 AC（AC-1 至 AC-6）通过手动验证
- [ ] Service 层核心方法单元测试覆盖率 ≥ 80%
- [ ] 接口响应时间：列表查询 < 200ms（1000 条数据）
- [ ] 前端表单校验在 Chrome/Edge 浏览器验证通过
- [ ] 重复提交拦截在并发场景下验证通过
- [ ] 核减工作量计算精度正确（BigDecimal 运算，保留两位小数）
- [ ] 代码符合 AGENTS.md 中的后端规范（分层、Result 包装、异常处理）
- [ ] 前端布局符合 `docs/frontend-layout-guidelines.md`
- [ ] 数据库变更已同步到 `yxtyg-admin/src/main/resources/db/init.sql`
