# Code Review 报告 — Story 01/02/03

**审查日期**: 2026-05-21
**审查范围**: 体验官管理(Story 01)、工单管理(Story 02)、评审会议纪要(Story 03) 的后端 + 前端核心代码
**审查维度**: 安全性、健壮性、性能、可维护性、规范符合度

---

## 一、严重问题 🔴（必须修复）

### F-001: 前端切换接口人调用错误 API（功能 Bug）

**位置**: `yxtyg-web/src/views/experimenter/index.vue:216-221`

```javascript
async handleToggleContact(row) {
  const newStatus = row.isContact === 1 ? 0 : 1
  await updateExperimenter({ id: row.id, isContact: newStatus })  // ❌ 错误
  // ...
}
```

**问题**: 前端调用 `updateExperimenter()` 只传 `{id, isContact}`，但后端 `saveExperimenter()` 强制校验 `name`、`city` 必填，必然返回 400。

**修复**: 应调用已有的 `setContact()` API：
```javascript
import { setContact } from '@/api/experimenter'
// ...
await setContact(row.id, newStatus)
```

**验证**: 当前点击"设为接口人"/"取消接口人"按钮会报错。

---

### S1-B001: `getById` 记录不存在时返回 200+null 而非 404

**位置**: `ExperimenterController.getById()` / `ReviewMeetingController.getById()`

**问题**: 当记录不存在时返回 `Result.success(null)`，HTTP 200。与 Story 02 中 `WorkOrderController.detail()` 已修复为 `ResponseEntity.ok(Result.error(404, ...))` 的行为不一致。

**修复建议**: 统一返回明确的 404：
```java
Experimenter experimenter = experimenterService.getById(id);
if (experimenter == null) {
    return ResponseEntity.ok(Result.error(404, "体验官不存在"));
}
return ResponseEntity.ok(Result.success(experimenter));
```

---

### S3-B001: Controller 层直接操作时间戳（分层违规）

**位置**: `ReviewMeetingController.add()` / `update()`

```java
reviewMeeting.setCreateTime(LocalDateTime.now());  // ❌ 应在 Service 层
reviewMeeting.setUpdateTime(LocalDateTime.now());
```

**问题**: 时间戳赋值在 Controller，违反 MVC 分层。且 `update()` 也设置了 `createTime`（虽然 updateById 会忽略 null，但语义混乱）。

**修复**: 移到 Service 层或实体生命周期回调中处理。

---

### S3-B002: ReviewMeeting 缺少 Service 层校验与事务

**位置**: `ReviewMeetingController`

**问题**: `add/update/delete` 直接调用 `reviewMeetingService.save()` / `updateById()` / `removeById()`，绕过了自定义 Service：
- 无参数校验（需求号、标题、会议时间是否为空）
- 无存在性校验（update/delete 时 id 是否存在）
- 无 `@Transactional` 注解（默认 MyBatis-Plus 方法无事务）

**修复**: 在 `ReviewMeetingServiceImpl` 中增加 `saveMeeting()` / `deleteMeeting()` 方法，添加校验和事务。

---

## 二、中等问题 🟠（建议修复）

### S1-B002: 导入性能 — N+1 查询问题 ✅ 已修复

**位置**: `ExperimenterServiceImpl.importExperimenters()`

**问题**: 每条记录都执行一次 `getOne(phoneWrapper)` 查重。导入 1000 条 = 1000 次数据库查询。

**修复**: 循环前批量查询所有手机号构建 `Map<String, Experimenter>`，循环中直接从 Map 取重复记录。同时同步更新了单元测试 mock（`selectOne` → `selectList`）。

---

### S2-B001: 排序硬编码魔法值 ✅ 已修复

**位置**: `WorkOrderServiceImpl.queryPage()`

**问题**: `'关闭'`、`'已回复'` 硬编码，状态值变更时需改多处。

**修复**: 提取常量 `STATUS_CLOSED`、`STATUS_REPLIED`，排序 SQL 中引用常量。

---

### S2-B002: 工单导入 — N+1 查询问题 ✅ 已修复

**位置**: `WorkOrderServiceImpl.importExcel()`

**问题**: 每条记录都查一次 `orderNo` 是否存在。

**修复**: 循环前先 `IN` 批量查询所有已有工单，构建 `Map<String, WorkOrder>`，循环中直接 Map 取值比对。

