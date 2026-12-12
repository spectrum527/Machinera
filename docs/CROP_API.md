# 机电纪元作物与杂交扩展

整合包可以用数据包新增作物、性状、作物架和杂交规则。附属模组通过公开 Java 接口登记新算法，或在内置算法的某个步骤调整结果。两种方式都无需 Mixin 或访问私有字段。

- [内置 50 个品种、性状和默认配置](../src/common/src/main/resources/data/mhera/mhera_crops/)
- [独立附属的 Java 提供者](../src/test/crop-addon/java/orchard/CropExtension.java)与[配套数据](../src/test/crop-addon/resources/data/orchard/mhera_crops/)
- [独立附属的种植、三亲本杂交、采收与存档恢复场景](../src/test/crop-addon/minecraft/orchard/CropScenario.java)

## 只用数据包新增一种作物

执行 `./gradlew :datagen:cropExamplePacks`，在 `src/datagen/build/crop-packs/` 选择与游戏版本匹配的 ZIP，放进世界的 `datapacks/` 文件夹。也可以把[示例数据](../examples/crops/data/garden/mhera_crops/)的两个文件加入已有数据包。示例使用已有物品与小麦外观，不需要编译 Java。数据包中的命名空间和类别下的相对路径决定资源 ID。所有引用都写完整的 `namespace:path`，每份定义独立声明 `schema`。

`data/garden/mhera_crops/species/rain_grain.json`

```json
{
  "schema": 1,
  "name_key": "crop.garden.rain_grain",
  "stages": 10,
  "seeds": [],
  "traits": ["mhera:growth", "mhera:gain"],
  "growth": {"algorithm": "mhera:fixed_points", "points": 20},
  "harvest": {
    "outputs": [{"item": "minecraft:wheat", "count": 2}],
    "regrow_stage": 2
  },
  "appearance": {"reuse": "mhera:wheat"}
}
```

`data/garden/mhera_crops/rules/rain.json`

```json
{
  "schema": 1,
  "stage": "breeding",
  "priority": 20,
  "when": {
    "type": "mhera:all",
    "conditions": [
      {"type": "mhera:raining"},
      {"type": "mhera:parents", "parents": ["mhera:wheat", "mhera:reed"]}
    ]
  },
  "algorithm": "mhera:fixed_cross",
  "params": {
    "parents": ["mhera:wheat", "mhera:reed"],
    "offspring": "garden:rain_grain",
    "chance": 0.25
  }
}
```

执行 `/reload`。在普通交叉作物架两侧种下小麦和甘蔗。两株成熟且作物架所在位置正在下雨时，每次有效尝试有 25% 概率产出新品种。未命中亲本或天气条件时，其他规则仍可匹配。已选中的算法本轮没有子代时，本次尝试结束。

若要提供独立外观，用资源包的 `assets/garden/lang/zh_cn.json` 等文件定义翻译键，并把 `appearance` 改为 `{"textures":["garden:blocks/crop/seedling","garden:blocks/crop/ripe"]}`。贴图分别放在 `assets/garden/textures/blocks/crop/` 下，文件名加 `.png`。阶段按比例映射到贴图序列。服务器重载数据包，客户端还需要加载对应资源包。

## 定义字段

文件位于 `data/<命名空间>/mhera_crops/<类别>/<路径>.json`。定义版本使用数字 `1`。同一路径按数据包优先级覆盖，整份文件替换。服务器会先构造候选目录，再发布有效版本。加载失败时检查日志中的资源路径和字段。

