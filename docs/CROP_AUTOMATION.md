# 机电纪元作物自动化接入

附属机器可以通过 [CropAccess](../src/minecraft/shared/src/main/java/com/machinera/mhera/api/crop/minecraft/CropAccess.java) 模拟操作、预留资源，再在逻辑服务器线程提交。接入不需要 Mixin。品种、性状和算法的注册方式见[作物扩展指南](CROP_API.md)。

## 采收和种植

`inspect(level, pos)` 只查询已加载的地块。空架的 `speciesId()` 为 `null`。暂时缺少定义的植株仍有原品种 ID，不能在它的位置补种。查询快照与操作预览都应在当前服务器刻内使用。

以下示例中的 `machine` 代表附属自己的机器。它负责权限、物品出路和能耗。预留成功后应能保证整批入库，不能只检查第一个产物。

```java
var result = CropAccess.planHarvest(level, pos);
if (result.isEmpty()) return;
var plan = result.get();
var reservation = machine.reserve(plan.outputs(), plan.costFe());
if (reservation == null) return;
if (plan.commit()) reservation.finish();
else reservation.cancel();
```

- `planHarvest` 预览采摘后的全部产物。内置收割机通常消耗 124 FE。破坏掉落、返还作物架和采摘后的生长阶段分别计算。
- `planPlant(level, pos, seed)` 接收真实输入栈，可以使用种植材料或有遗传记录的种子袋。`planCare(level, pos, supply)` 接收养护物品。`inputCount()` 是成功后由计划直接扣除的数量。调用者负责标记自己的库存变更，切勿再次扣料。
- `plan(level, pos, CropAccess.Action.CLEAR_WEED, ItemStack.EMPTY)` 只清除杂草。新增架型使用 `CropFrameAccess.place` 放置，调用者预留并结算架设材料。
- `outputs()` 每次返回物品副本，包含物品容器返还。预览不收取电量、不扣料。地块、输入栈、服务器刻或定义版本变化后，提交会失败。提交过的计划不能重用。
- 收获的随机结果由世界、位置和植株的收获序号确定。满仓后重试不会借此反复抽取新产物。若使用自定义采摘算法，请使用传入的随机源，避免读取全局随机数或自行写入世界。

## 数据包养护材料

例如，在 `data/garden/mhera_crops/care/compost.json` 登记一种养护配方。每次消耗一个蜂蜜瓶，返还一个玻璃瓶。也可以使用 125 mB 的已注册堆肥液代替。只对物品输入返还配方声明的容器。

```json
{
  "schema": 1,
  "priority": 10,
  "inputs": [
    {"item": "minecraft:honey_bottle", "count": 1},
    {"fluid": "garden:compost_tea", "amount": 125}
  ],
  "effects": [
    {"type": "mhera:nutrients", "amount": 25},
    {"type": "mhera:hydration", "amount": 10}
  ],
  "cost": {"machine_eu": 10},
  "remainder": [{"item": "minecraft:glass_bottle", "count": 1}]
}
```

| 字段 | 规则 |
| --- | --- |
| `inputs` | 每一项是一次操作的替代来源。物品用 `item` 或 `tag`，数量 `count` 为 1 至 64，默认 1。标签使用完整 ID，省略 `#`。流体用完整 `fluid` ID 和 `amount`，剂量为 1 至 4,000 mB。 |
| `effects` | `mhera:nutrients`、`mhera:hydration` 和 `mhera:protection` 分别补充养分、水分和防护。同类增量之和为 1 至 200，地块各项最多储存 200。防护可以清除杂草。 |
| `cost.machine_eu` | 保留数据包的计费单位，每单位折算 4 FE。默认 10 单位，每次操作消耗 40 FE。手持使用不扣机器电量。 |
| `remainder` | 整批返还物品。每项使用 `item` 和可选的 `count`。使用流体单元时，根据实际剂量返还余液或空壳。 |
| `priority` | 数值高者先匹配，同级按完整配方 ID 升序。若物品匹配配方但数量不足，不会改用更低优先级的配方。 |

作物监管机的肥料槽可接受登记的固体材料。水和肥浆沿用前两个储罐，其他登记的养护液共用第三个储罐，同一时间只能存一种液体。可由管道输入，也可使用含液单元。内置固体肥料仍需搭配 200 mB 水，内置肥浆每次消耗 200 mB。自定义配方的物品用量独立于旧版固体肥料规则。

