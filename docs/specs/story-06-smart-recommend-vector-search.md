# Story 06: 智能推荐与向量检索 — 功能规格说明书（Spec）

> **遵循 Superpowers 工作流标准编写**
>
> 状态：已实现 ✅ | 最后更新：2026-05-22 | 负责人：AI 辅助编写

---

## 1. 用户故事

**作为** 工单处理人员，
**我想要** 输入新工单内容后获得智能处理人推荐和相似工单参考，
**以便** 快速找到最合适的处理人，借鉴历史相似工单的处理经验。

**作为** 系统管理员，
**我想要** 通过向量语义搜索查找与当前工单内容相似的历史工单，
**以便** 了解历史处理方案，提升问题解决效率。

**业务价值：**
- 基于历史工单向量库实现语义级相似度匹配
- 大模型智能推荐可减少人工判断成本
- 向量检索支持超越关键词匹配的语义理解

---

## 2. 验收标准（Acceptance Criteria）

### AC-1: 智能推荐处理人
```gherkin
Given 系统中已存在向量化工单数据
When 用户在智能推荐页面粘贴工单内容并点击"智能推荐"
Then 系统返回：
  1. 推荐理由文本
  2. 1-3 个推荐处理人（含姓名、置信度、推荐理由、历史工单数）
  3. TopK 相似工单列表（含工单号、处理人、地市、相似度）
And 推荐结果按置信度降序排列
And 相似工单按相似度降序排列
```

**推荐逻辑：**
1. 将输入内容 Embedding 向量化
2. 从向量库中检索 TopK 相似工单
3. 调用大模型生成推荐结果（需配置默认模型）
4. 若模型调用失败或无配置，使用规则兜底（按处理人出现频次和相似度排序）

### AC-2: 向量语义搜索
```gherkin
Given 系统中已存在向量化工单数据
When 用户在向量搜索页面粘贴工单内容并点击"向量搜索"
Then 返回 Top10 相似工单列表
And 每条记录包含：工单号、处理人、地市、状态、内容摘要、解决方案摘要、相似度分数
And 结果按相似度降序排列
```

### AC-3: 向量统计与同步
```gherkin
Given 管理员访问向量搜索页面
Then 页面顶部展示统计信息：
  - 已向量化工单数
  - 可向量化工单数
  - 工单总数
  - 最近同步时间
When 点击"增量同步"按钮
Then 系统执行增量同步：
  - 新增：将新增的可向量化工单加入向量库
  - 更新：内容变更的工单重新向量化
  - 删除：已不存在的工单从向量库移除
  - 返回同步结果统计（新增/更新/跳过/删除数量）
```

### AC-4: 空内容校验
```gherkin
Given 用户未输入内容或仅输入空白字符
When 点击"智能推荐"或"向量搜索"
Then 前端阻止提交并提示"请输入内容"
And 后端校验返回 400 "工单内容不能为空"
```

---

## 3. 功能范围边界

### 3.1 在范围内（In Scope）
- ✅ 智能推荐处理人（模型推荐 + 规则兜底）
- ✅ 向量语义搜索（Top10 相似工单）
- ✅ 向量库统计信息展示
- ✅ 向量库增量同步
- ✅ 空内容校验

### 3.2 不在范围内（Out of Scope）
- ❌ 向量库全量重建（当前仅支持增量同步）
- ❌ 推荐结果的人工反馈与模型微调
- ❌ 相似工单的详情跳转（仅展示摘要）
- ❌ 向量库的多租户隔离

---

## 4. 技术方案

### 4.1 架构概览

```
前端 (Vue 2)                          后端 (Spring Boot 2.7)
├─ SmartRecommend.vue  ────────────► ├─ VectorController
│   ├─ 工单内容输入                   │   ├─ POST /vector/recommend
│   ├─ 推荐结果展示                   │   ├─ POST /vector/match
│   └─ 相似工单表格                   │   ├─ GET /vector/stats
│                                     │   └─ POST /vector/sync
├─ VectorSearch.vue  ──────────────► │
│   ├─ 统计信息卡片                   ├─ RecommendServiceImpl
│   ├─ 工单内容输入                   │   ├─ recommend()
│   └─ 相似工单表格                   │   ├─ buildFallbackResult()
│                                     │   ├─ callModel()
│   API: /api/vector/*                │   └─ parseRecommendResult()
└─ 路由: /smart-recommend             │
         /vector-search               ├─ VectorStoreServiceImpl
                                      │   ├─ match() — 向量化+搜索
                                      │   ├─ searchByEmbedding()
                                      │   ├─ stats()
                                      │   └─ syncIncremental()
                                      │
                                      ├─ EmbeddingService
                                      │   └─ embed() — 调用 Ollama
                                      │
                                      └─ LlmClientService
                                          └─ chat() — 调用大模型
```