| 类别 | 字段与行为 |
| --- | --- |
| `species` | `stages` 为 1 至 65536，阶段从 0 开始。`seeds` 包含物品 ID 或 `#命名空间:标签`，精确物品优先，同一材料不可重复登记。空数组允许只用杂交或种子袋取得该品种。 |
| `species` | `traits` 按顺序引用性状，省略或空列表均不附加默认三项。`scan_levels` 默认为 4，至少达到该品种所用性状的最高可见等级。`weed` 标记杂草。`tier_pool` 默认关闭，开启后按 `tier` 进入内置等级候选池。 |
| `species` | `growth` 允许 `min_light`、`max_light`、`support` 方块和 `support_tag` 标签，底块在耕地下方，限制最后一个生长阶段。`mhera:fixed_points` 从 `growth.points` 读取每个阶段的需求量。 |
| `species` | `harvest.outputs` 为物品与数量组成的数组。`scale_gain` 开启后按产量放大，`regrow_stage` 指定采摘后的阶段。特殊行为可在 `growth`、`inheritance`、`harvest` 中指定 `algorithm` 和 `params`。 |
| `traits` | `type`、`default`、`name_key`、`visible_at`。整数 `mhera:int` 和小数 `mhera:decimal` 可给出 `range`，布尔值用 `mhera:boolean`，枚举用 `mhera:enum` 并给出不重复的字符串数组 `values`。 |
| `traits` | `inherit` 可选 `mhera:pick_parent`、`mhera:first`、`mhera:default`，数值另可选 `mhera:mean`、`mhera:mean_round`、`mhera:min`、`mhera:max`。没有提供该性状的亲本时取默认值。`mutation.chance` 在 0 至 1 之间。数值用 `delta` 区间，布尔值翻转，枚举换成其他成员。 |
| `frames` | `material` 是架设材料，`crossing.second` 指定第二根，`soil.block` 或 `soil.tag` 指定土壤。对符合条件的土壤上表面潜行使用自定义材料，再在空架上添加第二根。`appearance.textures` 可依次指定普通架和交叉架外观。 |
| `care` | `inputs` 中每项为一份剂量的替代来源，可用 `item` 或 `tag` 加 `count`，也可用 `fluid` 加 `amount`（mB）。`effects` 的 `type` 可用 `mhera:nutrients`、`mhera:hydration`、`mhera:protection`，用 `amount` 指定增加量。`cost.machine_eu` 为机器能耗，物品容器由 `remainder` 列出。 |
| `rules` | `stage`、`priority`、`when`、`algorithm`、`params`。省略条件表示本阶段始终匹配。内置 `mhera:fixed_cross` 从水平相邻位置匹配 1 至 4 株成熟亲本，每个位置只用一次。 |
| `groups` | `stage`、`priority`、`members`。成员使用 `rule` 和正整数 `weight`，必须与组处于相同阶段和优先级。组和规则的 ID 要分开，禁止嵌套和重复成员。 |
| `profiles` | `defaults` 按阶段声明存档的默认算法。服务器配置中的 `crops/defaultProfile` 选择配置 ID，默认为 `mhera:standard`。 |

### 条件与算法的选择

四个阶段分别为 `growth`、`breeding`、`inheritance` 和 `harvest`。例如，作物架可声明 `"algorithms":{"breeding":"garden:trio"}`。需要参数时把算法 ID 换成 `{"algorithm":"garden:trio","params":{}}`。

1. 作物架指定算法时，默认直接执行。仅当 `allow_override` 列出当前阶段时，才允许条件规则覆盖。
2. 规则和加权组按优先级从高到低、完整 ID 从小到大排序。每组占一个位置，成员退出独立排序。只有胜出的组才抽取当时满足条件的成员。
3. 无规则命中时，依次检查架型指定、品种指定和存档默认。若架型明确绑定的算法缺失，整个架型暂停，直到依赖恢复。未绑定到该架型的普通条件规则缺少依赖时，只跳过相应规则。
4. 选定一套算法后只执行一次。分组权重决定执行哪套算法，算法自身决定子代概率。

内置条件使用 `type` 引用。天气和交叉架分别用 `mhera:raining`、`mhera:crossed`。`mhera:biome`、`mhera:dimension`、`mhera:species`、`mhera:frame` 读取 `id`。`mhera:light` 读取 `min` 和 `max`，`mhera:substrate` 读取 `block`，`mhera:parents` 读取 `parents` 数组。组合条件 `mhera:all`、`mhera:any` 和 `mhera:not` 使用 `conditions` 数组，其中 `not` 只接受一项。

