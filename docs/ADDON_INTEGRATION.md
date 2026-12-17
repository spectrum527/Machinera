# 机电纪元（Machinera / `mhera`）附属模组与零 Mixin 扩展接入指南

> 本文档面向 **纪元（Era）科技模组生态**（如环保纪元 `Ecolera` / `ecera`、冒险纪元 `Advera` / `avera` 等）及任意第三方附属模组开发者，说明如何在 **零 Mixin、零私有反射** 的前提下，通过 `Machinera 4.x` 公开 API 与 `ServiceLoader` SPI 接入全套机器、流体、反应堆、能源网、热能、动能、升级与 HUD 遥测体系。

---

## 4.x 供电接口

`main` 维护 4.x，3.9.9 的源码和联动接口保留在 `Legacy`。所有附属需重新编译。世界升级只能在同端副本上进行。

| 旧入口 | 4.x 接入 | 返回值 |
|---|---|---|
| `EuBuffer.bufferedEu()` | `FeBuffer.feStored()` 与 `feCapacity()` | 整数 FE，类型 long |
| `WorldPowerPort.offer()` 与 `packetsPerTick()` | `maxExtract()` 与 `maxReceive()` | 每 tick 的整机上限，FE/t |
| `receive(double)` 与 `draw(double)` | `receiveFe(long, boolean)` 与 `extractFe(long, boolean)` | 实收、实付的 FE，第二参为 true 时仅试算 |
| `PowerNode.fePort` | `MachinePorts.energy(BlockEntity, Direction)` | 该加载器的标准 FE 能力 |
| `CropAccess.Plan.costEu()` | `CropAccess.Plan.costFe()` | 一次操作的整笔费用，long FE |
| `EuItems.charge` | `FeTransfer.charge(BlockEntity, ItemStack, long)` | 实际充入并从同一机器输出预算扣除的 FE |

环保、冒险和农厨的自有机型需注册各自的按面能力。壳体通过 `energyOwner()` 指向同一核心。旧 Java 名称保留作源码过渡时，4.x 的数值一律按 FE 传入，禁止再乘 4。经贸、物流、计算可直接使用平台 FE。百科配方显式传入单位和长整型功率。

### 扩展导线与流体管道

新方块使用附属模组自己的注册 ID，在方块注册阶段调用下列工厂。方块实体类型创建时，机电纪元会从已注册的方块中收集原生管线，附属模组无需重复注册方块实体、能力或管内流体渲染器。

- 导线使用 `CableBlock.insulated(properties, id, limit, diameter)`。Forge 的类位于 `forge.content`，NeoForge 位于 `gameplay`。传入带命名空间的 ID、每刻 FE 上限和 6 或 8 像素的直径。`PowerCable.cableRating()` 返回每段共享限额，所有通过同一段的线路共同占用额度。
- 流体管道使用 `logistics.TransportBlock.fluidPipe(properties, spec)`。`content.TransportSpec` 的类型取 `FLUID_PIPE`，容量按 mB、流量按 mB/t 计，尺寸索引 0 至 3 分别对应 4、6、8、10 像素。请使用 `noOcclusion()` 属性并给模型预留流体观察窗。
- 两种模型均用 `up`、`down`、`north`、`south`、`west`、`east` 表示连接臂，另有 `waterlogged` 属性。附属模组负责物品、模型、名称、配方、掉落和额定值提示。

## 4.x 单原料加工配方

数据包可在 `data/<namespace>/mhera_recipes/<machine>/` 下添加 JSON 配方。`extractor`、`macerator` 和 `compressor` 每条配方只能指定一种产物，`ore_washer` 与 `centrifuge` 最多可指定三种。在 `input.tag` 中填写物品标签 ID，省略开头的 `#`。标签为空时，配方不生效。

仅 NeoForge 26.2 自带以下两条配方。附属模组可向对应的物品标签追加原料。

| 机器 | 物品标签 | 默认原料 | 每次产物 |
|---|---|---|---|
| 提取机 | `#mhera:sulfur_blocks` | 4 个 `minecraft:sulfur` | 1 份硫粉 |
| 热能离心机 | `#mhera:potent_sulfur_blocks` | 1 个 `minecraft:potent_sulfur` | 1 份硫粉和 1 份火药 |

## 作物与杂交

