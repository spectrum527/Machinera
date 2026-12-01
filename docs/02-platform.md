# 平台与构建记录

机电纪元 (**Machinera / `mhera`**) 在统一 `main` 单分支与单一 **Gradle `9.2.1`** + **ModDevGradle `2.0.148`** 工程下同时维护四个 Minecraft 发行目标，分别通过 `net.neoforged.moddev`（NeoForge 1.21.1 / 26.1.2 / 26.2）与 `net.neoforged.moddev.legacyforge`（Forge 1.19.2）驱动。历史验证证据见 [G0 记录](gates/G0.md)、[G2 记录](gates/G2.md)、[1.19.2 门禁记录](gates/1.19.2-P2.md) 与 [Forge 1.19.2 首台机器记录](forge-1.19.2-machine.md)。

## 平台与版本

| 角色 | 目标 | 工具链与构建说明 |
|---|---|---|
| 正式发行目标 | Minecraft 1.19.2 / Forge 43.5.0 | JDK 17（`net.neoforged.moddev.legacyforge`，`disableRecompilation = false`）；同仓编译、SRG 重混淆打包并运行验收 |
| 主验收基线 | Minecraft 1.21.1 / NeoForge 21.1.265 | JDK 21（`net.neoforged.moddev`）；核心单测、GameTest 与宿主测试主平台 |
| 同步发行目标 | Minecraft 26.1.2 / NeoForge 26.1.2.128 | JDK 25（`net.neoforged.moddev`）；同步编译与专服冒烟验证 |
| 同步发行目标 | Minecraft 26.2 / NeoForge 26.2.0.95 | JDK 25（`net.neoforged.moddev`）；同步编译与专服冒烟验证 |

- **构建插件**：**ModDevGradle `2.0.148`**，Gradle Wrapper **`9.2.1`**。四个目标均在仓库统一的严格依赖校验（`gradle/verification-metadata.xml`）下构建。
- **固定版本配置**：见仓库根目录 [`gradle.properties`](../gradle.properties)（`forge_1192=43.5.0`、`neoforge_1211=21.1.265`、`neoforge_2612=26.1.2.128`、`neoforge_262=26.2.0.95`、`mod_version=2.0.1`）。
- **工具链分工**：`:common` 与 `:forge:1.19.2` 使用 **Java 17**（`src/minecraft/shared/` 同步保持 Java 17 兼容），`:neoforge:1.21.1` 使用 **Java 21**，`:neoforge:26.1.2` 与 `:neoforge:26.2` 使用 **Java 25**。
- **Forge 1.19.2 打包**：`:forge:1.19.2` 显式配置 `disableRecompilation = false`，生产包由 `reobfJar` 输出至 `src/forge/1.19.2/build/libs/`，独立 QA 夹具由 `reobfQaFixtureJar` 输出至 `src/forge/1.19.2/build/qa-machine/fixtures/`。

`main` 为四目标统一主线分支，所有改动在同一提交下同时面向 Forge 1.19.2 与三个 NeoForge 目标构建与验证，不再维护分叉的 `1.19.2` 分支。

## 四目标子模块结构

```text
src/
  common/                  Java 17 核心行为、内容定义与平台能力接口（严禁导入 Minecraft / 加载器类）
  minecraft/
    shared/                四目标共用且保持 Java 17 兼容的 Minecraft 玩法层
  forge/
    1.19.2/                Forge 43.5.0 / JDK 17 适配（legacyforge）、SRG 重混淆与独立 QA 夹具/脚本
  neoforge/
    shared/                三个 NeoForge 目标共用的平台 Java
    1.21.1/                主基线注册、事件、网络、能力与客户端适配（JDK 21）
    26.1.2/                26.1.2 专属适配（JDK 25）
    26.2/                  26.2 专属适配（JDK 25，含独立屏幕访问）
    26.x/src/main/java/    两个 26.x 目标共用的 Java 适配
    pre-26.2/src/main/java/ 1.21.1 与 26.1.2 共用的屏幕访问
  datagen/                 数据生成入口，按目标版本生成资源与数据包（forge-1.19.2 / neoforge-*）
  test/                    面向全部四目标的 JUnit 契约测试及 1.21.1 GameTest / 宿主测试入口
```

依赖由版本适配层指向 `:common`，`:common` 不依赖任一适配模块，也不得引用 `net.minecraft.*`、`net.neoforged.*`、`net.minecraftforge.*` 或 `net.fabricmc.*`（由 `checkCommonImports` 强制检查）。所有原创美术与资源存放在 `assets/` 并在 `assets/SOURCES.md` 中逐项登记（由 `checkAssetIsolation` 强制检查）。

## 风险与验证责任

