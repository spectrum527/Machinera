# 开发角色与协作约定

本页供参与机电纪元 (**Machinera / `mhera`**) 开发的贡献者与 AI Agent 查阅。权威工程约束以仓库根目录 [`AGENTS.md`](../AGENTS.md) 为准。

## 模块分工与职责边界

| 角色 / 领域 | 负责目录 | 核心职责 | 约束事项 |
|---|---|---|---|
| **Core（核心机制）** | `src/common/energy/`、`machine/`、`recipe/`、`fluid/`、`crop/`、`reactor/`、`power/`、`logistics/`、`config/` | 纯 Java 17 能量网、机器组件、配方、反应堆与配置逻辑 | 严禁在 `:common` 引入 `net.minecraft.*`、`net.neoforged.*`、`net.minecraftforge.*` 或版本专属 API |
| **Shared Minecraft** | `src/minecraft/shared/` | 四端共用的 Minecraft 玩法与方块/物品/交互层 | 保持 Java 17 兼容，兼顾 Forge 1.19.2 与 NeoForge 1.21.1 / 26.x |
| **Platform（平台适配）** | `src/forge/1.19.2/`、`src/neoforge/` | 注册、事件、能力、网络、配置加载、客户端渲染与兼容插件 | 将版本差异收敛在对应子模块，不污染 `:common` |
| **Datagen（资源生成）** | `src/datagen/` | 生成四端适配的模型、状态、配方、战利品、标签与世界生成数据 | 保持四端目录命名约定（1.19.2 复数目录 vs 1.21+ 单数目录）一致 |
| **QA（测试与验证）** | `src/test/`、`src/forge/1.19.2/src/qa/`、`src/forge/1.19.2/qa/` | JUnit 契约测试、GameTest、跨进程世界重载与可选模组集成测试 | 所有测试结果必须来自真实命令执行，禁止伪造输出 |
| **Assets（美术与本地化）** | `assets/` | 原创贴图、模型、音效、双语语言文件与内置**百科纪元 (Wikiera)** 词条 | 所有新增追踪资源必须在 `assets/SOURCES.md` 登记，保持 `| <path> | new | ... |` 表格列结构 |
| **Docs & Specs（文档与规格）** | `docs/`、`spec/`、`README*.md` | 玩家指南、平台构建文档、规格说明与法律声明 | 严格遵循纪元生态命名规范与开源定位口径 |

## 提交流程与验收清单

1. **明确范围与契约**：改动涉及 `com.machinera.mhera.*` 公共 API 时，务必核对跨模组二进制契约（下游 **环保纪元 Ecolera**、**物流纪元 Transitera**、**经贸纪元 Monetera**、**计算纪元 Computera** 依赖的核心包路径与类名不得随意破坏）。
2. **补齐测试与文档**：新机制或缺陷修复须附带单元测试或集成回归测试；如影响玩家玩法或配置键，同步更新 `docs/`、`spec/` 与双语本地化。
3. **运行本地门禁**：提交 PR 前执行以下检查并确保全部通过：

```bash
./gradlew spotlessApply check
./gradlew build :forge:1.19.2:reobfJar
```

4. **填写 PR 模板**：使用 [`.github/pull_request_template.md`](../.github/pull_request_template.md) 说明变更摘要、关联 Issue、本地验证命令与自查清单。