例如，再定义同级的 `garden:swamp` 规则后，加入 `data/garden/mhera_crops/groups/wetland.json`。两条规则都匹配时，抽中雨天算法的概率为 75%。若只匹配一条，则直接选该条。

```json
{
  "schema": 1,
  "stage": "breeding",
  "priority": 20,
  "members": [
    {"rule": "garden:rain", "weight": 3},
    {"rule": "garden:swamp", "weight": 1}
  ]
}
```

## Java 附属登记

编译时引用对应加载器和游戏版本的机电纪元 JAR，运行时分别加载两个模组。使用 [附属接入指南](ADDON_INTEGRATION.md) 的模组元数据声明依赖。以下只展示提供者，附属仍需正常的加载器入口。在附属 JAR 的 `META-INF/services/com.machinera.mhera.api.MachineraExtensionProvider` 中写入 `garden.GardenCrops`。

```java
package garden;

import com.machinera.mhera.api.MachineraExtensionProvider;
import com.machinera.mhera.api.crop.CropEngine;
import com.machinera.mhera.api.crop.CropRegistrar;
import com.machinera.mhera.api.crop.GrowthResult;

public final class GardenCrops implements MachineraExtensionProvider {
    @Override public String id() { return "garden"; }
    @Override public void register() {}

    @Override
    public void registerCrops(CropRegistrar crops) {
        crops.condition("garden:wet_soil", params -> ctx -> ctx.environment().moisture() >= 6);
        crops.growth("garden:wet_growth", params -> (ctx, random) -> {
            if (ctx.environment().moisture() < 6) return GrowthResult.unchanged(ctx.plot());
            return CropEngine.defaultGrowth(ctx, random);
        });
    }
}
```

品种的 `growth.algorithm` 可以直接填 `garden:wet_growth`。在一条条件规则中引用该算法也可，只需把阶段写成 `growth`。启动时提供者的 `register()` 先执行，`registerCrops` 使用独立暂存区。回调失败或同类注册 ID 冲突时，该提供者的作物登记整批放弃。数据包重载会按 ID 重新绑定行为，不再次执行注册回调。

| 公开入口 | 用途 |
| --- | --- |
| `CropRegistrar.defaults` | 提供可由数据包替换的默认定义，参数为类别、完整 ID 和与 JSON 一致的键值树。 |
| `condition`、`traitType` | 登记条件工厂和自定义性状值编解码器。条件工厂接收完整 `when` 对象。编解码器应返回稳定文本，遇到非法值抛出 `IllegalArgumentException`。 |
| `growth`、`breeding`、`inheritance`、`harvest` | 工厂在重载时解析 `params`。返回的算法只读上下文，使用宿主提供的随机源。按需委托 `CropEngine.defaultGrowth` 等默认实现，避免递归调用同一阶段的选择入口。 |
| `modifier`、`observer` | [CropModifier](../src/common/src/main/java/com/machinera/mhera/api/crop/CropModifier.java) 提供局部修改，包括成熟、条件、亲本、候选、遗传、传播、掉落和操作预检。修改器按登记 ID 升序调用。观察者在成功提交后接收原上下文和操作名。 |
| `CropContext` | 提供只读 `plot()`、`catalog()`、`environment()`。用 `neighbors()` 按北、东、南、西取得已有邻株，或用 `nearby().get(dx,dy,dz)` 查询已加载位置。空架的 `speciesId()` 为 null。不得跨操作保存世界查询句柄。 |

杂交算法应在亲本不足时返回 `BreedingResult.NONE`，决定子代后返回 `BreedingResult.offspring(id, genome)`。要委托当前遗传算法，可以调用 `CropEngine.inherit(ctx, parents, id, random)`。它在目标或遗传算法缺失时返回 null。扫描进度独立于子代性状。

## 机器、种子袋和旧存档