- 用 [作物扩展 API 与数据包指南](CROP_API.md) 定义品种、性状、作物架和杂交规则，或通过 `MachineraExtensionProvider.registerCrops` 提供自己的算法。
- 用 [作物自动化指南](CROP_AUTOMATION.md) 接入养护材料、容器、流体、收割和第三方机器。
- [独立测试附属](../src/test/crop-addon/) 展示雨天三亲本杂交与存档恢复。请以包含作物 API 的目标平台 JAR 编译。下文的 3.0.0 依赖示例仅说明原有接口。

## 1. 版本依赖与五端编译配置

### 1.1 前置版本声明

在附属模组的元数据文件中声明 `mhera` 最低版本 `[4.0.0,5.0.0)`（示例）：

- **Forge 1.19.2 / 1.20.1 (`META-INF/mods.toml`)**：
  ```toml
  [[dependencies.your_mod]]
  modId = "mhera"
  mandatory = true
  versionRange = "[4.0.0,5.0.0)"
  ordering = "AFTER"
  side = "BOTH"
  ```
- **NeoForge 1.21.1 / 26.1.2 / 26.2 (`META-INF/neoforge.mods.toml`)**：
  ```toml
  [[dependencies.your_mod]]
  modId = "mhera"
  type = "required"
  versionRange = "[4.0.0,5.0.0)"
  ordering = "AFTER"
  side = "BOTH"
  ```

### 1.2 本地依赖同步工具

仓库内置 [`tools/sync_mhera_libs.py`](../tools/sync_mhera_libs.py)，可将五端构建产物（`mhera-forge-{1.19.2,1.20.1}-<ver>.jar`、`mhera-neoforge-{1.21.1,26.1.2,26.2}-<ver>.jar`）一键复制到本地共享依赖目录（默认 `../Ecolera/.mhera-libs/`，支持 `--targets` 指定多个目标目录，不会删除旧版 JAR）：

```bash
python3 tools/sync_mhera_libs.py --targets ../Ecolera/.mhera-libs
```

### 1.3 版本边界

请使用相同 Minecraft 和加载器版本的 4.x 接口重新编译。3.9.9 的示例仅适用于 `Legacy`。

## 2. 启动自动发现 SPI（`MachineraExtensionProvider`）

- **包名与接口**：`com.machinera.mhera.api.MachineraExtensionProvider`（`:common` 纯 Java 17）
- **调度器**：`com.machinera.mhera.api.MachineraExtensions`

在附属 JAR 内声明服务文件 `META-INF/services/com.machinera.mhera.api.MachineraExtensionProvider`，内容为实现类全限定名：

```java
package com.example.addon;

import com.machinera.mhera.api.MachineraExtensionProvider;
import com.machinera.mhera.compat.MheraRecipeViewerApi;
import com.machinera.mhera.content.FluidFuelRegistry;
import com.machinera.mhera.content.ProcessingMachine;
import com.machinera.mhera.logistics.CellFamily;

public final class ExampleMachineraExtension implements MachineraExtensionProvider {
    @Override
    public String id() {
        return "example_addon";
    }

    @Override
    public void register() {
        // 1. 注册命名流体单元（在 NeoForge RegisterCapabilitiesEvent 之前完成）
        CellFamily.registerNamedCell(
                CellFamily.UNIVERSAL, "example_addon:arcane_cell", "example_addon:arcane_fluid");

        // 2. 注册静态加工配方与半流体燃料
        ProcessingMachine.registerAddon(
                "macerator",
                new ProcessingMachine.Recipe(
                        "example_addon:arcane_ore", 1, "example_addon:arcane_dust", 2));
        FluidFuelRegistry.registerSemifluidFuel("example_addon:arcane_fluid", 32, 1);

        // 3. 将附属工作站注册为 Machinera JEI/EMI 类别催化剂
        MheraRecipeViewerApi.registerCatalyst("macerator", "example_addon:arcane_macerator");
    }
}
```

> **调用时机**：五端 `Machinera` 主入口构造期间自动调用 `MachineraExtensions.loadOnce(...)` 一次（早于 NeoForge `RegisterCapabilitiesEvent` 与 Forge `FMLCommonSetupEvent`）。单个提供者抛出异常时会被隔离并记录日志，不影响主模组与其它附属启动。

在启动回调中同步写入机电纪元的注册项会在该提供者失败时撤回，包括后续作物注册失败的情况。附属自身的状态和异步任务仍由附属负责。

---

## 3. 公开扩展点总览

### 3.1 命名流体单元与跨端门面

