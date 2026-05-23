# Story 04: 转培上报 — 功能规格说明书（Spec）

> **遵循 Superpowers 工作流标准编写**
> 
> 状态：已实现 ✅ | 最后更新：2026-05-22 | 负责人：AI 辅助编写

---

## 1. 用户故事

**作为** 系统管理员，
**我想要** 录入和管理各地市的转培（转化培训）上报记录，包括培训时间、组织人员、培训主体、覆盖人数及培训截图，
**以便** 统计各地市每月培训覆盖人次，支撑月度看板的"转培覆盖"达标统计（标准：≥50 人次/月），并留存培训过程凭证。

**业务价值：**
- 转培上报数据是月度看板"转培覆盖"统计的核心数据源
- 培训截图作为过程凭证，支持事后抽查和审计
- AI 辅助识别可减少从 Excel/表格文本手动录入培训记录的工作量

---

## 2. 验收标准（Acceptance Criteria）

### AC-1: 分页查询转培上报列表
```gherkin
Given 系统中已存在转培上报数据
When 管理员访问转培上报页面
Then 页面默认展示第 1 页，每页 10 条记录
And 列表按创建时间降序排列（最新的在前）
And 每条记录展示：地市、培训月份、培训次数、覆盖人次、上报时间、上报人
```

**筛选条件：**
| 条件字段 | 匹配方式 | 说明 |
|---------|---------|------|
| 地市 | 精确匹配 | 下拉选择江苏省 13 个地市 |
| 培训月份 | 精确匹配 | 月份选择器，格式 yyyy-MM |
| 培训内容 | 模糊匹配（LIKE） | 关联查询培训记录表的 training_content 字段 |
| 培训主体 | 模糊匹配（LIKE） | 关联查询培训记录表的 training_subject 字段 |

**注意：** 当使用"培训内容"或"培训主体"筛选时，系统先查询培训记录表获取关联的 report_id 列表，再在上报表中 IN 查询。若无匹配记录则直接返回空结果。

### AC-2: 查看培训详情
```gherkin
Given 管理员点击列表中的"查看详情"
When 弹窗展示详情
Then 显示培训记录明细列表：培训时间、组织人员、培训主体、覆盖人数、培训内容
And 有截图的记录显示"查看"按钮，点击可预览图片
And 无截图的记录显示"-"
```

### AC-3: 新增转培上报
```gherkin
Given 管理员点击"新增"按钮
When 填写主表信息（地市、培训月份、上报时间、上报人）和培训记录明细后提交
Then 系统校验：地市必填、培训月份必填、上报时间必填
And 校验：至少包含 1 条有效的培训记录（trainingTime/organizer/trainingSubject/coverageCount 至少填一项）
And 同一地市同一培训月份不允许重复（唯一约束 uk_city_month）
And 自动计算并保存：record_count = 培训记录条数，training_person_count = 覆盖人数合计
And 上报成功后刷新列表
```

### AC-4: 编辑转培上报
```gherkin
Given 管理员选择一条记录点击"编辑"
When 修改信息后提交
Then 系统校验与新增相同规则
And 编辑时排除自身进行地市+月份唯一性校验
And 培训记录采用"全量替换"策略：先删除旧记录，再插入新记录
And 编辑模式下保留未修改的图片（若记录有 hasScreenshot=true 但无新上传图片，从原记录复制二进制数据）
And 更新成功后刷新列表
```

### AC-5: 删除转培上报
```gherkin
Given 管理员点击单条记录的"删除"按钮
When 确认删除后
Then 系统级联删除该上报记录及其关联的所有培训记录明细（含截图二进制数据）
And 刷新列表
```

### AC-6: 培训截图上传与管理
```gherkin
Given 管理员在新增/编辑弹窗中操作培训记录
When 需要上传截图时
Then 支持两种方式：
  1. 点击上传按钮选择图片文件
  2. 点击单元格后粘贴剪贴板图片（Ctrl+V）
And 图片自动压缩至 3MB 以内（JPEG 格式，质量递减压缩）
And 图片以 Base64 编码随表单提交，后端存储为 LONGBLOB
And 详情中已保存的图片支持点击查看，按记录 ID 异步加载（/api/training/record/image/{id}）
And 支持切换"适应屏幕"和"原始大小"两种预览模式
```

### AC-7: AI 识别培训记录
```gherkin
Given 管理员在新增/编辑弹窗中点击"AI识别"按钮
When 粘贴表格文本（如从 Excel 复制的制表符分隔文本）并点击"识别"
Then 系统调用大模型智能体（agent_code=training_parser）解析文本
And 自动提取字段：地市、组织人员、培训内容、培训时间、覆盖人数
And 将解析结果填充到培训记录表格中
And 若首条记录包含地市信息，自动填充到表单的地市字段
And 新识别记录与已有有效记录合并展示
```

