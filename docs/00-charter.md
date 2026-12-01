# 机电纪元 / Machinera (`mhera`) 项目章程

**机电纪元 (Machinera / `mhera`)** 是 **纪元（Era）科技模组生态** 的核心机电工业模组，既包含对部分经典 IC2 核心玩法的基本还原，也融合了大量自创机制与体系化科技玩法。项目在统一 `main` 仓库中面向 Forge 1.19.2 与 NeoForge 1.21.1 / 26.1.2 / 26.2 独立开发与维护。游戏命名空间为 `mhera`，Maven group 与 Java 根包名为 `com.machinera.mhera`，主入口类为 `Machinera`。

## 核心能力与里程碑

| 里程碑 | 玩家能力与交付范围 |
|---|---|
| 基础切片（39 项） | 橡胶采集、锡矿与深层锡矿、手工工具、火力发电、低压储电箱、线缆与打粉/电炉/压缩/提取基础产线，以及青铜与钢制 16 种物品/流体运输管与两档泵覆盖板。 |
| 工业体系集成 | 覆盖加工机器、高炉、焦炭窑三部件多方块、电解机、流体/固体装罐机、热能与风力/水力/蒸汽动能体系、自然铱至 UU 物质扫描与复制、作物杂交、穿戴供电与充电座、核反应堆（电力/流体模式）与辐射防护、便携储物与世界机器。 |
| 体验与生态联动 | 工业工作台与批量工作台、六面权限与管道管嘴、JEI / EMI、The One Probe / Jade / WTHIT、Curios 联动、内置**百科纪元 (Wikiera)** 图文词条、完整中英文本地化与原创美术资源。 |
| 生态基座契约 | 向同生态模组（**环保纪元 Ecolera**、**物流纪元 Transitera**、**经贸纪元 Monetera**、**计算纪元 Computera**、**百科纪元 Wikiera**）提供稳定的 `com.machinera.mhera.*` 公共 API、电网接口与资源约定。 |

四个发布目标在同一 `main` 分支与同一套 Gradle 9.2.1 / ModDevGradle 2.0.148 工程中维护：Forge 1.19.2 / Java 17 通过 `net.neoforged.moddev.legacyforge` 同仓编译、SRG 重混淆打包并验证；NeoForge 1.21.1 / Java 21 为主验证平台；NeoForge 26.1.2 与 26.2 / Java 25 同步编译与验证。注册、菜单、能力、持久化和渲染适配分层实现，机器、物品、线缆与管道的纹理均为本项目原创并在 `assets/SOURCES.md` 登记来源。

## 基础起步切片（39 项核心条目）

| # | 注册 ID | 类别 | 起步用途 |
|---|---|---|---|
| 1 | `mhera:rubber_log` | 方块 | 橡胶树树干与树脂来源 |
| 2 | `mhera:rubber_leaves` | 方块 | 树冠及再生来源 |
| 3 | `mhera:rubber_sapling` | 方块 | 种植橡胶树 |
| 4 | `mhera:tin_ore` | 方块 | 锡矿来源 |
| 5 | `mhera:deepslate_tin_ore` | 方块 | 深层锡矿来源 |
| 6 | `mhera:raw_tin` | 物品 | 锡矿掉落与加工输入 |
| 7 | `mhera:tin_ingot` | 物品 | 锡制零件原料 |
| 8 | `mhera:resin` | 物品 | 橡胶前体 |
| 9 | `mhera:rubber` | 物品 | 导线绝缘材料 |
| 10 | `mhera:treetap` | 物品 | 无电采集树脂 |
| 11 | `mhera:forge_hammer` | 物品 | 无电制板与外壳 |
| 12 | `mhera:cutter` | 物品 | 无电制线 |
| 13 | `mhera:iron_plate` | 物品 | 外壳与电路材料 |
| 14 | `mhera:copper_plate` | 物品 | 铜线材料 |
| 15 | `mhera:tin_plate` | 物品 | 锡线与锡外壳材料 |
| 16 | `mhera:tin_casing` | 物品 | 电池零件 |
| 17 | `mhera:copper_cable` | 方块 | 裸铜线 |
| 18 | `mhera:insulated_copper_cable` | 方块 | 1 级输电与电路材料 |
| 19 | `mhera:tin_cable` | 方块 | 裸锡线 |
| 20 | `mhera:insulated_tin_cable` | 方块 | 1 级输电与电池材料 |
| 21 | `mhera:circuit` | 物品 | 基础机器电路 |
| 22 | `mhera:machine` | 方块 | 基础机器外壳 |
| 23 | `mhera:re_battery` | 物品 | 电池及供电设备零件 |
| 24 | `mhera:iron_furnace` | 机器 | 熔炼与电炉前置 |
| 25 | `mhera:generator` | 机器 | 燃料发电 |
| 26 | `mhera:batbox` | 机器 | 低压储电与输出 |
| 27 | `mhera:macerator` | 机器 | 矿物打粉 |
| 28 | `mhera:electric_furnace` | 机器 | 电力熔炼 |
| 29 | `mhera:compressor` | 机器 | 基础压缩加工 |
| 30 | `mhera:extractor` | 机器 | 提取橡胶 |
| 31 | `mhera:crushed_tin` | 物品 | 锡粉碎产物 |
| 32 | `mhera:crushed_copper` | 物品 | 铜粉碎产物 |
| 33 | `mhera:bronze_dust` | 物品 | 青铜混合粉 |
| 34 | `mhera:bronze_ingot` | 物品 | 装备材料 |
| 35 | `mhera:bronze_pickaxe` | 物品 | 基础采矿工具 |
| 36 | `mhera:bronze_helmet` | 物品 | 头部防护 |
| 37 | `mhera:bronze_chestplate` | 物品 | 躯干防护 |
| 38 | `mhera:bronze_leggings` | 物品 | 腿部防护 |
| 39 | `mhera:bronze_boots` | 物品 | 足部防护 |

基础链路：无电制橡胶、板材和导线 → 电池与发电机 → 线缆及 BatBox → 打粉、熔炼、提取和压缩 → 基础青铜工具与护甲。完整内容清单见 [候选清单](mvp-candidates.md) 与 [玩家指南](first-playable.md)。

## 架构边界与不做什么

- 所有源码与美术资产均为项目独立创作，严禁搬运外部反编译或闭源代码。授权与许可条款见 [授权与许可](01-legal.md)。
- `:common` 保持纯 Java 17 且零 Minecraft / 加载器导入（由 `checkCommonImports` 强制门禁）；平台适配收敛在各自模块中。
- 网络层使用显式协议编解码与范围校验，禁止反射序列化或从网络字节流动态加载任意类。
- 界面统一采用数据驱动布局并保留必要的手写例外通道；服务端配置仅维护 58 个活跃配置键（`spec/config/active-keys.tsv`），不堆砌无效死键。
- 能量网采用同步确定性计算并保留可扩展计算器接口，避免假异步空壳。
- 四个正式目标（Forge 1.19.2 与 NeoForge 1.21.1、26.1.2、26.2）在同一 `main` 分支统一构建、测试与分发。

## 历史工程记录

早期平台基座与机器验证记录保留在以下文档中供追溯参考：
- [平台与构建记录](02-platform.md)
- [G0 门禁记录](gates/G0.md) · [G2 门禁记录](gates/G2.md) · [1.19.2 门禁记录](gates/1.19.2-P2.md)
- [Forge 1.19.2 首台机器记录](forge-1.19.2-machine.md) · [NeoForge 首台机器记录](machine-foundation.md)