乙醇已从农厨纪元迁入机电纪元。配方与过滤器使用 `mhera:ethanol`，容器使用 `mhera:ethanol_cell` 和 `mhera:ethanol_bucket`。机电纪元内置半流质发电机燃料，每刻消耗 1 mB，发出 96 FE。附属模组无需再次注册。旧世界的注册表映射由加载器处理。附属模组如果在储罐或批次中自行保存了流体名称，可在读取时用 `IndustrialFluid.savedId` 转换旧字符串。自定义数据包中的旧 ID 需要同步替换。

同一单元物品可重复注册到相同壳体和流体。将已绑定的单元改成另一种壳体或流体会抛出 `IllegalArgumentException`，以免旧存档中的单元被解释成其他物质。

| 类 | 模块 | 核心方法 | 说明 |
|---|---|---|---|
| `com.machinera.mhera.logistics.CellFamily` | `:common` | `registerNamedCell(CellFamily, itemId, fluidId)`<br>`namedCellIdForFluid(CellFamily, fluidId)`<br>`fluidForNamedCell(itemId)`<br>`allNamedCellIds()`<br>`isEmptyShell(id)`、`of(id)`、`itemPath(id)`、`admits(fluid)`、`resultingPath(fluid, amount)` | 原生支持完整 `ns:path` 与省略 `mhera:` 简写。内置 `namedLiquids()` 不受污染，NeoForge `TransportPlatform.cells()` 自动囊括外部命名单元并绑定流体能力。 |
| `com.machinera.mhera.logistics.CellPlatform` | 四端同名门面 | `isCell(stack)`、`contents(stack)`、`containsFluid(stack)`、`hasEncodedFluid(stack)`<br>`withContents(stack, fluidId, amount)`、`admits(stack, fluidId)`、`emptyRemainder(stack)`、`retype(stack, targetItemId)`<br>`createFluidCapability(stack)`（Forge）/ `createFluidHandler(stack)`（NF） | 满液且匹配已注册命名单元、无额外数据时自动剥离冗余流体组件/NBT，保持 64 堆叠；同时 `WorkshopPlans` 原生拒绝将已装液单元/已装液 `mhera:fluid_cell` 当作空容器消耗。 |

### 3.2 全机器配方、燃料、热工艺、化学池、UU 与查看器

已包装的食物可以加入物品标签 `mhera:exclude_from_food_canning`。装罐机将跳过按饥饿值自动计算的锡罐配方，避免二次装罐时吞掉外包装。明确登记的配方仍然生效。该标签不影响进食、发酵或其他机器。