自动养护在养分低于 20、水分低于 50 或防护低于 20 时补充相应项目。已有杂草的作物架可以直接除草。空架和杂草不消耗自动补充的养分和水分。养护液定义暂时缺失时保留第三罐中的流体 ID 与存量，重新载入定义后可继续使用。

## Java 局部调整

在 `registerCrops` 中使用 `CropRegistrar.modifier` 注册 [CropModifier](../src/common/src/main/java/com/machinera/mhera/api/crop/CropModifier.java)。`action` 返回 `ActionResult`。拒绝操作时返回 `allowed = false`，允许时只改需要的字段。条件、算法和修改器均可能用于预览，副作用应放在成功后的观察者中。

| 操作名 | 可调整字段 |
| --- | --- |
| `plant` | `count` 指定种植用量。 |
| `care` | `nutrients`、`hydration`、`protection` 是操作完成后的储量，`clear_weed` 控制清除杂草，`cost` 是数据包计费单位数，每单位 4 FE。 |
| `harvest` | `stage` 是采后阶段，`cost` 是机器能耗。要改变产物或破坏掉落，使用 `harvest(context, broken, result)`。 |
| `scan` | `scan` 是本次鉴定后的进度或田间可见等级，`cost` 是分析器能耗。鉴定进度不参与遗传。 |
| `cross_sticks`、`clear_weed` | 可拒绝叠架或清除杂草。 |

## 发行包回归

[独立附属](../src/test/crop-addon) 和 [Forge 检查模组](../src/forge/shared/src/cropProbe/java/orchardprobe/ForgeCropProbe.java) 分开构建和重映射。检查模组不引用附属的类，因此可以在移除附属后读取同一个世界。Forge 的[机器场景](../src/forge/shared/src/cropTest/java/orchard/OrchardMachines.java) 启动真实收割机和监管机，检查双产物入库、满仓、低电量、过期预览、药剂模拟和持久化。测试数据包用熔岩模拟附属养护液，正式游戏不附带这条配方。

以下命令使用已安装的测试服务器和已有的许可文件。Forge 1.19.2 对应 43.5.0，Forge 1.20.1 对应 47.4.28。

```bash
./gradlew :forge:1.19.2:runCropIntegration \
  -Pmhera.compat.forgeServer="$FORGE_1192" -Pmhera.crop.eula="$EULA_1192"
./gradlew :forge:1.20.1:runCropIntegration \
  -Pmhera.compat.forgeServer="$FORGE_1201" -Pmhera.crop.eula="$EULA_1201"
```

每次运行会创建独立目录，按下表顺序启动七个服务器进程。第一阶段使用单独的世界。其余阶段共用另一个世界，按次更换测试目录内的模组或数据包。服务器日志、JAR 和示例 ZIP 的校验值、各阶段的结果存放在 `src/forge/<版本>/build/run/crop-integration/server-*/`。

| 阶段 | 检查内容 |
| --- | --- |
| `pack` | 只用示例 ZIP 提供新品种和规则。检查模组在露天设置降雨，种植小麦和甘蔗，调用方块的原生随机刻，验证子代 `garden:rain_grain` 只继承生长和产量两项性状。 |
| `write` | 两个 SPI 提供方同时加载。锁定的架型坚持三亲本算法，允许覆盖的架型在同优先级雨天规则中按完整 ID 选择马铃薯。随后检查采摘、重种、养护和机器操作。 |
| `read` | 重读地块、种袋性状和监管机储液，验证未配置 `[crops]` 的旧设置可以加载。 |
| `missing-provider` | 保留附属数据，单独移出 `orchard` JAR。依赖该算法的架型暂停生长和操作，同品种在普通作物架上继续生长。 |
| `restored-provider` | 放回原 JAR，确认暂停时的生长阶段和养分仍在，随后验证成熟、采收和再生。 |
| `missing` | 保留两个 JAR，移出附属数据包，确认缺失定义的地块不会被改写或补种。 |
| `recovered` | 恢复原数据包，验证原地块保留性状和鉴定进度，可以继续生长和采摘。 |
