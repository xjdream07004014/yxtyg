# Story 05 月度看板 — 验收报告

**日期**: 2026-05-22
**执行人**: AI Agent
**范围**: Dashboard 看板功能验收
**状态**: 核心功能通过，1 项业务逻辑偏差需确认

---

## 一、验收结果汇总

| AC | 验收项 | 状态 | 说明 |
|----|--------|------|------|
| AC-1 | 看板概览数据加载 | ✅ | `/api/dashboard/overview` 返回正确的三层数据结构 |
| AC-2 | 月份切换 | ✅ | `?month=202603` 参数有效，返回对应月份数据 |
| AC-3 | 需求提单统计 | ✅ | 按 order_no 前6位匹配月份，按地市分组计数 |
| AC-4 | 评审参与统计 | ✅ | 按 meeting_time 月份匹配，JSON 解析 participants 统计 |
| AC-5 | 培训上报统计 | ⚠️ | 统计逻辑需确认（见下方问题 #1） |
| AC-6 | 排行榜展示 | ✅ | 按数量降序，标注达标/未达标 |

---

## 二、测试覆盖

| 类型 | 数量 | 状态 |
|------|------|------|
| 集成测试 | 7 tests | ✅ 全部通过 |

### 集成测试清单

1. `getOverview_defaultMonth_returnsData` — 默认月份返回完整数据结构
2. `getOverview_specificMonth_returnsCorrectData` — 指定月份数据正确
3. `getOverview_noDataMonth_allZero` — 无数据月份所有 count=0
4. `getOverview_demandStandardIs6` — 需求提单达标标准=6
5. `getOverview_reviewStandardIs2` — 评审参与达标标准=2
6. `getOverview_trainingStandardIs8` — 培训上报达标标准=8
7. `getOverview_rankingIsSortedDesc` — 排行榜按数量降序排列

---

## 三、Code Review 发现

### 问题 #1: 培训统计口径与 Spec 不一致 ⚠️

**位置**: `DashboardMapper.xml` + `DashboardServiceImpl`

**现状**:
- Mapper 统计: `SUM(record_count)`（培训次数）
- Service 达标标准: `TRAINING_STANDARD = 8`

**Story 04 Spec 要求**:
- "达标标准：≥50 人次/月"
- "统计各地市每月培训覆盖人次"

**偏差分析**:
- `record_count` = 培训次数（如一个月开了 3 场培训）
- `training_person_count` = 覆盖人次（3 场培训共覆盖 150 人次）
- 如果业务要求的是"人次"，应统计 `SUM(training_person_count)`，达标标准应为 50

**建议修复**:
```sql
-- 当前
SELECT city, SUM(record_count) as count FROM t_training_report ...

-- 建议（若业务要求人次）
SELECT city, SUM(training_person_count) as count FROM t_training_report ...
```

```java
// 当前
private static final int TRAINING_STANDARD = 8;

// 建议（若业务要求人次）
private static final int TRAINING_STANDARD = 50;
```

**待确认**: 请业务方确认培训上报看板统计的是"培训次数"还是"覆盖人次"。

---

### 问题 #2: ReviewMeeting 查询绕过 Service 层 ⚠️

**位置**: `DashboardServiceImpl.buildReviewStatistics()`

```java
List<ReviewMeeting> meetings = reviewMeetingMapper.selectList(
    new LambdaQueryWrapper<ReviewMeeting>()...  // 直接 new
);
```

**问题**: 直接调用 Mapper 绕过 Service 层，违反分层规范。

**建议**: 通过 `ReviewMeetingService` 调用查询。

---

### 问题 #3: 缺少 `@Transactional` 只读注解

**位置**: `DashboardServiceImpl.getOverview()`

**建议**: 纯查询方法可添加 `@Transactional(readOnly = true)` 优化性能。

---

## 四、完成定义检查

- [x] 看板页面能正确加载三大指标数据
- [x] 月份切换功能正常
- [x] 达标/未达标判定逻辑正确
- [x] 排行榜按数量降序排列
- [ ] 培训统计口径确认（问题 #1）

---

## 五、下一步建议

1. **P0**: 确认培训上报统计口径（次数 vs 人次）
2. **P1**: 修复 ReviewMeeting 查询分层问题
3. **P2**: 添加 `@Transactional(readOnly = true)`