### 4.2 关键技术决策

| 决策 | 选型 | 理由 |
|------|------|------|
| 向量存储 | 本地 JSON 文件 (`data/vectors/vector-store.json`) | 简单直接，无需外部向量数据库 |
| Embedding 模型 | Ollama qwen3-embedding:0.6b | 本地部署，中文效果较好 |
| 相似度算法 | 余弦相似度 | 经典且效果稳定 |
| 推荐策略 | 大模型推荐 + 规则兜底 | 大模型效果优但依赖外部服务；兜底保证可用性 |
| 文件锁 | ReentrantReadWriteLock | 支持并发读写向量文件 |
| 向量文件更新 | 先写临时文件再原子移动 | 防止写文件过程中崩溃导致数据损坏 |

---

## 5. 接口契约

### 5.1 接口清单

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/api/vector/recommend` | 智能推荐处理人 |
| POST | `/api/vector/match` | 向量语义搜索 |
| GET | `/api/vector/stats` | 获取向量统计信息 |
| POST | `/api/vector/sync` | 增量同步向量库 |

### 5.2 请求/响应示例

**智能推荐：**
```http
POST /api/vector/recommend
Content-Type: application/json

{ "content": "用户反馈网络连接不稳定..." }
```
```json
{
  "code": 200,
  "data": {
    "reason": "根据历史相似工单分析，该类型问题主要由政企客户部处理",
    "recommendPersons": [
      {
        "name": "张三",
        "confidence": 0.92,
        "reason": "历史处理过5次相似工单",
        "ticketCount": 5
      }
    ],
    "similarTickets": [
      {
        "orderNo": "20260301001",
        "handlerName": "张三",
        "city": "苏州",
        "similarityScore": 0.92,
        "contentSummary": "网络连接问题...",
        "solutionSummary": "重启路由器解决"
      }
    ]
  }
}
```

**向量搜索：**
```http
POST /api/vector/match
Content-Type: application/json

{ "content": "网络连接不稳定..." }
```
```json
{
  "code": 200,
  "data": {
    "similarTickets": [
      {
        "orderNo": "20260301001",
        "handlerName": "张三",
        "city": "苏州",
        "similarityScore": 0.92,
        "contentSummary": "网络连接问题...",
        "solutionSummary": "重启路由器解决"
      }
    ]
  }
}
```

---

## 6. 数据模型

### 向量文件结构 (`data/vectors/vector-store.json`)

```json
{
  "lastSyncTime": "2026-05-22 10:00:00",
  "vectors": [
    {
      "orderNo": "20260301001",
      "contentHash": "md5_hash",
      "contentText": "工单内容文本",
      "handlerName": "张三",
      "solutionSummary": "解决方案摘要",
      "city": "苏州",
      "status": "已回复",
      "handleUnit": "政企客户部",
      "vector": [0.1, 0.2, ...],
      "createdAt": "2026-03-01 10:00:00",
      "updatedAt": "2026-03-01 10:00:00"
    }
  ]
}
```

---

## 7. 已知限制与风险

| 限制/风险 | 影响 | 缓解措施 |
|----------|------|---------|
| Ollama 不可达 | Embedding 和模型推荐不可用 | `RecommendServiceImpl` 有规则兜底；`VectorStoreServiceImpl` 优雅降级 |
| 向量库存储在本地 JSON | 大数据量时性能下降 | 当前工单量可控；未来可迁移到专用向量数据库 |
| 大模型推荐准确率 | 可能推荐不合适的处理人 | 兜底规则确保至少返回历史出现频次最高的处理人 |
| 无乐观锁 | 并发同步可能冲突 | 使用 `ReadWriteLock`；业务并发低 |

---

## 8. 完成定义（Definition of Done）

- [ ] 智能推荐页面能正常返回推荐结果（含模型推荐和兜底）
- [ ] 向量搜索页面能正常返回相似工单
- [ ] 增量同步功能正常，向量文件正确更新
- [ ] 统计信息展示正确
- [ ] 空内容校验生效
- [ ] 代码符合 AGENTS.md 规范
