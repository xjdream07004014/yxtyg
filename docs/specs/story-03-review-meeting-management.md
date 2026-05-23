# Story 03: 评审统计 — 功能规格说明书（Spec）

> **遵循 Superpowers 工作流标准编写**
> 
> 状态：已实现 ✅ | 最后更新：2026-05-22 | 负责人：AI 辅助编写

---

## 1. 用户故事

**作为** 系统管理员，
**我想要** 录入和管理评审会议纪要（需求号、会议时间、与会人员、会议内容），并借助 AI 自动识别与会人员信息，
**以便** 统计各地市参与评审的频次，评估一线体验官的评审参与度，支撑月度看板的"评审参与"达标统计。

**业务价值：**
- 评审会议纪要是月度看板"评审参与"统计的数据源（达标标准：≥2 次/月）
- 与会人员信息用于统计各地市的评审参与度
- AI 辅助识别可减少手动录入与会人员的工作量

---

## 2. 验收标准（Acceptance Criteria）

### AC-1: 分页查询评审会议纪要
```gherkin
Given 系统中已存在评审会议纪要数据
When 管理员访问评审统计页面
Then 页面默认展示第 1 页，每页 10 条记录
And 列表按会议时间降序排列（最近的在前）
```

**筛选条件：**
| 条件字段 | 匹配方式 | 说明 |
|---------|---------|------|
| 会议时间范围 | 区间查询 | 开始日期 00:00:00 到 结束日期 23:59:59 |
| 与会人员 | JSON 字段模糊匹配（LIKE） | 在 participants 字段中搜索姓名 |

### AC-2: 新增评审会议纪要
```gherkin
Given 管理员填写会议纪要表单
When 提交表单时
Then 系统校验：需求号必填、标题必填、会议时间必填
And 校验：与会人员至少 1 人，每人必须填写姓名和地市
And 与会人员以 JSON 数组存储：[{"name":"姓名","city":"地市"}]
And 保存成功后刷新列表
```

### AC-3: 编辑评审会议纪要
```gherkin
Given 管理员选择一条记录点击编辑
When 修改信息后提交
Then 系统校验与新增相同规则
And 更新成功后刷新列表
```

### AC-4: 删除评审会议纪要
```gherkin
Given 管理员点击删除按钮
When 确认删除后
Then 系统物理删除该记录
And 刷新列表
```

### AC-5: 与会人员展示
```gherkin
Given 列表中展示与会人员字段
When 渲染时
Then 将 JSON 数组解析为"姓名(地市)、姓名(地市)"格式
And 原始 JSON 无法解析时，直接展示原始字符串
```

### AC-6: 会议时间格式化展示
```gherkin
Given 列表中展示会议时间字段
When 渲染时
Then 将 LocalDateTime 格式化为 "yyyy-MM-dd HH:mm:ss"
And 短时间格式（如不含秒）自动补零
```

### AC-7: AI 识别与会人员
```gherkin
Given 管理员在弹窗中粘贴签到文本
When 点击识别按钮
Then 系统调用 AI 服务解析文本
And 返回 JSON 数组：[{"name":"姓名","city":"地市"}]
And 自动填充到与会人员列表中
And 识别失败时给出友好提示
```

**AI 识别输入示例：**
```
苏州任丽华
盐城衡旭东
淮安张和玲
```

**AI 识别输出示例：**
```json
[
  {"name": "任丽华", "city": "苏州"},
  {"name": "衡旭东", "city": "盐城"},
  {"name": "张和玲", "city": "淮安"}
]
```

### AC-8: 导出 Excel
```gherkin
Given 管理员设置筛选条件
When 点击导出按钮
Then 系统生成带样式的 Excel 文件
And 导出数据与当前筛选结果一致
```

**注意：** 前端导出按钮当前被注释掉，但后端导出接口已实现。

### AC-9: 与会人员表单交互
```gherkin
Given 管理员在新增/编辑弹窗中
When 点击"添加与会人"
Then 动态增加一行：姓名输入框 + 地市下拉选择 + 删除按钮
And 至少保留一个与会人
And 删除按钮可移除对应行
```