| 类 | 模块 | 核心方法 | 说明 |
|---|---|---|---|
| `com.machinera.mhera.content.ProcessingMachine` | `:common` | `new ProcessingMachine(baseDuration, baseEnergy, reserve, baseTier)`<br>`registerAddon(machinePath, Recipe)`<br>`replaceDynamicRecipes(ownerId, machinePath, List<Recipe>)`<br>`clearDynamicRecipes(ownerId, machinePath)`<br>`registerRecipeFilter(BiPredicate<String, Recipe>)` | 支持任意电压档基础加工机；静态、按 `ownerId` 隔离的动态重载（适配 `/reload` 数据包）及全局过滤器同时作用于机器执行与 JEI/EMI。 |
| `com.machinera.mhera.industrial.WorkshopRecipeRegistry` | `minecraft/shared` | `registerAddon(machineType, WorkshopRecipe)`<br>`replaceDynamicRecipes(ownerId, machineType, List<WorkshopRecipe>)`<br>`clearDynamicRecipes(ownerId, machineType)`<br>`registerFilter(BiPredicate<String, WorkshopRecipe>)`<br>`invalidateCache()`<br>`recipesFor(machineType)`、`isExcludedFromRecycling(stack)`<br>`registerRecyclerBlacklist(itemId)`<br>`registerBladeHardness(itemId, hardness)`、`bladeHardness(itemId)` | 配套 `:common` 不可变 DTO：`WorkshopRecipe`、`WorkshopIngredient`、`WorkshopOutput`。覆盖洗矿机、热力离心机、高炉、切块机、金属成型机、装罐机、回收机等全部工坊机与配方查看器；动态条件过滤器在配置 `/reload` 变更后调用 `invalidateCache()` 即可立即刷新缓存。 |
| `com.machinera.mhera.content.FluidFuelRegistry` | `:common` | `registerSemifluidFuel(fluidIdOrTag, euPerMb[, mbPerTick])`<br>`registerFluidHeatFuel(fluidIdOrTag, huPerTick[, mbPerTick])`<br>`findSemifluid(fluidId, tagPred)`、`findFluidHeat(fluidId, tagPred)`<br>`allSemifluidFuels()`、`allFluidHeatFuels()` | 预置 `biogas`、`ethanol`、`creosote`、`lava`、`pahoehoe_lava`，支持精确流体 ID 与 `#c:`/`#forge:` 标签自动别名匹配，同一键重复注册时以最后一次为准，精确 ID 优先于标签。每步消耗不得超过 10,000 mB，半流体每步产能不得超过 64,000 FE。 |
| `com.machinera.mhera.content.ThermalProcessRegistry` | `:common` | `registerFermenter(FermenterRecipe)`、`findFermenter(...)`<br>`registerCokeKiln(CokeKilnRecipe)`、`findCokeKiln(...)`<br>`registerElectrolyzer(ElectrolyzerRecipe)`、`findElectrolyzer(...)`<br>`registerClassicElectrolyzer(ClassicElectrolyzerRecipe)`、`findClassicElectrolyzer(...)`<br>`registerAmplifier(itemId, value)`、`amplifierValue(itemId)` | 开放发酵机、焦炭窑、工业电解机（支持最多 3 种流体产物，保留 9 参二产物兼容重载构造）、电解储能器（`classic_electrolyzer`）配方及质量发生器催化物数值注册，同步反映在机器运行与 JEI/EMI。 |
| `com.machinera.mhera.content.PortableSprayRegistry` | `:common` | `registerFlammableFuel(FlammableSprayFuel)`、`findFlammableFuel(fluidId, tagPred)`、`allFlammableFuels()`<br>`registerChemicalAgent(ChemicalSprayAgent)`、`findChemicalAgent(fluidId, tagPred)`、`allChemicalAgents()`<br>`DEFAULT_CAPACITY_MB`（`4000`） | 开放高压火焰喷射器易燃燃料与化学喷射器药剂注册（精确 ID 优先于 `#c:`/`#forge:` 标签）。内置氢气、沼气、环保纪元天然气（`ecera:natural_gas`）、水煤气（`ecera:water_gas`）、杂酚油及氯气、氢氧化钠溶液。 |
| `com.machinera.mhera.content.ChemicalReactionRecipes` | `:common` | `registerAddon(ChemicalReactionRecipe)` | 化学反应池公开注册入口（`Machinera >= 2.2.0`）。建议在双端启动阶段或 `MachineraExtensionProvider` 中注册以保持服务端与客户端一致；现有 `MessageChannel` 仅用于 `EchoProtocol` 协议校验，不承担化学配方广播。 |
| `com.machinera.mhera.content.UuValues` | `:common` | `registerScanCost(itemId, uL)`、`registerTagScanCost(tag, uL)`<br>`registerAssemblyRecipe(templateId, uuCost, outputId, count)`<br>`registerTagAssembly(tag, uuCost, count)` | 开放 UU 扫描仪成本与 UU 组装台模板注册，支持 `c:`/`forge:` 标签别名。 |
| `com.machinera.mhera.content.RecyclerRules` | `:common` | `registerBlacklist(itemIdOrTag)` | 注册不可回收物品黑名单，同步作用于回收机与 JEI/EMI。 |
| `com.machinera.mhera.compat.MheraRecipeViewerApi` | `:common` | `registerCatalyst(categoryId, itemId)`<br>`registerCatalysts(categoryId, List<String>)`<br>`catalystsFor(categoryId)` | 零 JEI/EMI 依赖地为 Machinera 全部分类（含 `semifluid_generator`、`fluid_heat_generator`、`chemical_reaction_pool`、`smelting`）注册额外工作站图标。 |

#### UU物质配方的启用条件

`UuValues` 在启动和数据重载时按已加载的模组与物品注册表筛选[内置配方](../spec/registry/uu-values.tsv)。非原版物品以注册 ID 的命名空间判断来源模组。模组已加载但该版本未注册物品时，对应条目仍会隐藏。组装台分别检查模板和产物。扫描、复制、图样导入、标签匹配和附属注册的配方沿用相同条件。

- `twilightforest`、`aether`、`cataclysm`、`iceandfire` 的物品还需冒险纪元（`avera`）。
- `farmersdelight`、`kaleidoscope_cookery`、`kaleidoscope_tavern` 的物品还需农厨纪元（`cvera`）。
- 其他模组无需这两个附属。JEI、EMI 和百科纪元从 `allAssemblyRecipes()` 与 `allReplicationRecipes()` 读取已启用的明确配方。通用标签在查询具体物品时匹配。

