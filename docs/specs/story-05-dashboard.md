# Story 05: 月度看板 — 功能规格说明书（Spec）

> **遵循 Superpowers 工作流标准编写**
>
> 状态：已实现 ✅ | 最后更新：2026-05-22 | 负责人：AI 辅助编写

---

## 1. 用户故事

**作为** 系统管理员，
**我想要** 查看各地市在需求提单、评审参与、培训上报三个维度的月度达标统计，
**以便** 快速识别未达标地市，推动一线体验官业务指标的达成。

**业务价值：**
- 看板是管理层监控业务指标的核心入口
- 三大指标分别对应 Story 02（工单）、Story 03（评审会）、Story 04（转培上报）的产出数据
- 达标标准：需求提单 ≥6 次/月、评审参与 ≥2 次/月、培训上报 ≥8 次/月

---

## 2. 验收标准（Acceptance Criteria）

### AC-1: 看板概览数据加载
```gherkin
Given 系统中已有工单、评审会、转培上报数据
When 管理员访问月度看板页面
Then 默认展示当前月份的数据
And 展示三个维度的统计卡片：需求提单、评审参与、培训上报
And 每个卡片包含：达标标准、达标率、未达标地市列表
```

### AC-2: 月份切换
```gherkin
Given 管理员在看板页面
When 选择其他月份（如 2026-03）
Then 看板数据按所选月份重新计算
And 三大指标均基于该月份过滤统计
```

### AC-3: 需求提单统计
```gherkin
Given 系统中存在工单数据
Then 统计规则：按工单编号前6位匹配月份（如 202603）
And 按地市分组计数
And 达标标准：≥6 次/月
And 展示未达标地市标签
And 展示排行榜（按数量降序）
```

### AC-4: 评审参与统计
```gherkin
Given 系统中存在评审会议纪要数据
Then 统计规则：按会议时间所在月份匹配
And 解析与会人员 JSON，按地市统计参与次数
And 达标标准：≥2 次/月
And 展示未达标地市标签和排行榜
```

### AC-5: 培训上报统计
```gherkin
Given 系统中存在转培上报数据
Then 统计规则：按 report_month 精确匹配
And 按地市汇总 record_count（培训次数）
And 达标标准：≥8 次/月
And 展示未达标地市标签和排行榜
```

### AC-6: 排行榜展示
```gherkin
Given 看板数据加载完成
Then 每个维度展示 13 个地市的排行榜
And 排行榜按数量降序排列
And 每条记录标注"达标"/"未达标"标签
And 显示均值
```

---

## 3. 功能范围边界

### 3.1 在范围内（In Scope）
- ✅ 三大维度月度统计（需求提单、评审参与、培训上报）
- ✅ 月份选择器切换
- ✅ 达标/未达标判定
- ✅ 排行榜（按数量降序）
- ✅ 未达标地市高亮展示
- ✅ ECharts 饼图可视化

### 3.2 不在范围内（Out of Scope）
- ❌ 实时数据刷新（需手动切换月份或刷新页面）
- ❌ 历史趋势对比（仅展示单月数据）
- ❌ 数据钻取（点击地市无法下钻到明细列表）
- ❌ 数据导出（看板页面无导出按钮）

---

## 4. 技术方案

### 4.1 架构概览

```
前端 (Vue 2)                          后端 (Spring Boot 2.7)
├─ Dashboard.vue  ─────────────────► ├─ DashboardController
│   ├─ 月份选择器                     │   └─ /api/dashboard/overview?month=202603
│   ├─ 统计卡片（3个）                │
│   ├─ 排行榜表格（3个）              ├─ DashboardServiceImpl
│   └─ ECharts 饼图                   │   ├─ buildDemandStatistics
│                                     │   ├─ buildReviewStatistics
│   API: /api/dashboard/overview      │   ├─ buildTrainingStatistics
│                                     │   └─ buildItemStatistics
└─ 路由: /dashboard                   │
                                      ├─ DashboardMapper
                                      │   ├─ countDemandByCity
                                      │   ├─ countTrainingByCity
                                      │   └─ getAllCities
                                      │
                                      └─ ReviewMeetingMapper (评审参与统计)
```

### 4.2 关键技术决策

| 决策 | 选型 | 理由 |
|------|------|------|
| 数据来源 | 直接从 Story 02/03/04 的数据表统计 | 避免冗余数据，实时计算 |
| 地市列表 | 从 t_experimenter 表获取 DISTINCT city | 统一地市枚举源 |
| 月份格式 | yyyyMM（工单）/ yyyy-MM（评审会、转培） | 兼容不同表的存储格式 |
| 评审参与解析 | ObjectMapper 解析 JSON | 支持对象数组和字符串数组两种格式 |
| 前端图表 | ECharts 饼图 | 直观展示达标/未达标比例 |

---

## 5. 接口契约

### 5.1 接口清单

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/dashboard/overview` | 获取看板概览数据 |

### 5.2 请求/响应示例

**请求：**
```http
GET /api/dashboard/overview?month=202603
```

**响应：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "month": "202603",
    "statistics": {
      "demand": {
        "standard": 6,
        "reachedCount": 5,
        "totalCount": 13,
        "unreachedCities": [
          { "city": "宿迁", "count": 2, "reached": false }
        ],
        "ranking": [
          { "city": "苏州", "count": 15, "reached": true },
          { "city": "南京", "count": 12, "reached": true }
        ]
      },
      "review": {
        "standard": 2,
        "reachedCount": 8,
        "totalCount": 13,
        "unreachedCities": [...],
        "ranking": [...]
      },
      "training": {
        "standard": 8,
        "reachedCount": 3,
        "totalCount": 13,
        "unreachedCities": [...],
        "ranking": [...]
      }
    }
  }
}
```

---

## 6. 数据模型

看板无独立数据表，数据来源于：
- `t_work_order` — 需求提单统计
- `t_review_meeting` — 评审参与统计
- `t_training_report` — 培训上报统计
- `t_experimenter` — 地市列表枚举

---

## 7. 测试策略

### 7.1 集成测试

| 场景 | 输入 | 预期结果 |
|------|------|---------|
| 默认月份 | month=null | 返回当前月份数据，不抛异常 |
| 指定月份 | month=202603 | 返回该月份统计数据 |
| 无数据月份 | month=202001 | 所有地市 count=0，reached=false |
| 评审JSON解析 | participants=[{"city":"南京"}] | 正确提取地市并统计 |
| 评审JSON解析失败 | participants=非法JSON | 不抛异常，该会议不参与统计 |

---

## 8. 完成定义（Definition of Done）

- [ ] 看板页面能正确加载三大指标数据
- [ ] 月份切换功能正常
- [ ] 达标/未达标判定逻辑正确
- [ ] 排行榜按数量降序排列
- [ ] 代码符合 AGENTS.md 规范