### AC-10: 前端校验
```gherkin
Given 管理员提交表单
When 校验不通过时
Then 需求号空：提示"请输入需求号"
And 标题空：提示"请输入标题"
And 会议时间空：提示"请选择会议时间"
And 所有有效与会人无地市：提示"请为'xxx'选择所属地市"
```

---

## 3. 功能范围边界

### 3.1 在范围内（In Scope）
- ✅ 评审会议纪要 CRUD（增删改查）
- ✅ 分页列表展示（含排序、筛选）
- ✅ 与会人员 JSON 存储与解析展示
- ✅ AI 辅助识别与会人员
- ✅ 会议时间范围筛选
- ✅ Excel 导出（后端已实现）
- ✅ 表单动态增删与会人员

### 3.2 不在范围内（Out of Scope）
- ❌ 操作日志（当前无审计记录）
- ❌ 前端导出按钮（当前注释掉）
- ❌ 与会人员与体验官表的自动关联/校验
- ❌ 评审会议与工单的关联
- ❌ 评审参与度的自动统计（由看板模块负责）
- ❌ 批量删除
- ❌ 导入功能

---

## 4. 技术方案

### 4.1 架构概览

```
前端 (Vue 2)                          后端 (Spring Boot 2.7)
├─ Review.vue  ────────────────────► ├─ ReviewMeetingController
├─ api/review.js                      │   ├─ /list     → queryPage
│   └─ request.js (Axios)             │   ├─ /{id}     → getById
│       └─ baseURL: /api              │   ├─ /add      → save
│                                     │   ├─ /update   → updateById
│                                     │   └─ /delete/{id} → removeById
│                                     │   └─ /export   → exportExcel
│                                     │
│                                     ├─ ReviewMeetingServiceImpl
│                                     │   ├─ queryPage (MyBatis-Plus)
│                                     │   └─ exportExcel (EasyExcel)
│                                     │
│                                     ├─ AiController
│                                     │   └─ /parse-participants
│                                     │
│                                     └─ ReviewMeetingMapper
│
└─ 前端路由: /review                └─ 数据库: t_review_meeting
```

### 4.2 关键技术决策

| 决策 | 选型 | 理由 |
|------|------|------|
| 与会人员存储 | JSON 字符串 | 灵活存储动态人数，无需关联表 |
| AI 识别 | Ollama + 预设 Agent | `participant_parser` Agent 已预配置提示词 |
| 时间范围查询 | SQL BETWEEN | 前端传日期字符串，后端拼接 00:00:00 / 23:59:59 |
| 前端表单 | 动态数组 + v-for | 支持任意人数的与会人录入 |
| 导出 | EasyExcel | 与现有技术栈一致 |

---

## 5. 接口契约

### 5.1 接口清单

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/review/list` | 分页查询 |
| GET | `/api/review/{id}` | 根据 ID 获取 |
| POST | `/api/review/add` | 新增 |
| PUT | `/api/review/update` | 更新 |
| DELETE | `/api/review/delete/{id}` | 删除 |
| GET | `/api/review/export` | 导出 Excel |
| POST | `/api/ai/parse-participants` | AI 识别与会人员 |

### 5.2 请求/响应示例

**分页查询：**
```http
GET /api/review/list?meetingTimeStart=2026-05-01&meetingTimeEnd=2026-05-31&current=1&size=10
```
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "records": [
      {
        "id": 1,
        "demandNo": "REQ-202605-001",
        "title": "系统架构评审",
        "meetingTime": "2026-05-20 14:00:00",
        "participants": "[{\"name\":\"任丽华\",\"city\":\"苏州\"},{\"name\":\"衡旭东\",\"city\":\"盐城\"}]",
        "content": "讨论了系统架构优化方案",
        "createTime": "2026-05-20T14:00:00",
        "updateTime": "2026-05-20T14:00:00"
      }
    ],
    "total": 1,
    "current": 1,
    "size": 10
  }
}
```