#### 三产物电解配方与便携喷射装备扩展样例

```java
// 1. 注册 3 产物电解配方（11 参全量构造；旧版 9 参二产物构造完全二进制兼容）
ThermalProcessRegistry.registerElectrolyzer(
        new ThermalProcessRegistry.ElectrolyzerRecipe(
                "example_addon:acid_electrolysis",
                "example_addon:salt_acid",
                200,
                "example_addon:alkali_solution",
                200,
                "mhera:chlorine",
                100,
                "mhera:hydrogen",
                100,
                200,
                32));

// 2. 注册火焰喷射器易燃燃料（支持精确 ID 或 #c:/#forge: 流体标签）
PortableSprayRegistry.registerFlammableFuel(
        new PortableSprayRegistry.FlammableSprayFuel(
                "example_addon:syngas_flame",
                "#c:syngas",
                10,
                8.0,
                24.0,
                6.0f,
                6,
                0x70E0FF));

// 3. 注册化学喷射器药剂（可选第 15 参指定每次伤害判定对皮革/皮毛类盔甲的耐久腐蚀值，默认 0；氢氧化钠溶液内置为 20）
PortableSprayRegistry.registerChemicalAgent(
        new PortableSprayRegistry.ChemicalSprayAgent(
                "example_addon:acid_mist",
                "example_addon:acid",
                12,
                8.0,
                26.0,
                3.0f,
                4.0f,
                60,
                3.0,
                0xC8F050,
                PortableSprayRegistry.SprayEffectMode.BLINDNESS,
                80,
                0,
                0.25f,
                20));

// 4. 登记额外的强碱可腐蚀皮革/皮毛盔甲（也支持直接通过数据包物品标签 #mhera:alkali_corrodible_armor 扩展）
PortableSprayRegistry.registerAlkaliCorrodibleArmor("example_addon:wolf_fur_chestplate");
```

硫酸使用[内置护具清单](../spec/registry/acid-corrodible-armor.tsv)和物品标签 `#mhera:acid_corrodible_armor`。附属模组可通过标签加入其他金属护具。跨模组条目使用 `required: false`，无需安装对应模组。命中时检查原生护甲槽以及 Curios 的 `aether_gloves` 和 `hands` 功能槽，只对可损耗的护具扣除耐久，不额外消耗储能。原版金甲即使被加入标签也不会损耗。

### 3.3 核反应堆组件 SPI 与辐射规则

- **`com.machinera.mhera.reactor.ReactorComponent`** & **`ReactorComponentRegistry`**（`:common`）：
  - 提供标准工厂：`fuelRod(...)`、`reflector(...)`、`heatVent(...)`、`componentHeatVent(...)`、`coolantCell(...)`、`condensator(...)`、`heatExchanger(...)`、`plating(...)`、`breeder(...)`、`heatpack()`，亦可直接实现接口自定义逻辑。
  - 通过 `ReactorComponentRegistry.register(String itemId, ReactorComponent component)` 注册（兼容完整 `ns:path` 与省略 `mhera:` 路径），`ElectricReactor` 网格、堆叠限制、自动装填与耗尽产物（`isDepletedOutput`）全链路原生支持。
- **`com.machinera.mhera.content.RadiationRules`**（`:common`）：
  - `registerExposure(String itemId, int durationTicks, int amplifier)` 注册自定义放射性物品暴露剂量。

### 3.4 能源网、导线、电动物品与动力套装

五端电网按实际交付的 FE 结算。设备注册平台能量能力后，导线会按接触面判断能否连接。每段导线的双向流量共用额度。线损、过压损坏和旧电网的 `lineLoss`、`exposedConductor`、`onOverload` 回调已移除。不可跨过未加载区块寻路。

`MachineAccess.permits(machine, side, channel, input)` 在设备固有方向上叠加玩家设置。物品、流体、能量分别使用 `Channel.ITEM`、`Channel.FLUID`、`Channel.ENERGY`。多方块壳体和核心共用一个 `energyOwner()`。外部查询必须重新校验位置和方向，空面只读。

`FeItems.canCharge` 和 `FeItems.canDischarge` 分开检查电池方向。充电槽通过 `FeTransfer.charge(machine, stack, limit)` 及 `FeTransfer.discharge(machine, stack, limit)` 结算。两者已经更新机器余额和本刻额度，调用方不可再次扣费。多件空电池需有容器空间分出单件。