**AI 识别提示词配置（t_agent_config）：**
- 智能体编码：`training_parser`
- 系统提示词定义字段映射规则和时间格式转换规则
- 要求输出 JSON 数组格式

### AC-8: Excel 导出
```gherkin
Given 管理员设置筛选条件或全量
When 点击导出按钮
Then 系统生成 Excel 文件（当前实现导出主表数据）
And 文件名：转培上报记录.xlsx
And 导出数据与当前筛选结果一致
```

**注意：** 当前导出按钮在前端被注释隐藏，如需启用需取消注释 Training.vue 中对应代码。

---

## 3. 功能范围边界

### 3.1 在范围内（In Scope）
- ✅ 转培上报 CRUD（增删改查）
- ✅ 分页列表展示（含排序、筛选）
- ✅ 培训记录明细管理（表格形式嵌套编辑）
- ✅ 培训截图上传/粘贴/压缩/预览
- ✅ AI 智能识别培训记录（调用大模型）
- ✅ Excel 导出（主表数据）
- ✅ 地市+月份唯一性校验

### 3.2 不在范围内（Out of Scope）
- ❌ Excel 批量导入（当前仅支持单条新增+AI识别）
- ❌ 批量删除（仅支持单条删除）
- ❌ 操作日志审计（无 t_training_log 表）
- ❌ 图片独立管理（图片强关联培训记录，无独立文件管理）
- ❌ 导出包含培训记录明细（当前仅导出主表）
- ❌ 培训截图的在线标注/编辑
- ❌ 数据权限隔离（所有用户可见全部地市数据）

---

## 4. 技术方案

### 4.1 架构概览

```
前端 (Vue 2)                          后端 (Spring Boot 2.7)
├─ Training.vue  ───────────────────► ├─ TrainingReportController
├─ api/training.js                    │   ├─ /report/list      → queryPage
│   ├─ request.js (Axios)             │   ├─ /report/detail/{id} → getDetail
│   │   └─ baseURL: /api              │   ├─ /report/add       → saveWithRecords
│   │                                 │   ├─ /report/update    → saveWithRecords
│   │                                 │   ├─ /report/delete/{id} → deleteWithRecords
│   │                                 │   ├─ /export           → exportExcel
│   │                                 │   └─ /record/image/{id} → getImage (二进制流)
│   │                                 │
│   │                                 ├─ TrainingReportServiceImpl
│   │                                 │   ├─ queryPage (MyBatis-Plus 分页，含关联查询)
│   │                                 │   ├─ getDetail (主表+明细查询)
│   │                                 │   ├─ saveWithRecords (事务：保存主表+替换明细)
│   │                                 │   ├─ deleteWithRecords (事务：删除明细+主表)
│   │                                 │   └─ exportExcel (EasyExcel)
│   │                                 │
│   │                                 ├─ TrainingRecordServiceImpl
│   │                                 │   └─ listByReportId / deleteByReportId / save
│   │                                 │
│   │                                 ├─ AiController (/api/ai/parse-training)
│   │                                 │   └─ AiServiceImpl.parseTrainingRecords
│   │                                 │       └─ 调用 training_parser 智能体
│   │                                 │
│   │                                 └─ TrainingReportMapper / TrainingRecordMapper
│   │                                     (MyBatis-Plus)
│   │
└─ 前端路由: /training               └─ 数据库: t_training_report + t_training_record
```

### 4.2 关键技术决策

| 决策 | 选型 | 理由 |
|------|------|------|
| 主从表设计 | t_training_report（主表）+ t_training_record（明细表） | 一个地市每月一条上报记录，含多条培训明细 |
| 唯一约束 | uk_city_month | 避免同一地市同月重复上报 |
| 图片存储 | MySQL LONGBLOB | 截图数量不多，单体应用内聚存储，无需额外文件服务 |
| 图片传输 | 表单提交 Base64，详情按需加载二进制流 | 避免详情查询时全量加载图片导致接口臃肿 |
| 图片压缩 | 前端 Canvas 压缩（JPEG，质量递减） | 减轻服务端压力，3MB 阈值平衡清晰度与存储 |
| 编辑策略 | 全量替换明细 + 图片继承 | 实现简单，编辑时删除旧记录再插入新记录；原图通过 ID 匹配继承 |
| AI 识别 | 动态智能体配置（t_agent_config） | 提示词和模型参数可配置，无需重启服务 |
| 关联查询 | 先查明细表 report_id，再 IN 查询主表 | 简单直接，数据量可控 |

---

## 5. 接口契约

