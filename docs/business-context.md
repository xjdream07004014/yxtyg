# yxtyg 业务背景说明

> 本文档整理自培训准备资料（5.20-5.22 AI Coding 培训）
> 最后更新：2026-05-22

---

## 1. 项目概述

**项目名称**：yxtyg（一线体验官专项数据分析系统）

**项目定位**：基于 AI 辅助的数据分析与管理系统，面向一线体验官业务场景，提供数据录入、智能分析、报告生成等能力。

**培训目标**：通过 3 天（5.20-5.22）的 AI Coding 培训，让开发者掌握使用 AI 工具（Trae + Ollama）进行 Spring Boot + Vue 全栈开发的实战能力。

---

## 2. 核心业务模块

根据培训准备资料，系统包含以下核心业务场景：

### 2.1 Excel 数据处理
- 支持 Excel 文件的导入/导出
- 数据批量录入与校验
- 模板化数据导入（标准化字段映射）

### 2.2 AI 智能对话
- 集成多 LLM  provider（Ollama / OpenAI / Anthropic Claude）
- 提供业务数据的智能问答与分析建议
- 支持流式响应与上下文记忆

### 2.3 向量检索（RAG）
- 使用 Embedding 模型（qwen3-embedding:0.6b）构建本地向量库
- 向量数据存储于 `data/vectors/vector-store.json`
- 支持基于语义相似度的文档/知识库检索

### 2.4 数据看板与可视化
- 前端集成 ECharts 实现数据可视化
- 提供业务指标的多维度统计展示

---

## 3. 技术架构

### 3.1 前后端分离架构

```
┌─────────────────┐      ┌─────────────────┐      ┌─────────────────┐
│   yxtyg-web     │      │   yxtyg-admin   │      │   外部服务       │
│  (Vue 2 前端)    │◄────►│ (Spring Boot)   │◄────►│  MySQL 8.x      │
│  端口: 10011    │      │  端口: 10010    │      │  Redis (可选)   │
└─────────────────┘      └─────────────────┘      │  Ollama AI      │
                                                  └─────────────────┘
```

### 3.2 后端技术栈

| 层级 | 技术 | 版本 | 说明 |
|------|------|------|------|
| 基础框架 | Spring Boot | 2.7.18 | 单体应用架构 |
| ORM | MyBatis-Plus | 3.5.3.1 | 简化 CRUD 操作 |
| 数据库 | MySQL | 8.x | InnoDB 引擎，utf8mb4 编码 |
| 连接池 | HikariCP | - | min-idle=5, max-pool=20 |
| 缓存 | Redis | - | 可选，用于会话/热点数据 |
| 日志 | Logback | - | Spring Boot 默认 |
| 构建工具 | Maven | 3.9.x | JDK 8+ 兼容 |

### 3.3 前端技术栈

| 技术 | 版本 | 说明 |
|------|------|------|
| Vue | 2.6.14 | Options API 风格 |
| Vue Router | 3.5.1 | 前端路由管理 |
| Vuex | 3.x | 全局状态管理 |
| Element UI | 2.15.13 | UI 组件库 |
| Axios | 0.27.2 | HTTP 请求 |
| ECharts | 6.0.0 | 数据可视化 |
| Sass | 1.32.7 | CSS 预处理器 |
| Vue CLI | 5.0.0 | 基于 Webpack |

### 3.4 AI 集成

| 能力 | Provider | 模型/接口 |
|------|----------|-----------|
| 对话生成 | Ollama | qwen3:8b（本地/远程） |
| 对话生成 | OpenAI | /chat/completions API |
| 对话生成 | Anthropic | /v1/messages (Claude) |
| 文本向量化 | Ollama | qwen3-embedding:0.6b |

---

## 4. 开发环境

### 4.1 服务端口

| 服务 | 端口 | 访问地址 |
|------|------|----------|
| 后端 API | 10010 | http://localhost:10010 |
| 前端页面 | 10011 | http://localhost:10011 |
| MySQL | 3306 | 127.0.0.1:3306 |

### 4.2 前端代理配置

前端开发服务器通过 `/api` 路径代理到后端：
```javascript
devServer: {
  proxy: {
    '/api': {
      target: 'http://localhost:10010',
      changeOrigin: true
    }
  }
}
```

### 4.3 数据库配置

- **数据库名**：`yxtyg_db`
- **用户名**：`root`
- **密码**：`123456`
- **初始化脚本**：`yxtyg-admin/src/main/resources/db/init.sql`

---

## 5. 项目目录结构

```
yxtyg-project/
├── yxtyg-admin/                    # Spring Boot 后端
│   ├── src/main/java/              # Java 源码
│   │   ├── controller/             # 控制器层
│   │   ├── service/                # 业务层
│   │   │   └── impl/               # 业务实现
│   │   ├── mapper/                 # 数据访问层
│   │   ├── entity/                 # 数据库实体
│   │   ├── dto/                    # 数据传输对象（入参）
│   │   └── vo/                     # 视图对象（出参）
│   ├── src/main/resources/
│   │   ├── db/init.sql             # 数据库初始化脚本
│   │   ├── application.yml         # 主配置文件
│   │   └── mapper/*.xml            # MyBatis XML 映射
│   └── pom.xml                     # Maven 配置
├── yxtyg-web/                      # Vue 2 前端
│   ├── src/
│   │   ├── api/                    # 接口定义
│   │   ├── components/             # 公共组件
│   │   ├── views/                  # 页面视图
│   │   ├── router/                 # 路由配置
│   │   ├── store/                  # Vuex 状态
│   │   ├── utils/                  # 工具函数
│   │   └── styles/                 # 全局样式
│   └── package.json
├── docs/                           # 项目文档
│   ├── business-context.md         # 本文档：业务背景
│   ├── frontend-layout-guidelines.md # 前端布局规范
│   └── ENV_SETUP.md                # 环境搭建指南（项目根目录）
├── data/vectors/                   # 本地向量数据存储
│   └── vector-store.json
├── AGENTS.md                       # AI 代理行为约束
├── ENV_SETUP.md                    # 开发环境搭建报告
├── env-manage.sh                   # 环境管理脚本（Git Bash）
└── env-manage.bat                  # 环境管理脚本（Windows）
```

---

## 6. 关键业务术语

| 术语 | 说明 |
|------|------|
| 一线体验官 | 业务角色，指在一线进行产品体验并产出数据的人员 |
| 专项数据 | 针对特定主题/活动收集的结构化数据 |
| 向量库 | 基于 Embedding 的语义检索数据库，用于 AI 知识库问答 |
| RAG | Retrieval-Augmented Generation，检索增强生成 |

---

## 7. 外部依赖与集成

### 7.1 AI 服务
- **远程 Ollama**：`http://gugang.i234.me:11868`（培训环境配置）
- **本地 Ollama**：`http://localhost:11434`（可选，需自行安装）

### 7.2 代码仓库
- **Gitee**：`https://gitee.com/jacky06/yxtyg`（dev 分支）

### 7.3 推荐 IDE
- **Trae AI IDE**：AI 辅助编程 IDE，培训推荐使用

---

## 8. 相关文档索引

| 文档 | 位置 | 说明 |
|------|------|------|
| AI 代理行为约束 | `AGENTS.md` | 代码规范、分层约束、禁止事项 |
| 前端布局规范 | `docs/frontend-layout-guidelines.md` | 页面布局、样式职责边界 |
| 环境搭建指南 | `ENV_SETUP.md` | 开发环境安装、服务启动、常见问题 |
| 业务背景说明 | `docs/business-context.md` | 本文档 |