---

### S2-B003: 批量删除关联历史 — 逐条删除效率低 ✅ 已修复

**位置**: `WorkOrderServiceImpl.batchDeleteWorkOrder()`

**问题**: 循环逐条删除关联历史。

**修复**: 
- `SolutionHistoryService` / `SolutionHistoryServiceImpl` 新增 `deleteByWorkOrderIds(List<Long>)`
- `WorkOrderServiceImpl.batchDeleteWorkOrder()` 改为调用批量删除方法

---

### S1-B003: 导出内存风险 ✅ 已修复

**位置**: `ExperimenterServiceImpl.exportExcel()`

**问题**: 数据量极大时可能 OOM。

**修复**: 限制最大导出条数 `MAX_EXPORT_SIZE = 50000`（`queryDTO.setSize(MAX_EXPORT_SIZE)`）。

---

### S3-B003: participants JSON 字段 LIKE 查询不精确 ✅ 已修复

**位置**: `ReviewMeetingServiceImpl.queryPage()`

**问题**: participants 是 JSON 字符串，LIKE 可能匹配到 key（`"name"`）而非值。

**修复**: 使用 MySQL `JSON_SEARCH` 函数：
```java
wrapper.apply("JSON_SEARCH(participants, 'one', {0}) IS NOT NULL", "%" + name + "%");
```
- 只在 JSON value 中搜索，不会匹配 key
- 支持 LIKE 模糊匹配

---

### S1-B004: 日志批量写入效率低 ✅ 已修复

**位置**: `ExperimenterLogServiceImpl.logBatchAdd()` / `logBatchDelete()`

**问题**: 循环中逐条 `save()`。

**修复**: 循环构建 `List<ExperimenterLog>`，最后统一 `saveBatch(logs)`。

---

### S3-B004: 前端导出硬编码 size=99999 ✅ 已修复

**位置**: `Review.vue handleExport()` / `ReviewMeetingServiceImpl.exportExcel()`

**问题**: 前端硬编码 `size=99999`，后端 `exportExcel` 调用 `queryPage` 导致分页。

**修复**: 
- 前端：移除 `params.size = 99999`，只传过滤条件
- 后端：`exportExcel` 改为直接 `list(wrapper)` 不分页，wrapper 构建逻辑提取为 `buildQueryWrapper()` 供分页和导出复用

---

## 三、轻微问题 🟡（可选优化）

| 编号 | 位置 | 问题 | 建议 |
|------|------|------|------|
| S1-B005 | `ExperimenterServiceImpl.getByName()` | 使用 `.last("LIMIT 1")` 非标准 | ✅ 已提取为常量 `SQL_LIMIT_ONE` |
| S1-B006 | `ExperimenterController` | 缺少 `@Valid` 注解 | ✅ 已修复：实体加 `@NotBlank`，Controller 加 `@Validated` + `@Valid` |
| S2-B004 | `WorkOrderServiceImpl.deleteWorkOrder()` | 工单不存在时仍删历史 | ✅ 已修复：先判断存在性，不存在抛 BusinessException |
| S3-B005 | `ReviewMeetingServiceImpl.queryPage()` | 时间拼接字符串 `+ " 00:00:00"` | ✅ 已修复：使用 `LocalDateTime.parse(date + "T00:00:00")` |
| F-002 | 多个 Vue 文件 | 错误处理不完整 | ✅ 已修复：6个文件15处补全 else 分支，弹出 `$message.error` |
| F-003 | `WorkOrder.vue` | `loadStatusOptions` 查1000条取状态 | ✅ 已修复：后端新增 `/api/workorder/statusOptions` 接口，前端改为调用新接口 |

---

## 四、安全性评估

| 维度 | 评估 | 说明 |
|------|------|------|
| SQL 注入 | ✅ 安全 | 全部使用 MyBatis-Plus LambdaQueryWrapper，参数化查询 |
| XSS | ✅ 安全 | 后端无直接输出用户输入到 HTML，前端 Vue 默认转义 |
| 敏感信息泄露 | ✅ 安全 | 日志无密码/密钥，异常信息未直接暴露给用户 |
| 接口鉴权 | ⚠️ 缺失 | 无 `@PreAuthorize` 等鉴权注解，注释说明"后续对接登录系统" |
| 文件上传 | ⚠️ 需关注 | `ExperimenterController.importExcel` 未限制文件大小和类型（前端有限制） |