**AI 识别与会人员：**
```http
POST /api/ai/parse-participants
Content-Type: application/json

{"text": "苏州任丽华\n盐城衡旭东"}
```
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {"name": "任丽华", "city": "苏州"},
    {"name": "衡旭东", "city": "盐城"}
  ]
}
```

---

## 6. 数据模型

### 6.1 评审会议纪要表 `t_review_meeting`

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 主键 |
| demand_no | VARCHAR(50) | NOT NULL | 评审方案需求号 |
| title | VARCHAR(200) | NOT NULL | 标题 |
| meeting_time | DATETIME | NOT NULL | 会议时间 |
| participants | JSON | NULL | 与会人列表 `[{"name","city"}]` |
| content | TEXT | NULL | 会议内容 |
| create_time | DATETIME | DEFAULT CURRENT_TIMESTAMP | 创建时间 |
| update_time | DATETIME | ON UPDATE CURRENT_TIMESTAMP | 更新时间 |

**索引：**
- `idx_meeting_time` — 时间范围查询
- `idx_demand_no` — 需求号查询

---

## 7. 测试策略

### 7.1 单元测试（后端 Service 层）

| 测试场景 | 输入 | 预期结果 |
|---------|------|---------|
| 分页查询-无条件 | current=1, size=10 | 按 meeting_time DESC 返回 |
| 分页查询-时间范围 | 2026-05-01 ~ 2026-05-31 | 仅返回该范围内数据 |
| 分页查询-与会人员 | participantName="张" | LIKE 匹配 participants 字段 |
| 新增-正常 | 完整合法数据 | 数据入库 |
| 新增-必填缺失 | demandNo="" | 抛出异常或校验失败 |
| 编辑-正常 | 修改后的数据 | 数据更新 |
| 删除-正常 | id=1 | 记录删除 |

### 7.2 集成测试

| 场景 | 验证点 |
|------|--------|
| AI 识别 | 粘贴签到文本 → 解析 → 返回正确 JSON |
| 时间范围查询 | 跨月/跨年边界值 |
| 导出功能 | 筛选后导出数据一致性 |

### 7.3 前端 E2E 测试

| 场景 | 操作步骤 |
|------|---------|
| 新增流程 | 点击新增 → 填写表单 → 添加与会人 → AI 识别 → 提交 → 列表刷新 |
| 编辑流程 | 点击编辑 → 修改数据 → 提交 → 列表更新 |
| AI 识别 | 点击 AI 识别 → 粘贴文本 → 点击识别 → 列表填充 |
| 删除流程 | 点击删除 → 确认 → 列表更新 |

---

## 8. 已知限制与风险

| 限制/风险 | 影响 | 缓解措施 |
|----------|------|---------|
| 无操作日志 | 无法审计谁增删改了会议纪要 | 当前需求未要求，如需可参照体验官管理模块添加 |
| 导出按钮被注释 | 用户无法在前端触发导出 | 后端接口已就绪，取消注释即可启用 |
| 与会人员与体验官无关联 | 无法校验与会人是否为系统内体验官 | 当前为独立录入，未来可添加校验 |
| AI 识别依赖 Ollama | 服务不可用时 AI 功能失效 | 前端已做错误提示，可降级为手动录入 |
| JSON 格式脆弱 | participants 字段格式错误时解析失败 | 前端控制录入格式，编辑时自动反序列化 |

---

## 9. 依赖关系

### 上游依赖（本 Story 依赖的）
- 数据库 `t_review_meeting` 表已初始化
- AI 服务（`/api/ai/parse-participants`）已配置
- MyBatis-Plus 分页插件已配置

### 下游依赖（依赖本 Story 的）
- 月度看板：`DashboardServiceImpl.buildReviewStatistics()` 按月统计各地市参与次数
- 向量搜索：评审内容未来可能向量化（当前未实现）

---

## 10. 完成定义（Definition of Done）

- [ ] 所有 AC（AC-1 至 AC-10）通过手动验证
- [ ] AI 识别功能在 Ollama 服务可用时正常工作
- [ ] Service 层核心方法单元测试覆盖率 ≥ 80%
- [ ] 接口响应时间：分页查询 < 200ms
- [ ] 代码符合 AGENTS.md 中的后端规范
- [ ] 前端布局符合 `docs/frontend-layout-guidelines.md`
- [ ] 数据库变更已同步到 `yxtyg-admin/src/main/resources/db/init.sql`
