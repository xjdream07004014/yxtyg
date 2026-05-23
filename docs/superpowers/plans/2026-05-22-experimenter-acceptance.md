# 体验官管理验收验证计划

> **面向 AI 代理的工作者：** 使用 superpowers:executing-plans 逐任务实现此计划。步骤使用复选框（`- [ ]`）语法来跟踪进度。

**目标：** 对 Story 01（体验官管理）进行完整的验收验证，包括手动 AC 验证、单元测试补充、缺陷修复。

**架构：** 基于已有的前后端代码（Spring Boot + Vue 2），通过 API 测试验证后端行为，补充 Service 层单元测试。

**技术栈：** Spring Boot 2.7, MyBatis-Plus, JUnit 5, Mockito, MySQL 8.x

---

## 任务清单

### 任务 1：启动服务并验证环境

**文件：**
- 执行：环境管理脚本
- 验证：后端日志、数据库连接

- [ ] **步骤 1：启动 MySQL**
  ```bash
  cd /c/Users/18252/yxtyg-project
  bash env-manage.sh status
  # 如未启动，执行：bash env-manage.sh start
  ```
  预期：MySQL 运行中，端口 3306

- [ ] **步骤 2：启动后端服务**
  ```bash
  cd /c/Users/18252/yxtyg-project/yxtyg-admin
  mvn spring-boot:run -DskipTests &
  ```
  预期：服务启动成功，监听 10010 端口，无报错日志

- [ ] **步骤 3：验证数据库初始化**
  ```bash
  /c/Users/18252/mysql/bin/mysql -u root -p123456 -e "USE yxtyg_db; SHOW TABLES LIKE 't_experimenter%';"
  ```
  预期：返回 `t_experimenter` 和 `t_experimenter_log` 两张表

---

### 任务 2：手动 API 验收（AC-1 ~ AC-10）

**文件：**
- 验证：ExperimenterController 所有端点

- [ ] **步骤 1：AC-1 分页查询**
  ```bash
  curl -s "http://localhost:10010/api/experimenter/list?current=1&size=10" | python3 -m json.tool 2>/dev/null | head -30
  ```
  预期：返回 code=200，data.records 为数组，data.total 为数字

- [ ] **步骤 2：AC-1 筛选条件验证**
  ```bash
  # 按地市筛选
  curl -s "http://localhost:10010/api/experimenter/list?city=苏州&current=1&size=10" | python3 -c "import sys,json; d=json.load(sys.stdin); print('records:', len(d['data']['records']))"
  # 按姓名模糊筛选
  curl -s "http://localhost:10010/api/experimenter/list?name=张&current=1&size=10" | python3 -c "import sys,json; d=json.load(sys.stdin); print('records:', len(d['data']['records']))"
  # 按接口人筛选
  curl -s "http://localhost:10010/api/experimenter/list?isContact=1&current=1&size=10" | python3 -c "import sys,json; d=json.load(sys.stdin); print('records:', len(d['data']['records']))"
  ```
  预期：各条件均能正确过滤数据

- [ ] **步骤 3：AC-2 新增体验官（成功场景）**
  ```bash
  curl -s -X POST "http://localhost:10010/api/experimenter/add" \
    -H "Content-Type: application/json" \
    -H "X-User-Name: test_admin" \
    -d '{"city":"南京","name":"测试张三","phone":"13800138001","email":"test@example.com","role":"测试角色","remark":"测试备注","isContact":0}' | python3 -m json.tool
  ```
  预期：code=200，数据库中出现该记录，操作日志表有"新增"记录

- [ ] **步骤 4：AC-2 新增体验官（校验失败场景）**
  ```bash
  # 姓名为空
  curl -s -X POST "http://localhost:10010/api/experimenter/add" -H "Content-Type: application/json" -d '{"city":"南京","name":""}' | python3 -c "import sys,json; d=json.load(sys.stdin); print('code:', d['code'], 'msg:', d.get('message',''))"
  # 姓名非中文
  curl -s -X POST "http://localhost:10010/api/experimenter/add" -H "Content-Type: application/json" -d '{"city":"南京","name":"abc"}' | python3 -c "import sys,json; d=json.load(sys.stdin); print('code:', d['code'], 'msg:', d.get('message',''))"
  # 电话格式错误
  curl -s -X POST "http://localhost:10010/api/experimenter/add" -H "Content-Type: application/json" -d '{"city":"南京","name":"测试","phone":"123"}' | python3 -c "import sys,json; d=json.load(sys.stdin); print('code:', d['code'], 'msg:', d.get('message',''))"
  ```
  预期：均返回非 200 code 或错误信息

- [ ] **步骤 5：AC-2 手机号判重验证**
  ```bash
  # 使用步骤 3 中创建的手机号再次新增
  curl -s -X POST "http://localhost:10010/api/experimenter/add" \
    -H "Content-Type: application/json" \
    -d '{"city":"苏州","name":"测试李四","phone":"13800138001"}' | python3 -c "import sys,json; d=json.load(sys.stdin); print('code:', d['code'], 'msg:', d.get('message',''))"
  ```
  预期：返回错误，提示手机号已存在

