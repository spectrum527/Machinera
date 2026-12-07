# Agent 工作指引 — 机电纪元 / Machinera (`mhera`)

> 本文件是参与 `Machinera` 开发与重构的所有 AI Agent 的权威工程约束。**一读即开工的分阶段施工计划见 [`REFACTOR-PLAN.md`](./REFACTOR-PLAN.md)**，遗留项审计明细见 [`REFACTOR-REPORT.md`](./REFACTOR-REPORT.md)。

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