养护材料、流体、容器和收割机结算示例见[作物自动化指南](CROP_AUTOMATION.md)。

以下入口在 `com.machinera.mhera.api.crop.minecraft` 下，涉及世界的调用在逻辑服务器线程执行。

- `CropSeedAccess.catalog()` 获取当前快照，重载后重新查询。`create`、`read` 和 `status` 负责种子袋。状态分别为 `NOT_A_SEED`、`CORRUPT`、`MISSING` 和 `VALID`。
- `CropFrameAccess.place(level, pos, frameId, crossed)` 在已加载区域放置作物架。调用者负责权限检查和成功后的架设材料结算。
- `CropAccess.inspect(level, pos)` 查看地块。`planPlant`、`planCare`、`planHarvest` 或 `plan` 返回单次可用的预览。机器须先确认 `outputs()` 能整批入库并预留 `costEu()` 所需电量，再调用 `commit()`。提交成功后由调用方入库和扣电。输入物品由预览本身扣除一次。过期、被拒绝或重复提交时，调用者不能再结算。
- 旧方块和旧五段种子袋继续可读。机电纪元承载的品种暂时缺失时保留原始记录，待兼容定义恢复后再用。用 `CropCatalog.unresolved()` 检查缺失依赖，用 `frameAvailable(id)` 检查架型及绑定算法。外部模组独立注册的方块和物品需要自行安排迁移。

### 修改一个品种的性状

复制原品种的完整文件到数据包中的相同路径。若原作物的 `traits` 是 `["mhera:growth","mhera:gain","mhera:resistance"]`，可在末尾追加 `"orchard:flower"`，也可以整组换成 `["orchard:drought","orchard:flower"]` 或 `[]`。前两种写法需要同时提供对应的[性状定义](../src/test/crop-addon/resources/data/orchard/mhera_crops/traits/)。分析器按列表顺序与 `visible_at` 展示，鉴定进度单独保存。新子代只携带目标品种声明的性状。旧种子中的额外值仍保留，恢复原定义后可以再次读取。

改变某项性状的类型或取值范围前，先用存档副本验证已有值。无法按新定义解释的记录会暂停。恢复兼容定义并执行 `/reload` 即可重新使用。撤除 Java 提供者或装回它需要完全重启。升级前请备份世界，回退游戏版本时配套恢复旧世界。

## 复验示例

从本仓库根目录运行以下命令。若百科纪元的公共 JAR 不在相邻项目中，在 Gradle 命令中补上 `-Pwikiera_common_jar="/实际路径/common-版本.jar"`。

```bash
./gradlew spotlessApply check :test:test :datagen:cropExamplePacks
./gradlew build :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar
./gradlew :neoforge:1.21.1:runCropIntegration \
  :neoforge:26.1.2:runCropIntegration :neoforge:26.2:runCropIntegration
```

两端 Forge 的服务器准备和命令见[作物自动化指南](CROP_AUTOMATION.md)。NeoForge 测试在各自的 `build/run/crop-pack` 和 `build/run/crop-integration` 下运行。前者加载雨麦数据包，后者依次验证独立附属、重启、仅移除 Java 提供者、再移除定义、恢复附属。测试会重建这两个目录。可从对应的 `*.passed` 文件核对每一步的进程编号。

以下命令在 NeoForge 1.21.1 启动真实客户端窗口，需要可用的图形环境。参数中的目录应当尚未创建。单客户端场景检查旧种子袋、四项性状与阶段贴图，双客户端场景检查两种语言、重载和缺失期间重连。

```bash
./gradlew :neoforge:1.21.1:preparePlatformPlay
python3 -B src/test/crop_client_acceptance.py --prepared --language zh_cn --directory build/crop-single
python3 -B src/test/crop_client_pair.py --prepared --directory build/crop-pair
```

示例中的 `garden` 是普通数据包，`orchard` 是独立测试附属，`mhera_crop_checks` 只负责验证。三者的内容均不随主模组发行。
