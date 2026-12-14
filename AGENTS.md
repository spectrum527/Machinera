# Agent 工作指引 — 机电纪元 / Machinera (`mhera`)

> 本文件是参与 `Machinera` 开发与重构的所有 AI Agent 的权威工程约束。**一读即开工的分阶段施工计划见 [`REFACTOR-PLAN.md`](./REFACTOR-PLAN.md)**，遗留项审计明细见 [`REFACTOR-REPORT.md`](./REFACTOR-REPORT.md)。

## 4.x 分支约定

- `main` 仅维护 4.x，`Legacy` 保存 3.9.9。4.x 电力接口按 FE、FE/t 计量，联动版本范围为 `[4.0.0,5.0.0)`。保留 HU、KU、物料、时间和货币的原始量纲。
- 4.0 已批准改名的例外为电表、检测导线、分流导线、I/O升级与四档分流合流器。沿用原注册 ID。3.x 二进制约定仅适用于旧线，4.x 的变更参见 `docs/ADDON_INTEGRATION.md`。
- 老世界仅在同加载器、同游戏版本的副本上迁移。分开记录源码、构建、迁移对账与实机结果。

## 1. 项目与生态定位

- **机电纪元 / Machinera（`mhera`）** 是 **纪元（Era）科技模组生态** 的核心工业模组，**既包含对部分经典 IC2 核心玩法的基本还原，也融合大量自创机制与体系化科技玩法**。
- **严禁事项**：
  1. 严禁在 `README*`、`NOTICE.md`、`LICENSE-ASSETS`、`mods.toml` / `neoforge.mods.toml`、玩家文档或百科中继续将本项目表述为“IC2 社区洁净室重建 / 复刻版 / 重绘原作 / 对照修复版 parity”。
  2. 严禁读取任何外部反编译参考目录（如 `reference/` 等）或搬运第三方闭源/反编译代码；所有实现与美术均为项目独立创作（代码 `LGPL-3.0-only`，原创游戏美术 `CC BY-SA 4.0`，与 IndustrialCraft² 原作权利方无商业或官方隶属关系）。
  3. **当前阶段保留项**：游戏内现有**机器与道具的中英文显示名称**（如 `BatBox`、`CESU`、`MFE`、`MFSU`、`UU物质`、`兰波顿水晶` 等）**暂不修改**；但直出 `"IC2"` 的品牌漏网词（如百科中的 `"IC2 冷却液"`、配置中的 `ic2:*`）必须清理。

## 2. 纪元（Era）模组生态统一规范表

全生态各仓库正书名称、Mod ID 与重构目标根包名必须严格对齐，行文中禁止将 `mhera` 全大写写作 `MHERA`（中文写 `机电纪元`，英文写 `Machinera`，指代 ID 时写 `` `mhera` ``）：

| 正式中文名 | 正式英文名 | Mod ID | Maven Group / 目标 Java 根包名 | 主入口类 (`@Mod`) | 与本仓关系 |
|---|---|---|---|---|---|
| **机电纪元** | **Machinera** | `mhera` | `com.machinera.mhera`（待由 `com.industrialage.ia2` 迁移） | `Machinera` | **核心主模组（本仓）** |
| **环保纪元** | **Ecolera** | `ecera` | `com.ecolera.ecera` | `Ecolera` | 硬前置依赖 `mhera` |
| **物流纪元** | **Transitera** | `trera` | `com.transitera.trera` | `TransiteraMod` / `TransiteraForgeMod` | 硬前置依赖 `mhera` |
| **经贸纪元** | **Monetera** | `mnera` | `com.monetera.mnera` | `MoneteraMod` / `MoneteraForgeMod` | 可选软联动 `mhera` / `ecera` / `trera` |
| **计算纪元** | **Computera** | `cpera` | `com.computera.cpera` | `Computera` | 反射软桥接 `mhera` 电网 |
| **百科纪元** | **Wikiera** | `wikiera` | `com.wikiera` | `WikieraNeoForgeMod` / `WikieraForgeMod` | 自动加载 `assets/mhera/era_wiki/` |

> **跨模组二进制契约（极重要）**：将根包 `com.industrialage.ia2` 迁移至 `com.machinera.mhera` 时，除主类 `IndustrialAge2 -> Machinera` 与内部兼容插件类 `Ic2* -> Mhera*` 外，**各子包路径及公共类名必须保持不变**（如 `energy.graph.EnergyGraph`、`power.WorldPowerPort`、`power.EuBuffer`、`power.WorldEnergy`、`wrench.WrenchTarget`、`platform.CapabilityFacade`、`world.MachineAutomation`、`gameplay.*`、`forge.*`、`content.*`、`industrial.*`、`access.*`、`logistics.*`、`gui.*`、`equipment.*`、`audio.*`），以便下游 `Ecolera`、`Transitera`、`Monetera`、`Computera` 同步替换包前缀后无缝编译与混入（Mixin）。