- **跨模组动力套装（`com.machinera.mhera.equipment.ArmorEffects`）**：
  - 护甲物品实现 `ArmorEffects.SuitPiece`（`suitTier(ItemStack)` 返回 `SuitTier.HAZMAT` / `NANO` / `QUANTUM`，`suitSlot(ItemStack)` 返回对应 `EquipmentSlot`），即可与机电纪元及其它生态附属护甲任意混穿触发完整套装效果。

### 3.5 热能（HU）、动能（KU）、共享转子与风速计

- **热能总线**：
  - 热源方块实体实现 `com.machinera.mhera.power.WorldHeatSource`（`pullHeat(ServerLevel, Direction, int)` + 可选 `isHeatSource()`、`currentHeatOutput()`、`maxHeatOutput()`）。
  - 热能消费端调用 `com.machinera.mhera.power.WorldHeat.pull(level, pos, side, maxHu)` 或 `pullFromNeighbors(level, pos, maxHu)`，自动对接机电纪元内置热源与任意第三方附属热源。
- **动能总线**：
  - 动能发生器方块实体实现 `com.machinera.mhera.power.WorldKineticSource`（`drawKinetic(ServerLevel, Direction, int)` + 可选 `isKineticSource()`、`currentKineticOutput()`、`maxKineticOutput()`）。
  - 机电纪元的动能发电机原生从相邻 `WorldKineticSource` 抽能并按 `1 KU = 1 FE` 结算。
- **共享转子与风速计**：
  - 通过 `com.machinera.mhera.power.RotorRegistry.register(RotorSpec)` 注册自定义风/水力转子（`RotorSpec` 支持任意 `ns:texture` 路径，本地数字 ID 从 6 开始分配，跨端渲染按完整物品 ID 同步，五端 `WindRotorModel`/`WindRotorRenderer` 按需惰性烘焙并渲染）。
  - 方块实体实现 `com.machinera.mhera.power.WindMeterTarget`（`readWindMeter(ServerLevel)`）即可响应风速计右键测风。

### 3.6 升级 SPI、自动化工具、零代码 HUD 与辅助扩展

- **升级常量与 SPI**：
  - `com.machinera.mhera.content.UpgradeIds` 提供经校验的全部 built-in 升级 ID 常量（含 `OVERCLOCKER`、`TRANSFORMER`、`ENERGY_STORAGE`、`EJECTOR`、`ADVANCED_EJECTOR`、`PULLING`、`ADVANCED_PULLING`、`FLUID_EJECTOR`、`FLUID_PULLING`、`REDSTONE_INVERTER`（`mhera:redstone_inverter_upgrade`）、`REMOTE_INTERFACE` 及 4 项化学池专用升级）。
  - `com.machinera.mhera.content.UpgradeRegistry.register(UpgradeSpec)` 允许注册自定义机器升级（等效超频、I/O 和储能升级数量及自定义 `UpgradeModifier`），自动注入 `ProcessingUpgrades`。调用 `count(...)` 后以 `installedStats(...)` 读取含附属修正的结果。四参数 `stats(...)` 仍只计算内置等效数量。
- **四端对称自动化（`com.machinera.mhera.world.MachineAutomation`）**：
  - `transferRate(int)`、`pullItem(...)`、多槽 `transfer(..., int[] inputSlots, int[] outputSlots, ...)`、`fluidTransferRate(int)`、`FluidTransferTarget` + `transferFluids(...)`、`pushFluid(...)`、`pullFluid(...)`、`isRedstoneSuppressed(level, pos, installed)`、`hasUpgrade(...)`、`countUpgrade(...)`。
  - 六面访问权限统一由 `MachineAccess.allowsUpgrade(machine, face, eject, fluid)` 判定（第 3 参数统一为 `eject`：`true` 表示推出/输出，`false` 表示拉入/输入）。
- **零代码 HUD 遥测（Jade / WTHIT / The One Probe）**：
  - 四端探针插件统一注册在 `BlockEntity.class` / `Block.class` 上，按接口自动探测并渲染：`EuBuffer`、`FluidContentsProvider`（`com.machinera.mhera.logistics.FluidContentsProvider`）、`PowerOutputProvider`（`com.machinera.mhera.power.PowerOutputProvider`）、`WorldHeatSource`、`WorldKineticSource` 及 `WorldPowerPort#conducts`。
  - 附属模组若同时拥有自有探针插件，请对已实现 `EuBuffer` / `FluidContentsProvider` 等接口的行跳过重复输出，避免双份显示。