### 5.1 接口清单

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/training/report/list` | 分页查询上报列表 |
| GET | `/api/training/report/detail/{id}` | 获取上报详情（含培训记录明细） |
| POST | `/api/training/report/add` | 新增培训上报 |
| PUT | `/api/training/report/update` | 更新培训上报 |
| DELETE | `/api/training/report/delete/{id}` | 删除培训上报（级联删除明细） |
| GET | `/api/training/export` | 导出 Excel |
| GET | `/api/training/record/image/{id}` | 获取培训截图图片（二进制流） |
| POST | `/api/ai/parse-training` | AI 识别培训记录文本 |

### 5.2 请求/响应示例

**分页查询：**
```http
GET /api/training/report/list?city=苏州&reportMonth=2026-03&current=1&size=10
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
        "reportMonth": "2026-03",
        "reportTime": "2026-03-15",
        "reporter": "张三",
        "recordCount": 3,
        "trainingPersonCount": 156,
        "createTime": "2026-03-15T10:00:00",
        "updateTime": "2026-03-15T10:00:00"
      }
    ],
    "total": 1,
    "current": 1,
    "size": 10
  }
}
```

**新增/更新请求：**
```http
POST /api/training/report/add
Content-Type: application/json

{
  "city": "苏州",
  "reportMonth": "2026-03",
  "reportTime": "2026-03-15",
  "reporter": "张三",
  "records": [
    {
      "trainingTime": "2026-03-02",
      "organizer": "政企客户部",
      "trainingSubject": "开门红商客培训及复盘",
      "coverageCount": 90,
      "trainingContent": "开门红商客培训及复盘",
      "screenshotBase64": "/9j/4AAQ...",
      "screenshotName": "培训截图1.jpg",
      "screenshotType": "image/jpeg",
      "hasScreenshot": true
    }
  ]
}
```

**AI 识别请求/响应：**
```http
POST /api/ai/parse-training
Content-Type: application/json

{
  "text": "地市\t组织人员\t辅导主题\t辅导时间\t覆盖人数\n苏州\t政企客户部\t开门红商客培训\t20260302\t90"
}
```
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "city": "苏州",
      "organizer": "政企客户部",
      "trainingContent": "开门红商客培训",
      "trainingTime": "2026-03-02",
      "coverageCount": "90"
    }
  ]
}
```

---

## 6. 数据模型

### 6.1 转培上报主表 `t_training_report`

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 主键 |
| city | VARCHAR(20) | NOT NULL | 地市（江苏省 13 地市之一） |
| report_month | VARCHAR(10) | NOT NULL | 培训月份，格式 yyyy-MM |
| report_time | DATE | NULL | 上报时间 |
| reporter | VARCHAR(50) | NULL | 上报人 |
| record_count | INT | DEFAULT 0 | 培训记录条数 |
| training_person_count | INT | DEFAULT 0 | 培训人数（覆盖人数合计） |
| create_time | DATETIME | DEFAULT CURRENT_TIMESTAMP | 创建时间 |
| update_time | DATETIME | ON UPDATE CURRENT_TIMESTAMP | 更新时间 |

**约束与索引：**
- `uk_city_month` — 唯一约束（city, report_month），防止重复上报
- `idx_city` — 地市筛选
- `idx_report_month` — 月份筛选

### 6.2 培训记录明细表 `t_training_record`

| 字段 | 类型 | 约束 | 说明 |
|------|------|------|------|
| id | BIGINT | PK, AUTO_INCREMENT | 主键 |
| report_id | BIGINT | NOT NULL | 关联上报记录 ID |
| training_time | DATETIME | NULL | 培训时间 |
| organizer | VARCHAR(50) | NULL | 组织人员 |
| training_subject | VARCHAR(200) | NULL | 培训主体 |
| coverage_count | INT | NULL | 覆盖人数 |
| training_content | TEXT | NULL | 培训内容 |
| screenshot | LONGBLOB | NULL | 培训截图（二进制存储） |
| screenshot_name | VARCHAR(100) | NULL | 图片文件名 |
| screenshot_type | VARCHAR(50) | NULL | 图片 MIME 类型 |
| create_time | DATETIME | DEFAULT CURRENT_TIMESTAMP | 创建时间 |

**索引：**
- `idx_report_id` — 关联查询

---

## 7. 测试策略

### 7.1 单元测试（后端 Service 层）

| 测试场景 | 输入 | 预期结果 |
|---------|------|---------|
| 分页查询-无条件 | current=1, size=10 | 返回全部数据，按创建时间降序 |
| 分页查询-按地市 | city="苏州" | 仅返回苏州数据 |
| 分页查询-按内容关联 | trainingContent="开门红" | 先查明细表获取 report_id，再返回对应主表记录 |
| 分页查询-内容无匹配 | trainingContent="不存在的关键词" | 直接返回空结果（total=0） |
| 新增-正常 | 完整合法数据 + 2 条记录 | 主表和明细表均入库，record_count=2，training_person_count 为覆盖人数之和 |
| 新增-地市月份重复 | city="苏州", reportMonth="2026-03"（已存在） | 抛出 BusinessException(400, "该地市当前培训月份已有上报记录") |
| 新增-无培训记录 | records=[] | 前端校验阻止提交；若绕过则服务端需补充校验 |
| 编辑-正常 | 修改培训记录 + 保留原有图片 | 主表更新，旧明细删除，新明细插入，原图被继承 |
| 编辑-更换图片 | hasScreenshot=true + 新 screenshotBase64 | 使用新上传图片覆盖 |
| 删除-正常 | id=1 | 主表和关联明细均删除 |
| 导出 | 筛选条件 | 生成 Excel 文件，数据与查询结果一致 |

