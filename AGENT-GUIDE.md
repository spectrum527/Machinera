# 机电纪元 / Machinera (`mhera`) — 开发与 Agent 指南

> 权威工程规范请先阅读 [`AGENTS.md`](./AGENTS.md)。本文件汇总仓库目录结构、技术基线与四端构建/测试命令，供人类贡献者与 AI Agent 快速上手。

---

## 1. 项目简介

**机电纪元 (Machinera / `mhera`)** 是 **纪元（Era）科技模组生态** 的核心机电工业模组，既包含对部分经典 IC2 核心玩法的基本还原，也融合了大量自创机制与体系化科技玩法。

仓库在同一 `main` 分支与单一 **Gradle `9.2.1`** + **ModDevGradle `2.0.148`** 工程中统一维护四个目标：
- **Forge 1.19.2**（Forge `43.5.0` / Java 17，`net.neoforged.moddev.legacyforge`）
- **NeoForge 1.21.1**（NeoForge `21.1.265` / Java 21，`net.neoforged.moddev`，主验收基线）
- **NeoForge 26.1.2**（NeoForge `26.1.2.128` / Java 25）
- **NeoForge 26.2**（NeoForge `26.2.0.95` / Java 25）

### 核心事实表

| 项 | 规范 |
|---|---|
| 正式名称与 Mod ID | **机电纪元 / Machinera**，Mod ID：`mhera` |
| Maven Group & Java 根包名 | `com.machinera.mhera`（主入口类 `Machinera`） |
| 开源协议 | 代码 `LGPL-3.0-only`；原创游戏美术与资源 `CC BY-SA 4.0`；品牌图标与封面见 [`docs/branding.md`](docs/branding.md) |
| 配置系统 | 58 个活跃服务端配置键（`spec/config/active-keys.tsv`），世界存档路径 `serverconfig/mhera-server.toml`，支持 `/mhera config reload` |
| 生态模组 | `机电纪元 (Machinera / mhera)` · `环保纪元 (Ecolera / ecera)` · `物流纪元 (Transitera / trera)` · `经贸纪元 (Monetera / mnera)` · `计算纪元 (Computera / cpera)` · `百科纪元 (Wikiera / wikiera)` |
| 编码格式 | 全仓启用 Spotless（`googleJavaFormat('1.28.0').aosp()`，4 空格缩进），日志统一使用 SLF4J（禁止 `System.out`） |

---

## 2. 仓库目录约定

```text
Machinera/
├── AGENTS.md / AGENT-GUIDE.md / README.md / README.en.md
├── LICENSE / COPYING / LICENSE-ASSETS / NOTICE.md
├── docs/                    ← 玩家指南、项目章程、法律声明、平台构建文档与历史记录
├── spec/                    ← 行为规格、数据定义与 58 项配置键表（spec/config/active-keys.tsv）
├── src/                     ← 统一 Gradle 9.2.1 多模块工程
│   ├── common/              ← Java 17 平台无关核心（com.machinera.mhera.*，严禁导入 Minecraft/加载器类）
│   ├── minecraft/shared/    ← 四目标共用且保持 Java 17 兼容的 Minecraft 玩法层
│   ├── forge/1.19.2/        ← Forge 43.5.0 / Java 17 适配、SRG 重混淆与 QA 夹具/脚本
│   ├── neoforge/            ← NeoForge 平台适配（shared、1.21.1、26.1.2、26.2、26.x、pre-26.2）
│   ├── datagen/             ← Python 数据与资源生成器（generateMheraResources）
│   └── test/                ← 四端 JUnit 契约测试、1.21.1 GameTest 与宿主测试
└── assets/                  ← 原创美术资源、语言包、内置 Wikiera 词条与 SOURCES.md 登记表
```

---

## 3. 技术基线与红线

| 领域 | 推荐做法 | 严禁事项 |
|---|---|---|
| 平台隔离 | `:common` 保持纯 Java 17，通过 Facade 注入平台能力 | 在 `:common` 中 `import net.minecraft.*` / `net.neoforged.*` / `net.minecraftforge.*` |
| 注册与配方 | `DeferredRegister` + 数据包 `RecipeType` / `RecipeInput` / `MapCodec` / `StreamCodec` | 类加载期静态注册、伪装容器配方 |
| 网络层 | 显式 payload + `StreamCodec` + 长度与范围校验 | 反射序列化、`Class.forName` 动态加载 |
| 机器与电网 | 显式组件注册与同步确定性电网计算（预留可插拔计算器接口） | 反射扫描 tick 注解、假异步空壳 |
| GUI 与配置 | 统一数据驱动布局（`assets/mhera/gui/`）+ 58 个活键（`spec/config/active-keys.tsv`） | 死配置键、双套 GUI 体系 |
| 资源治理 | 新增追踪资源同步写入 `assets/SOURCES.md`（保持 `\| <path> \| new \| ... \|` 格式） | 破坏表格列结构、引入未登记第三方素材 |
| 跨模组契约 | 保持 `com.machinera.mhera.*` 公共包路径、类名与签名稳定 | 破坏下游 `Ecolera`/`Transitera`/`Monetera`/`Computera` 依赖接口 |

---

## 4. 常用构建与验证命令

```bash
# 代码格式化 + 静态门禁（checkCommonImports / checkAssetIsolation / spotlessCheck）+ 单元测试
./gradlew spotlessApply check

# 全量构建四端发行包（NeoForge 三端 + Forge 1.19.2 SRG 重混淆）
./gradlew build :forge:1.19.2:reobfJar

# 按目标单独构建与运行 JAR 契约测试
./gradlew :forge:1.19.2:build :forge:1.19.2:test :test:test -Pmhera.testTarget=1.19.2
./gradlew :neoforge:1.21.1:build :test:test -Pmhera.testTarget=1.21.1
./gradlew :neoforge:26.1.2:build :test:test -Pmhera.testTarget=26.1.2
./gradlew :neoforge:26.2:build :test:test -Pmhera.testTarget=26.2

# 启动开发端与运行集成测试
./gradlew :neoforge:1.21.1:runClient
./gradlew :neoforge:1.21.1:runServer
./gradlew :test:runGameTest :test:runPlatformHostTest :test:runPlatformWorldTest
./gradlew :forge:1.19.2:prepareQaWorld :forge:1.19.2:reobfQaFixtureJar
```

详细平台架构与命令参数见 [`docs/02-platform.md`](docs/02-platform.md)。
