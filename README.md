# 心语AI伙伴 · 智能心理疏导平台（MentalHealth）

结合大语言模型与认知行为疗法（CBT）搭建的智能心理疏导平台。利用 **RAG 检索增强** 与 **向量数据库** 抑制模型幻觉，依托 Java 后端分布式架构实现自动化心理疏导；引入 CBT 专业逻辑与安全风控机制，提升情绪及危机识别精度，在提升服务效率的同时，保障 AI 心理干预的专业性、安全性与伦理合规性。

> 一个面向高校/大学生的前后端分离心理健康服务系统：前台提供 AI 智能咨询、情绪日记、心理知识库；后台提供用户、内容、RAG 知识库与数据分析等运营管理能力。

---

## 目录

- [核心特性](#核心特性)
- [技术栈](#技术栈)
- [系统架构](#系统架构)
- [RAG 知识库工作流](#rag-知识库工作流)
- [目录结构](#目录结构)
- [快速开始](#快速开始)
- [配置说明](#配置说明)
- [主要 API 概览](#主要-api-概览)
- [数据模型](#数据模型)
- [安全与伦理机制](#安全与伦理机制)
- [免责声明](#免责声明)

---

## 核心特性

### 智能心理疏导对话（RAG + 流式）

- 基于 **Spring AI** 的流式对话（SSE），边生成边输出，交互体验流畅。
- **RAG 检索增强**：每次对话都以用户消息在向量库中检索 topK=3 的相关专业文献片段，拼接进系统提示词，让回复有据可依、抑制幻觉。
- **CBT 认知行为疗法逻辑**：模型被约束为苏格拉底式提问风格，并挂载两个函数工具：
  - `identifyCognitiveDistortion`：识别用户表达中的认知歪曲；
  - `generateCbtExercise`：生成结构化的认知重组练习。
- **多轮记忆**：基于 `MessageChatMemoryAdvisor` 维护会话上下文（上限 30 条消息）。

### 实时情绪分析与危机熔断（安全风控）

- 对话过程中**并行异步**执行情绪分析（`CompletableFuture`），不阻塞主回复流。
- 情绪分析输出结构化结果（主要情绪、强度评分 0–100、风险等级 0–3、关键词、温暖建议等）。
- **红色危机熔断**：一旦检测到风险等级 ≥ 3（如自杀/自伤倾向），立即：
  1. 中断当前 AI 生成订阅（熔断，避免输出不当内容）；
  2. 强制返回内置的危机干预提示（含心理援助热线等）；
  3. 强制落库 `CrisisInterventionRecord` 危机干预记录。

### RAG 知识库管理

- 支持**内置默认文档**与**管理员手动上传**两类 PDF（格式仅 PDF）。
- 上传后自动切分、向量化并持久化；支持按文档删除、一键恢复默认知识库。
- 无文字层（扫描版）PDF 自动**回退到本地离线 OCR** 识别（RapidOCR）。

### 情绪日记与数据分析

- 前台情绪日记记录 + AI 分析；后台情绪日记管理、批量 AI 分析、AI 分析任务队列。
- 数据分析看板：情绪热力图、情绪趋势、咨询统计、用户活跃度等（ECharts / Chart.js / Three.js 可视化）。

### 心理知识库（文章）

- 后台文章增删改查、发布/下线、分类树管理；前台知识库浏览、文章详情、收藏与阅读计数。

### 用户与权限

- JWT 鉴权 + 前后台角色区分（普通用户仅前台、管理员仅后台）。
- 用户注册/登录/个人信息/密码修改/找回、管理员用户管理与状态控制、邮箱服务集成。

---

## 技术栈

### 后端（`backend/`）

| 类别 | 技术 |
| --- | --- |
| 语言 / 运行时 | Java 17 |
| 框架 | Spring Boot 3.4.1 |
| AI | Spring AI 1.0.0-M5（OpenAI 兼容）、Spring AI PDF Document Reader、Spring AI Transformers |
| 大模型 | DeepSeek-V3（经硅基流动 SiliconFlow 的 OpenAI 兼容接口调用） |
| 向量库 | Spring AI `SimpleVectorStore`（本地 JSON 持久化 `vector_store.json`） |
| 嵌入模型 | `all-MiniLM-L6-v2`（本地 ONNX，经 `TransformersEmbeddingModel` 加载） |
| OCR | RapidOCR 0.0.7（纯 Java 离线 ONNX 推理） |
| PDF 处理 | Spring AI `PagePdfDocumentReader` + Apache PDFBox 3.0.3 |
| 持久层 | MyBatis-Plus 3.5.7 + MySQL（mysql-connector-j） |
| 缓存 | Spring Data Redis |
| 安全 | Spring Security + Auth0 java-jwt 4.4.0 |
| 接口文档 | Knife4j（OpenAPI3，`/doc.html`）、SpringDoc |
| 工具库 | Hutool 5.8.25、Fastjson2、Lombok、Log4j2 |
| 其他 | Spring WebSocket、Spring Mail、支付宝 SDK |

### 前端（`frontend/`）

| 类别 | 技术 |
| --- | --- |
| 框架 | Vue 3（Options/Composition API） |
| 构建 | Vite 4 |
| UI | Element Plus 2.9 + `@element-plus/icons-vue` |
| 状态管理 | Pinia 3（辅以 Vuex 4） |
| 路由 | Vue Router 4 |
| 请求 | Axios（统一封装 `utils/request.js`，含拦截器、缓存、重试、Mock） |
| 可视化 | ECharts 6、Chart.js 4、Three.js（3D 情绪热力图） |
| 富文本 | wangEditor 5 |
| 其他 | Sass、xlsx（导出）、`@microsoft/fetch-event-source`（SSE 流式对话）、FontAwesome |

---

## 系统架构

```
┌──────────────────────────────────────────────┐
│                  浏览器 (Vue3 SPA)            │
│  前台: 首页/知识库/AI咨询/情绪日记/收藏        │
│  后台: 数据分析/用户/知识/分类/RAG/咨询/日记  │
└───────────────┬──────────────────────────────┘
                │  /api  (Vite 代理 → :1234)
                ▼
┌──────────────────────────────────────────────┐
│         Spring Boot 后端 (server.port=1234)   │
│  Controller ─ Service ─ Mapper(MyBatis-Plus)  │
│  Spring Security + JWT 鉴权                    │
├──────────────────────────────────────────────┤
│  AI 层 (Spring AI)                             │
│   ├─ ChatClient(open-ai, DeepSeek-V3)          │
│   ├─ VectorStore (SimpleVectorStore)           │
│   ├─ EmbeddingModel (all-MiniLM-L6-v2 ONNX)    │
│   ├─ OcrPdfReader (RapidOCR)                   │
│   └─ VectorStoreInitializer (后台异步构建)      │
├──────────────────────────────────────────────┤
│  MySQL(业务数据)   Redis(缓存)   JSON文件(向量库)│
└──────────────────────────────────────────────┘
```

---

## RAG 知识库工作流

### 1. 向量库构建（应用启动时，后台异步）

`VectorStoreInitializer` 在 `@PostConstruct` 中仅**提交任务**到一个名为 `rag-vector-init` 的守护单线程，随后立即返回，**不阻塞应用启动**（扫描版大文档 OCR 可能耗时数十分钟）。后台流程：

1. 若 `vector_store.json` 已存在 → 跳过全量重建，仅**补齐**尚未向量化的内置文档；
2. 否则遍历 `app.rag.pdf-path` 下的所有 PDF，逐个：读取 → 切分 → 向量化 → **立即持久化**。
   - 逐个文档持久化可在长时 OCR 中断后保留进度，重启只需续处理未完成文档；
   - `SimpleVectorStore` 内部为 `ConcurrentHashMap`，后台写入与前台检索并发安全。

### 2. PDF 读取与 OCR 回退

对每个 PDF：

- 先用 `PagePdfDocumentReader` 按页提取文字；
- 若检测不到任何文字层（扫描版）→ 改用 `OcrPdfReader`：用 PDFBox 将每页渲染为 PNG（DPI=200），调用 RapidOCR 识别，产出具 `file_name` / `page_number` 元数据的 `Document`。

### 3. 文本切分依据

使用 Spring AI `TokenTextSplitter`（默认参数）：

- **以 token 数为主要依据**：`chunkSize = 800` token、`minChunkSizeChars = 350`、`minChunkLengthToEmbed = 5`、`maxNumChunks = 10000`、`keepSeparator = true`；
- 分词器为 `CL100K_BASE`（jtokkit）；
- 流程：取前 800 token → 在该文本中回退到最后一个标点（`.` `?` `!` `\n`）→ 若切点位置 > 350 字符则据此截断 → 丢弃 ≤ 5 字符的碎片 → 循环；
- **切分以「页」为单位**：`PagePdfDocumentReader` 先生成每页一个 Document，再对每页单独切分，片段不跨页。

### 4. 检索增强

对话时以用户消息调用 `vectorStore.similaritySearch(topK=3)`，将命中片段拼接为 `context` 注入系统提示词，交由 DeepSeek-V3 生成回复。

### 5. 上传文档管理

`RagKnowledgeBaseService` 维护 `rag_documents.json` 清单（记录文件名、存储路径、片段 ID、上传时间）：

- 上传：切分向量化 → 保存向量库 → 写入清单；
- 删除：按 `chunkIds` 从向量库移除 + 删除文件 + 更新清单；
- 恢复默认：移除全部上传文档，仅保留内置默认文档。

---

## 目录结构

```
MentalHealth/
├── backend/                      # Spring Boot 后端
│   ├── pom.xml
│   └── src/main/
│       ├── java/org/example/springboot/
│       │   ├── AiService/        # AI 核心：对话/情绪分析/提示词/RAG/OCR/向量库初始化
│       │   │   ├── PsychologicalSupportService.java   # 流式疏导 + 危机熔断
│       │   │   ├── RagKnowledgeBaseService.java       # 知识库文档管理
│       │   │   ├── VectorStoreInitializer.java        # 后台异步构建向量库
│       │   │   ├── OcrPdfReader.java                  # 扫描版 PDF OCR
│       │   │   ├── PromptManage.java                  # 全部提示词模板
│       │   │   ├── Tools.java                         # CBT 函数工具
│       │   │   └── StructOutPut.java                  # 结构化输出定义
│       │   ├── config/           # Security/JWT/Redis/MyBatis-Plus/Knife4j/Web/ChatClient
│       │   ├── controller/       # REST 接口层
│       │   ├── service/          # 业务层（含 convert 转换器）
│       │   ├── mapper/           # MyBatis-Plus Mapper
│       │   ├── entity/           # 数据实体
│       │   ├── DTO/              # command/query/response 三类数据传输对象
│       │   ├── enumClass/        # 枚举（情绪/风险/状态/类型等）
│       │   ├── exception/        # 全局异常处理
│       │   └── util/             # JWT/文件/日期/Redis 工具
│       └── resources/
│           ├── application.yml   # 主配置
│           └── mapper/*.xml      # MyBatis XML
└── frontend/                     # Vue3 前端
    ├── package.json
    ├── vite.config.js
    └── src/
        ├── api/                  # 接口封装
        ├── components/           # 通用组件（含富文本/3D 情绪热力图）
        ├── layouts/              # 前台/后台/登录 布局
        ├── router/               # 路由与守卫（前后台角色隔离）
        ├── store/                # Pinia 状态
        ├── utils/                # request 封装 / 鉴权 / 日期 / Excel
        └── views/
            ├── frontend/         # 首页/知识库/AI咨询/情绪日记/收藏
            ├── backend/          # 数据分析/用户/知识/分类/RAG/咨询/日记/AI队列
            ├── auth/             # 登录/注册
            └── profile/          # 个人中心
```

---

## 快速开始

### 环境要求

| 依赖 | 版本/说明 |
| --- | --- |
| JDK | 17+ |
| Maven | 3.8+ |
| Node.js | 16+（推荐 18/20） |
| MySQL | 8.x，需创建数据库 `health` |
| Redis | 6.x+ |
| 嵌入模型 | `all-MiniLM-L6-v2` 的 ONNX 文件（`model.onnx` + `tokenizer.json`） |

### 1. 准备数据库

```sql
CREATE DATABASE health DEFAULT CHARACTER SET utf8mb4;
```

导入业务表结构（`user`、`knowledge_article`、`emotion_diary`、`consultation_session` 等，见 [数据模型](#数据模型)）。

### 2. 准备嵌入模型

从 HuggingFace 下载 `all-MiniLM-L6-v2` 的 ONNX 版本并放置到本地，然后在配置中指向其路径（见下方 `spring.ai.transformers.embedding`）。Spring AI 默认缓存目录为 `~/.cache/spring-ai/onnx/all-MiniLM-L6-v2/`。

### 3. 启动后端

```bash
cd backend
# 先根据“配置说明”设置数据库密码与大模型 API Key
mvn spring-boot:run
```

后端默认监听 **http://localhost:1234**。启动后向量库会在**后台异步**构建，首次（尤其含扫描版 PDF）可能耗时较久，不影响服务先可用。

接口文档：`http://localhost:1234/doc.html`（Knife4j）。

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端开发服务器默认 **http://localhost:8800**，并将 `/api`、`/files` 代理到 `http://localhost:1234`。

构建生产包：`npm run build`（产物在 `dist/`）。

---

## 配置说明

主配置文件：`backend/src/main/resources/application.yml`

| 配置项 | 说明 | 默认值 |
| --- | --- | --- |
| `server.port` | 后端端口 | `1234` |
| `spring.datasource.url` | MySQL 连接（库名 `health`） | `jdbc:mysql://localhost:3306/health?...` |
| `spring.datasource.password` | 数据库密码 | `${DB_PASSWORD:}` |
| `spring.ai.openai.api-key` | 大模型 API Key | `${SILICONFLOW_API_KEY:}` |
| `spring.ai.openai.base-url` | 大模型服务地址 | `https://api.siliconflow.cn` |
| `spring.ai.openai.chat.options.model` | 对话模型 | `deepseek-ai/DeepSeek-V3` |
| `spring.ai.openai.vectorstore.simple.store-file` | 向量库持久化文件 | `./vector_store.json` |
| `spring.ai.transformers.embedding.onnx-model` | 嵌入模型 ONNX 路径 | 本地绝对路径 |
| `spring.ai.transformers.embedding.tokenizer` | 分词器路径 | 本地绝对路径 |
| `app.rag.pdf-path` | 内置默认知识库目录 | `./data/psychology` |
| `app.rag.upload-path` | 管理员上传文档目录 | `./data/rag-uploads` |
| `jwt.secret` / `jwt.expiration` | JWT 密钥 / 有效期 | 24 小时 |
| `file.upload.path` | 文件上传目录 | `./files` |

### 敏感信息（重要）

为保证仓库安全，`application.yml` 中的密钥已脱敏为环境变量占位符，**本地运行前必须设置**：

```bash
# Windows PowerShell
$env:DB_PASSWORD = "你的数据库密码"
$env:SILICONFLOW_API_KEY = "你的大模型APIKey"
```

```bash
# Linux / macOS
export DB_PASSWORD="你的数据库密码"
export SILICONFLOW_API_KEY="你的大模型APIKey"
```

或在本地直接把 `${DB_PASSWORD:}`、`${SILICONFLOW_API_KEY:}` 替换回真实值（注意勿提交到版本库）。

---

## 主要 API 概览

统一前缀为 `/api`（前端代理），后端实际路径如下。统一返回体为 `Result`（`code`/`msg`/`data`），鉴权头为 `token`。

| 模块 | 路径前缀 | 说明 |
| --- | --- | --- |
| 用户 | `/user` | 登录、当前用户、改资料/密码、找回、分页、统计、状态、删除 |
| 心理疏导 | `/psychological-chat` | `session/start` 开会话、`stream` 流式对话(SSE)、会话列表/详情/消息、情绪、结束/改标题 |
| 情绪日记 | `/emotion-diary` | 增删改查、按日期、分页、统计、AI 分析（含 admin 批量） |
| 知识文章 | `/knowledge/article` | 增删改查、发布/下线、阅读计数、分页 |
| 知识分类 | `/knowledge/category` | 增删改查、分页、分类树 |
| 收藏 | `/knowledge/favorite` | 收藏/取消、状态、分页、计数 |
| RAG 知识库 | `/rag` | `documents` 列表/上传/删除、`reset` 恢复默认 |
| AI 分析任务 | `/ai-analysis-task` | 分页、统计、单条/批量重试 |
| 数据分析 | `/data-analytics` | `overview`、`emotion-heatmap`、`system-overview`、`emotion-trend`、`consultation-stats`、`user-activity` |
| 文件 | `/file` | 上传（图片/单文件/多文件/临时）、下载、信息、删除、清理 |
| 健康检查 | `/`、`/health` | 首页与健康探针 |

---

## 数据模型

核心实体（对应 MySQL 表）：

| 实体 | 说明 |
| --- | --- |
| `User` | 用户（账号、密码、类型/角色、状态等） |
| `KnowledgeCategory` | 知识分类（树形） |
| `KnowledgeArticle` | 知识文章（标题、内容、状态、阅读量等） |
| `UserFavorite` | 用户收藏 |
| `EmotionDiary` | 情绪日记（内容、情绪、AI 分析结果等） |
| `ConsultationSession` | 咨询会话（含最近一次情绪分析） |
| `ConsultationMessage` | 会话消息（发送方类型、内容等） |
| `CrisisInterventionRecord` | 危机干预记录（触发内容、风险等级、情绪分析、关键词） |
| `AiAnalysisTask` | AI 分析任务（状态/类型，支持重试） |
| `SysFileInfo` | 文件信息 |

---

## 安全与伦理机制

- **幻觉抑制**：所有专业回复均基于 RAG 检索到的文献片段，提示词强制「必须参考」检索内容。
- **危机熔断**：风险等级 ≥ 3 时中断模型生成并强制输出危机干预指引 + 落库审计，避免不当内容。
- **角色隔离**：路由守卫 + 后端鉴权，普通用户与管理员访问域严格区分。
- **合规提示**：内置 prompt 明确要求「严重心理问题建议联系学校心理咨询中心」等。

---

## 免责声明

本项目为心理疏导辅助工具，**不能替代专业心理诊疗**。如遇持续严重的心理困扰，请及时联系专业心理咨询师、精神科医生，或拨打心理援助热线（如全国心理援助热线 `400-161-9995`）。