## 3. 多平台架构与构建门禁

五端在同一 `main` 分支、Gradle `9.2.1` + ModDevGradle `2.0.148` 工程下统一维护：

- **`:common`** 与 **`src/minecraft/shared/`**：必须保持 **Java 17** 兼容；`:common` 严禁 `import net.minecraft.*` / `net.neoforged.*` / `net.minecraftforge.*`（由 `gradle/checks.gradle` `checkCommonImports` 强制门禁）。
- **`:forge:1.19.2`**（Forge `43.5.0` / Java 17）与 **`:forge:1.20.1`**（Forge `47.4.28` / Java 17）：共用层位于 `src/forge/shared/`，`net.neoforged.moddev.legacyforge`（`disableRecompilation = false`），由 `reobfJar` 输出 SRG 发行包。
- **`:neoforge:1.21.1`**（Java 21）、**`:neoforge:26.1.2`** 与 **`:neoforge:26.2`**（Java 25）：共用层位于 `src/neoforge/shared/`、`src/neoforge/pre-26.2/`、`src/neoforge/26.x/`。
- **代码格式与门禁**：
  - 全仓启用 **Spotless**（`googleJavaFormat('1.28.0').aosp()`，4 空格缩进）。修改 Java 后务必执行 `./gradlew spotlessApply` 再跑 `./gradlew check`。
  - `gradle/checks.gradle` 中的 `checkAssetIsolation` 会校验 `assets/` 下所有追踪资源在 `assets/SOURCES.md` 中具有 `| <path> | new | ... |` 登记行；修改 `assets/SOURCES.md` 署名时严禁破坏表格列结构，新增资源必须同步登记。
  - 禁止 `System.out`（统一使用 SLF4J），公开 API 须配 Javadoc，网络层禁止反射序列化或从网络字节流动态加载任意类。

## 4. 常用构建与验证命令

```bash
# 代码格式化与基础门禁（零平台导入检查 + 资源登记检查 + Spotless）
./gradlew spotlessApply check

# 全量构建五端发行包（产物将供 Ecolera / Transitera / Monetera 更新依赖库）
./gradlew build :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar
```

## 5. Release 更新说明规范

撰写 GitHub Release 或版本更新说明时，统一遵循以下写法：

- **固定分类与分条列出**：保留中英双语（`## 中文更新说明`、`## English Release Notes`、`## Artifacts & SHA-256`）。内部按 `### 新功能` / `### 调整优化` / `### 问题修复` / `### 开发优化`（英文对应 `### New features` / `### Changes` / `### Bug fixes` / `### Developer changes`）分类，只保留本次确有改动的分类。每个改动单独分条，同一大主题下可分组缩进；玩家向变动写在前三类，API/SPI、架构与构建改动归入 `开发优化`。
- **双规范去 AI 味**：定稿前依次按 `humanizer` 与 `lieflat-less-ai-tone` 技能规则审查。不给每条加 `**加粗标签**：` 装饰，不用破折号（`—`、`--`）衔接分句，不写“不是……而是……”翻案腔、提示语冒号、空转引出句、翻译腔前置壳或名词化壳子（如“完成了对……的优化”）。严格遵守信息守恒，不编造细节。
- **去掉宣传黑话、不当缩写与甲亢文案**：不使用营销吹捧与包装词（如“商业操作系统”“自主网络架构”“无缝接入”“彻底消除”“官方发行包”等），不使用内部缩写或工程代号（如 `L0`~`L5`、`S2C`、`E2E`、`QA`、`CI`、`SRG`、`JOML`、`RBAC`、PR 编号、`pack_format`、内部路径等），不堆砌单测数量、CI 绿灯数、代码复用率、零报错联调等内部验收流水账。只保留通用术语（`API`、`SPI`、`HUD`、`NBT`、`ID`、`EU`、`FE`、`mB`、`JAR`、`JEI`、`EMI`、`Jade`、`WTHIT`、`TOP`、`SHA-256`）。
- **平实准确**：用玩家和开发者一眼能看懂的平直语句，保留关键数值、兼容性说明与破坏性变更；正文命名遵守生态规范表（中文写正式中文名，英文写 `TitleCase` 正式英文名，ID 用反引号小写）。