- **GUI、音效与喷漆**：
  - `com.machinera.mhera.gui.PanelGraphics.texture(String)` 原生支持 `ns:path`（无冒号默认 `mhera`）。
  - `com.machinera.mhera.audio.IndustrialSounds.registerLoop(String blockId, String soundEventId)` 支持跨命名空间机器循环音效；`play(...)` 亦支持 `ns:sound`。
  - 方块或方块实体实现 `com.machinera.mhera.world.PaintableTarget` 即可响应机电纪元 16 色喷漆器。
- **轻量机器组合助手（`com.machinera.mhera.power.EraMachineSupport`）**：
  - 无需继承机电纪元内部类，通过组合字段封装 `connect`/`disconnect`、`markTicked`/`ranThisTick`、`bufferedEu`、`upgrades`/`stats`/`inputLimit`、`isRedstoneSuppressed`、`transferItems`、`transferFluids`。

---

## 4. 跨附属互联示范（如环保纪元 ↔ 冒险纪元 ↔ 机电纪元）

通过共享公共总线，任意两个彼此无编译期依赖的生态附属模组也能自动互通：

```java
// 示例：热能机器 BlockEntity（组合 EraMachineSupport + 零代码 HUD + 通用热源消费）
public class ExampleThermalMachineBE extends BlockEntity
        implements WorldPowerPort, EuBuffer, FluidContentsProvider {
    private final EraMachineSupport era = new EraMachineSupport();
    private double storedEu;

    public void serverTick(ServerLevel level) {
        era.markTicked(level);
        if (EraMachineSupport.isRedstoneSuppressed(level, worldPosition, upgradeStacks())) {
            return;
        }
        // 自动兼容 Machinera 固体/电力/流体/放射性热源，以及任何第三方 WorldHeatSource
        int heat = WorldHeat.pull(level, worldPosition, getFacing().getOpposite(), 40);
        if (heat > 0) {
            processWithHeat(heat);
        }
        EraMachineSupport.transferFluids(level, worldPosition, upgradeStacks(), fluidTarget());
    }

    @Override
    public void onLoad() {
        super.onLoad();
        era.connect(this);
    }

    @Override
    public void setRemoved() {
        era.disconnect(this);
        super.setRemoved();
    }

    @Override
    public boolean ranThisTick(ServerLevel level) {
        return era.ranThisTick(this, level);
    }

    @Override
    public EuBuffer.Reading bufferedEu() {
        return EraMachineSupport.bufferedEu(storedEu, 20_000);
    }

    @Override
    public List<FluidContents> fluidContents() {
        return List.of(/* 自动在 Jade / WTHIT / TOP 展示 */);
    }
}
```

---

## 5. 可选软联动模组零 Mixin 接入指南

允许单独安装的附属应使用加载器原生 FE 能力。引用机电纪元接口的类须隔离加载，只在装有兼容版本时初始化。

1. **按面接线**
   - 在允许接线的实际方块面提供 FE 能力。方向或权限变化时使旧对象失效。机器与导线连接时只查询已加载的邻居。`#mhera:cable_connectable` 仅可用于旧资源兼容，不能为没有 FE 能力的方块建立连接。
2. **外部电动物品适配器（`EuItems.registerAdapter`）**
   - 仅在检测到 `ModList.get().isLoaded("mhera")` 时加载隔离在 `compat/` 包内的桥接类，在启动初始化阶段将普通 `Item` 注册为 `EuItem` 适配器，即可零 Mixin 接入各档储电箱、充电座、机器充放电槽、电池互充与本模组工具扣 FE。
3. **动态条件工坊配方过滤与缓存刷新（`WorkshopRecipeRegistry.registerFilter` + `invalidateCache`）**
   - 注册基于配置布尔开关的动态过滤器，并在配置重载（`/reload` 或配置变更回调）时调用 `WorkshopRecipeRegistry.invalidateCache()`，立即同步更新机器执行与 JEI/EMI 显示。