### 7.2 集成测试（Controller + Service + DB）

| 场景 | 验证点 |
|------|--------|
| 端到端 CRUD | 请求 → 数据库 → 响应全链路 |
| 图片上传-压缩 | 4MB 图片上传后压缩至 ≤3MB，存储到 LONGBLOB |
| 图片异步加载 | /record/image/{id} 返回正确 Content-Type 和二进制流 |
| AI 识别-正常文本 | 粘贴 Excel 文本后正确解析为 JSON 数组 |
| AI 识别-空文本 | 返回错误提示"请输入要解析的文本" |
| 并发新增重复数据 | 无乐观锁，依赖数据库唯一约束抛出异常 |

### 7.3 前端 E2E 测试（关键路径）

| 场景 | 操作步骤 |
|------|---------|
| 新增完整流程 | 点击新增 → 填写主表 → 添加培训记录 → 上传截图 → 提交 → 列表刷新 → 数据正确 |
| 编辑保留图片 | 点击编辑 → 修改文字字段 → 不修改图片 → 提交 → 再次编辑 → 图片仍在 |
| 粘贴图片 | 点击截图单元格 → Ctrl+V 粘贴图片 → 显示文件名 → 提交 → 详情可查看 |
| AI 识别填充 | 点击 AI 识别 → 粘贴表格文本 → 识别 → 记录自动填充 → 地市自动识别 |
| 图片预览 | 点击详情 → 点击查看 → 图片加载 → 切换原始大小/适应屏幕 |
| 删除确认 | 点击删除 → 确认弹窗 → 删除成功 → 列表刷新 |

---

## 8. 已知限制与风险

| 限制/风险 | 影响 | 缓解措施 |
|----------|------|---------|
| 编辑全量替换明细 | 频繁编辑导致 ID 频繁变化，但业务场景编辑频率低 | 采用简单替换策略，满足当前需求 |
| 图片存储在数据库 | 大量/大尺寸图片可能导致表膨胀，影响备份 | 单条记录截图数量有限（通常 ≤10 张），且已做 3MB 压缩限制 |
| MySQL max_allowed_packet | 大图片批量导入可能触发 | 前端压缩至 3MB；init.sql 中已提供修复建议（64MB） |
| 无乐观锁 | 并发编辑同一记录可能覆盖 | 当前业务并发极低，依赖数据库唯一约束兜底 |
| AI 识别准确率 | 非结构化文本可能解析错误 | 提示用户核对识别结果后再提交；提供手动编辑能力 |
| 导出仅含主表 | 无法满足明细级导出需求 | 未来可扩展导出逻辑，关联明细表生成多 Sheet Excel |
| 无操作日志 | 无法审计谁何时修改了数据 | 当前为内网系统，风险可控；未来可扩展 t_training_log |

---

## 9. 依赖关系

### 上游依赖（本 Story 依赖的）
- 数据库 `t_training_report` 和 `t_training_record` 表已初始化
- MyBatis-Plus 分页插件已配置
- EasyExcel 依赖已引入
- 大模型配置（t_model_config）和智能体配置（t_agent_config）已初始化，尤其是 `training_parser` 智能体
- AI 服务（AiServiceImpl、LlmClientService）已可用

### 下游依赖（依赖本 Story 的）
- 月度看板模块：通过 `t_training_report` 统计各地市培训覆盖人次
- 数据导出：可能依赖本模块的 Excel 导出能力

---

## 10. 完成定义（Definition of Done）

- [ ] 所有 AC（AC-1 至 AC-8）通过手动验证
- [ ] 分页查询响应时间 < 200ms（1000 条主表数据）
- [ ] 图片上传（含压缩）和预览功能在 Chrome/Edge 浏览器验证通过
- [ ] AI 识别功能在粘贴典型 Excel 文本时准确率 ≥ 80%
- [ ] 编辑时保留原有图片功能验证通过
- [ ] 地市+月份重复校验生效，给出友好错误提示
- [ ] 代码符合 AGENTS.md 中的后端规范（分层、Result 包装、异常处理、@Transactional）
- [ ] 前端布局符合 `docs/frontend-layout-guidelines.md`
- [ ] 数据库变更已同步到 `yxtyg-admin/src/main/resources/db/init.sql`