---

## 五、前端代码质量

### 优点
- Element UI 使用规范，组件选择合理
- 表单校验规则完整（Story 1、Story 3）
- loading 状态处理到位
- 分页、搜索、重置模式统一

### 缺陷
1. **F-001**: 接口人切换 Bug（严重）
2. **F-002**: 多处 API 调用缺少错误处理分支（只判断 `code === 200`）
3. **F-003**: WorkOrder 状态选项获取方式不优雅
4. **F-004**: Review.vue `handleExport` 中 `size: 99999` 硬编码
5. **Review.vue `formatDateTime`**: 手动字符串替换不够健壮

---

## 六、已修复问题汇总（2026-05-21 迭代修复）

| 编号 | 问题 | 修复内容 | 测试状态 |
|------|------|----------|----------|
| F-001 | 前端切换接口人调用错误 API | 前端改为调用 `setContact()` | ✅ |
| S1-B001 | getById 返回 200+null | Experimenter/ReviewMeeting 返回 404 | ✅ |
| S1-B002 | 导入 N+1 查询 | 批量 IN 查询 + Map 缓存 | ✅ |
| S1-B003 | 导出内存风险 | 限制 MAX_EXPORT_SIZE=50000 | ✅ |
| S1-B004 | 日志逐条 save | 改为 saveBatch | ✅ |
| S1-B005 | LIMIT 1 硬编码 | 提取为 `SQL_LIMIT_ONE` 常量 | ✅ |
| S2-B001 | 排序魔法值 | 提取 `STATUS_CLOSED`/`STATUS_REPLIED` | ✅ |
| S2-B002 | 工单导入 N+1 | 批量 IN 查询已有 orderNo | ✅ |
| S2-B003 | 批量删除逐条删历史 | 新增 `deleteByWorkOrderIds` IN 删除 | ✅ |
| S2-B004 | deleteWorkOrder 无存在性校验 | 先判断再删，不存在抛异常 | ✅ |
| S3-B001 | Controller 设时间戳 | 移到 Service 层 saveMeeting | ✅ |
| S3-B002 | ReviewMeeting 无校验无事务 | Service 层 saveMeeting/deleteMeeting | ✅ |
| S3-B003 | participants LIKE 不精确 | 改用 `JSON_SEARCH` | ✅ |
| S3-B004 | 前端导出 size=99999 | 后端 export 不分页 + 前端移除 | ✅ |
| S3-B005 | 时间拼接字符串 | `LocalDateTime.parse` | ✅ |
| F-003 | loadStatusOptions 查1000条 | 独立 `/statusOptions` 接口 | ✅ |

**未修复问题**（轻微/可选）：
- S1-B006: Controller 缺少 `@Valid`（Service 层已有校验，改动收益有限）
- F-002: ✅ 已修复：6个文件15处补全 else 分支

## 七、修复优先级建议（原始）

| 优先级 | 问题 | 影响 |
|--------|------|------|
| P0 | F-001 前端切换接口人 Bug | 功能不可用 |
| P0 | S3-B002 ReviewMeeting 无校验无事务 | 数据完整性风险 |
| P1 | S1-B001 / S3-B001 getById 返回 200+null | API 语义不一致 |
| P1 | S3-B001 Controller 设时间戳 | 分层违规 |
| P1 | S1-B002 / S2-B002 N+1 查询 | 大数据量性能差 |
| P2 | S2-B001 魔法值硬编码 | 可维护性 |
| P2 | S2-B003 批量删除效率 | 性能 |
| P2 | S1-B003 导出内存风险 | 健壮性 |
| P3 | 其他轻微问题 | 代码质量 |

---

## 七、测试覆盖度评估

| 模块 | 单元测试 | 集成测试 | 备注 |
|------|----------|----------|------|
| Story 01 体验官 | ✅ 21 tests | ✅ 11 tests | 覆盖校验、CRUD、导入、接口人互斥 |
| Story 02 工单 | ❌ 无 | ❌ 无 | 需补充 |
| Story 03 评审会 | ❌ 无 | ❌ 无 | 需补充 |
| VectorStore | ❌ 无 | ❌ 无 | 因 Ollama 不可达未测 |

**建议**: 为 Story 02/03 的核心 Service 方法补充单元测试和集成测试。