```java
package com.example.softaddon.compat;

import com.machinera.mhera.industrial.WorkshopRecipeRegistry;
import com.machinera.mhera.power.EuItem;
import com.machinera.mhera.power.EuItems;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** 仅在 ModList.get().isLoaded("mhera") 时由软联动入口反射/延迟调用。 */
public final class MheraSoftBridge {
    private static volatile boolean disableCoinRollingRecipe = true;

    public static void init(Item handheldTerminal) {
        // 1. 为未实现 EuItem 的普通物品注册适配器，接入全套充放电与电动扳手扣电生态
        EuItems.registerAdapter(
                handheldTerminal,
                new EuItem() {
                    @Override
                    public double getStoredEu(ItemStack stack) {
                        return SoftAddonEnergy.readEu(stack);
                    }

                    @Override
                    public void setStoredEu(ItemStack stack, double eu) {
                        SoftAddonEnergy.writeEu(stack, eu);
                    }

                    @Override
                    public double getMaxEu(ItemStack stack) {
                        return 40_000.0;
                    }

                    @Override
                    public double getTransferLimit(ItemStack stack) {
                        return 128.0;
                    }

                    @Override
                    public int getEuTier(ItemStack stack) {
                        return 2; // MV
                    }
                });

        // 2. 注册受配置开关控制的工坊配方过滤器
        WorkshopRecipeRegistry.registerFilter(
                (machineType, recipe) ->
                        !(disableCoinRollingRecipe
                                && WorkshopRecipeRegistry.METAL_FORMER_ROLLING.equals(machineType)
                                && recipe.id().contains("coin")));
    }

    /** 在配置加载或 /reload 变更开关后调用，立即刷新工坊机器与 JEI/EMI 缓存。 */
    public static void onConfigReload(boolean disableCoinRecipe) {
        disableCoinRollingRecipe = disableCoinRecipe;
        WorkshopRecipeRegistry.invalidateCache();
    }
}
```

## 合金炉配方

通过 `WorkshopRecipeRegistry.registerAddon(WorkshopRecipeRegistry.ALLOY_FURNACE, recipe)` 注册合金炉配方。每条配方接收两种或三种物品，产出一种物品。每种原料占一格，放置顺序不限，所有非空输入格都必须参与配方。输入可用具体物品 ID 或 `#命名空间:标签`。默认加工时间为 200 刻，功耗为 64 FE/t，可在 `requirements` 中设置 `duration` 覆盖加工时间。

内置青铜配方使用 `#mhera:alloying/copper` 和按来源区分的锡标签 `#mhera:alloying/mhera_tin`、`#mhera:alloying/mekanism_tin`、`#mhera:alloying/thermal_tin`。扩展这些标签时，应让每种锡只属于一个来源，以免同一批原料匹配多种产物。配方浏览器和百科纪元均读取当前生效的合金炉配方。

## 3.0.1 数据驱动联动、核电耗损查询与百科纪元 SPI

- **核反应堆耗损查询公开入口**：`com.machinera.mhera.industrial.PowerPlatform.reactorUse(ItemStack stack)` 在五端（Forge 1.19.2 / 1.20.1 与 NeoForge 1.21.1 / 26.1.2 / 26.2）提供统一签名，用于读取外部核燃料棒或冷却单元的持久耗损值（Forge 读取 NBT `mhera_reactor_use`，NeoForge 读取 DataComponent `mhera:reactor_use`），便于渲染耐久条与耗损提示。
- **高炉动态供气白名单**：`WorkshopThermal.isBlastGas(String)` 动态读取 `WorkshopRecipes.forType("blast_furnace")` 所需气体并按 `WorkshopRecipeRegistry` 版本号缓存，同时作用于流体管道入口与辅料单元/桶槽位。
- **化学反应池与通用数据驱动配方目录**：
  - `data/<namespace>/chemical_reaction/*.json` 支持可选 `required_mod`（字符串）与 `required_mods`（字符串数组），并在启动预加载与 `/reload` 时通过 `RecipePresenceFilter` 一次性按模组、流体、物品与标签存在性裁剪。
  - `data/<namespace>/mhera_recipes/{electrolyzer,fermenter,blast_furnace,chemical_spray,uu_amplifier}/*.json` 复用同一套 `required_mod` / `required_mods` 与存在性裁剪引擎，客户端与服务端启动均预加载，`/reload` 时动态刷新且不干扰内置配方与代码注册的 `Addon` 配方。
- **百科纪元（Wikiera）Java SPI**：五端通过 `META-INF/services/com.wikiera.core.api.EraRecipeProvider` 暴露 `com.machinera.mhera.compat.wikiera.MheraRecipeProvider`，按当前裁剪后的有效配方目录向百科纪元提供配方与用途反查。