- [ ] **步骤 6：AC-3 编辑体验官**
  ```bash
  # 先查询一个 ID
  curl -s "http://localhost:10010/api/experimenter/list?current=1&size=1" | python3 -c "import sys,json; d=json.load(sys.stdin); print('id:', d['data']['records'][0]['id'])"
  # 用获取到的 ID 编辑（示例 ID=1，实际替换）
  curl -s -X PUT "http://localhost:10010/api/experimenter/update" \
    -H "Content-Type: application/json" \
    -H "X-User-Name: test_admin" \
    -d '{"id":1,"city":"南京","name":"测试修改","phone":"13800138002","email":"","role":"","remark":"","isContact":0}' | python3 -m json.tool
  ```
  预期：code=200，数据库记录已更新，操作日志表有"编辑"记录

- [ ] **步骤 7：AC-4 / AC-5 删除与批量删除**
  ```bash
  # 单条删除（先创建一条测试数据）
  curl -s -X POST "http://localhost:10010/api/experimenter/add" -H "Content-Type: application/json" -d '{"city":"南京","name":"待删除","phone":"13800138003"}'
  # 获取 ID 并删除
  # curl -s -X DELETE "http://localhost:10010/api/experimenter/delete/{id}"
  # 批量删除
  # curl -s -X DELETE "http://localhost:10010/api/experimenter/batchDelete" -H "Content-Type: application/json" -d '[id1,id2]'
  ```
  预期：删除成功，日志表有对应记录

- [ ] **步骤 8：AC-6 接口人标记（含互斥验证）**
  ```bash
  # 为同一地市创建两个体验官
  # 设置第一个为接口人
  curl -s -X PUT "http://localhost:10010/api/experimenter/setContact/1?isContact=1"
  # 设置第二个为接口人
  curl -s -X PUT "http://localhost:10010/api/experimenter/setContact/2?isContact=1"
  # 验证：第一个的 isContact 是否自动变为 0
  curl -s "http://localhost:10010/api/experimenter/1" | python3 -c "import sys,json; d=json.load(sys.stdin); print('isContact:', d['data']['isContact'])"
  ```
  预期：第二个设为接口人后，第一个自动变为非接口人

- [ ] **步骤 9：AC-7 导入模板下载**
  ```bash
  curl -s -o /tmp/template.xlsx "http://localhost:10010/api/experimenter/template"
  file /tmp/template.xlsx
  ```
  预期：文件为有效 Excel，包含标题行

- [ ] **步骤 10：AC-7 批量导入（成功场景）**
  ```bash
  # 创建测试 Excel 文件（使用 Python）
  # 上传并验证
  curl -s -X POST "http://localhost:10010/api/experimenter/import" \
    -F "file=@/tmp/test_import.xlsx" | python3 -m json.tool
  ```
  预期：返回成功条数和失败条数

- [ ] **步骤 11：AC-8 Excel 导出**
  ```bash
  curl -s -o /tmp/export.xlsx "http://localhost:10010/api/experimenter/export?current=1&size=99999"
  file /tmp/export.xlsx
  ```
  预期：文件为有效 Excel，数据与查询结果一致

- [ ] **步骤 12：AC-9 操作日志审计**
  ```bash
  /c/Users/18252/mysql/bin/mysql -u root -p123456 -e "SELECT operation_type, operator, detail FROM yxtyg_db.t_experimenter_log ORDER BY id DESC LIMIT 5"
  ```
  预期：能看到新增、编辑、删除、批量删除等操作记录

- [ ] **步骤 13：AC-10 前端复制功能**
  通过浏览器手动验证（无法通过 curl 验证）
  预期：悬停/点击邮箱/角色/备注字段，弹出复制成功提示

---

### 任务 3：补充单元测试

**文件：**
- 创建：`yxtyg-admin/src/test/java/com/jscm/yxtyg/service/impl/ExperimenterServiceImplTest.java`

- [ ] **步骤 1：创建测试类骨架**
  使用 `@SpringBootTest` + `@Transactional` 回滚策略，或纯 Mockito 方式。
  参考现有代码风格，若项目无测试示例，采用 Mockito + JUnit 5。

- [ ] **步骤 2：编写 queryPage 测试**
  - 测试无条件分页：验证返回 PageResult，排序正确
  - 测试按地市筛选：验证只返回该地市数据
  - 测试按姓名模糊筛选：验证 LIKE 匹配

- [ ] **步骤 3：编写 saveExperimenter 测试**
  - 新增成功：数据入库，日志生成
  - 新增失败-姓名非中文：抛出 BusinessException
  - 新增失败-电话格式错误：抛出 BusinessException
  - 新增失败-电话重复：抛出 BusinessException

- [ ] **步骤 4：编写 setContact 测试**
  - 设置接口人成功
  - 验证互斥：设置 A 后设置 B，A 自动被取消

- [ ] **步骤 5：运行测试**
  ```bash
  cd /c/Users/18252/yxtyg-project/yxtyg-admin
  mvn test -Dtest=ExperimenterServiceImplTest
  ```
  预期：所有测试通过

---

### 任务 4：缺陷记录与修复

- [ ] **步骤 1：汇总发现的问题**
  记录每个问题：现象、根因、影响、修复方案

- [ ] **步骤 2：修复高优先级缺陷**
  定义高优先级：导致数据错误、功能不可用、安全风险

- [ ] **步骤 3：验证修复**
  重跑对应测试或 API 调用，确认问题已解决

---

### 任务 5：完成验收报告

- [ ] **步骤 1：编写验收报告**
  保存到：`docs/superpowers/plans/2026-05-22-experimenter-acceptance-report.md`
  包含：AC 验证结果、测试覆盖率、缺陷清单、修复状态

- [ ] **步骤 2：更新 Spec 状态**
  将 `docs/specs/story-01-experimenter-management.md` 的 DoD 勾选状态更新