| 风险 | 处理及验收措施 |
|---|---|
| 平台组合与升级兼容性 | 保持固定版本与跨平台 `gradle/verification-metadata.xml` 校验值；升级后重跑全部四个目标的编译及对应运行门禁 |
| 版本专属类型渗入核心层 | 编译四个目标并执行 `checkCommonImports`；发现耦合时收敛到能力接口或 `src/minecraft/shared/` 适配器 |
| Java 21+ API 渗入共享层 | `:common` 锁定 JDK 17 工具链，`:forge:1.19.2` 以 JDK 17 编译 `src/minecraft/shared/`，CI 覆盖 JDK 17 / 21 / 25 |
| 各目标客户端、网络或存档行为分歧 | 分别运行四个目标的契约与专服回归；1.19.2 在 `processResources` 中排除 1.21+ 专属 `equipment/` 资产 |
| 仅编译通过但实际无法加载 | 保留生产 JAR 契约测试（`BuildContractTest`）、客户端与专用服务器加载验证 |

## 统一四目标常用命令

在仓库根目录执行（Gradle 9.2.1 自动调度 JDK 17 / 21 / 25 工具链）：

```bash
# 代码格式化 + 静态门禁（导入隔离、资产登记、Spotless）+ 单元测试
./gradlew spotlessApply check

# 全量构建四端发行包（含 Forge 1.19.2 SRG 重混淆）
./gradlew build :forge:1.19.2:reobfJar

# 仅跑通用治理门禁与 :common
./gradlew checkCommonImports checkAssetIsolation spotlessCheck :common:build --console=plain

# 按目标构建并运行对应 JAR 契约测试（target 可选 1.19.2 / 1.21.1 / 26.1.2 / 26.2）
./gradlew :forge:1.19.2:build :forge:1.19.2:test :test:test -Pmhera.testTarget=1.19.2 --console=plain
./gradlew :neoforge:1.21.1:build :test:test -Pmhera.testTarget=1.21.1 --console=plain
./gradlew :neoforge:26.1.2:build :test:test -Pmhera.testTarget=26.1.2 --console=plain
./gradlew :neoforge:26.2:build :test:test -Pmhera.testTarget=26.2 --console=plain

# Forge 1.19.2 专服 GameTest、跨进程世界重载与安装态可选模组验证
./gradlew :forge:1.19.2:prepareQaWorld :forge:1.19.2:reobfQaFixtureJar --console=plain
python3 src/forge/1.19.2/qa/verify.py smoke --prepared --server-launch src/forge/1.19.2/build/qa-machine/server-launch.json --output build/evidence-smoke
python3 src/forge/1.19.2/qa/verify.py world --prepared --server-launch src/forge/1.19.2/build/qa-machine/server-launch.json --output build/evidence-world
python3 src/forge/1.19.2/qa/verify.py play --output build/evidence-play
python3 src/forge/1.19.2/qa/verify.py mismatch --output build/evidence-mismatch --prepared
./gradlew :forge:1.19.2:runPackagedWater -Pmhera.compat.forgeServer=/path/to/forge-43.5.0 --console=plain
./gradlew :forge:1.19.2:runOptionalCompat -Pmhera.compat.mode=both -Pmhera.compat.forgeServer=/path/to/forge-43.5.0 --console=plain

# NeoForge 1.21.1 / 26.x 专服回归
./gradlew :test:runGameTest :test:runPlatformHostTest :test:runPlatformWorldTest :neoforge:26.1.2:runModernServerSmoke :neoforge:26.2:runModernServerSmoke --console=plain
```

四端生产包分别位于 `src/forge/1.19.2/build/libs/`（SRG 重混淆 `reobfJar`）与 `src/neoforge/<target>/build/libs/`。

## 历史迁移验证记录（2026-11-20 三 NeoForge 目标）

> 以下保留 2026-11-20 NeoForge 1.21.1 / 26.1.2 / 26.2 首次合并验证记录，供历史追溯；当前版本的构建与验证请以上方统一四目标命令结果为准。

| Minecraft | 历史 JAR SHA-256 前 12 位 | 专服与存档 | 图形客户端 |
| --- | --- | --- | --- |
| 1.21.1 | `586863b25825` | GameTest 1/1，两个独立进程同档写入和读回通过 37、16 项检查 | 34 项通过。协议不匹配的客户端被拒绝，登录和回显均为 0 |
| 26.1.2 | `9598e02125fb` | 燃烧、原生存档往返、32 EU 出包和保存关服共 6 项通过 | 状态页、输入焦点和专服回显 15 项通过 |
| 26.2 | `023277800f72` | 同一组 6 项通过 | 同一组 15 项通过，覆盖新 `Gui` 屏幕接口 |
