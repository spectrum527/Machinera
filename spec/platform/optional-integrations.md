# 探针读数、背饰装备与配方查看器联动

## §1 安装组合

机电纪元 (**Machinera / `mhera`**) 的客户端和专服均可独立运行。安装 The One Probe（或 Jade / WTHIT）后，玩家可在探针界面查看机电纪元设备读数。安装 Curios 后，玩家可在背饰栏装备机电纪元电池背包与喷气背包。各项联动分别按对应模组的安装情况自动启用。

## §2 The One Probe、Jade 与 WTHIT 动态探测

读数取自玩家指向的服务端方块或实体。自 `3.0.0` 起，The One Probe、Jade 与 WTHIT 统一注册在 `BlockEntity.class` / `Block.class` 上，按公开接口动态探测：`EuBuffer`（当前储能与容量）、`FluidContentsProvider`（各储槽液体种类、存量与容量，含空罐容量）、`PowerOutputProvider`（发电速率 EU/t）、`WorldHeatSource`（热输出 HU/t）、`WorldKineticSource`（动能输出 KU/t）以及 `WorldPowerPort#conducts` / 导线标识。第三方或生态附属方块实体实现对应接口即可零代码获得一致 HUD 遥测。

电动船使用骑手装备的电池供电时，读数标明这份电量属于骑手电源。设备内部储能、发电速率和通过导线的能量使用各自的含义和单位。

## §3 Curios

Curios 的 `back` 功能槽可装入三种电池背包（`batpack`、`advanced_batpack`、`energy_pack`）和四种喷气背包（`compressed_gas_jetpack`、`jetpack`、`electric_jetpack`、`high_voltage_electric_jetpack`）。电池背包可在背饰栏供电。

飞行优先使用胸甲栏的背包或挂载件，耗尽后改用背饰栏的备用背包。若正在高速飞行而备用背包只有普通和悬停模式，则自动转入悬停。

玩家站上充电座后，三种电池背包和两种电动喷气背包均可补电。电量写回背饰栏的原物品，充电座扣去相同数量的 FE。同一件装备每轮只结算一次。压缩气体和燃气喷气背包使用各自对应的流体。

## §4 JEI 与 EMI 配方查看器

安装 JEI 或 EMI 后，Machinera 通过统一配方目录（`MheraRecipeCatalog`）向配方查看器注册全部机器与燃料分类（含静态、动态附属注册条目及过滤器结果）：

- 基础加工（4 类）：打粉机（`macerator`）、压缩机（`compressor`）、提取机（`extractor`）、金属成型机三模式（`metal_former_rolling`、`metal_former_cutting`、`metal_former_extruding`）。
- 车间与装罐（6 类）：洗矿机（`ore_washer`，含水流体输入）、热力离心机（`centrifuge`）、高炉（`blast_furnace`，含压缩空气/氧气/氢气流体输入与耗时标注）、切块机（`block_cutter`）、装罐机灌装（`canner_bottle`）与流体浓缩（`canner_enrich`，含输入流体、固相添加物与输出流体）。
- 热工、化学、发电、废料与物质（9 类）：焦炭窑（`coke_kiln`，含 `ThermalProcessRegistry` 扩展条目）、回收机（`recycler`，标注 12.5% 废料概率与含附属黑名单语义）、电解机（`electrolyzer`）、发酵机（`fermenter`）、化学反应池（`chemical_reaction_pool`）、半流体发电机（`semifluid_generator`）、流体热能发电机（`fluid_heat_generator`，消费 `FluidFuelRegistry`）、质量发生器（`mass_fabricator`，含附属催化物增幅）与 UU 组装台（`uu_assembly`，含附属模板）。
- 附属催化剂扩展：通过 `com.machinera.mhera.compat.MheraRecipeViewerApi.registerCatalyst(categoryId, itemId)` 可向上述任意分类及原版熔炼（`smelting`）追加工作站图标，无需编译期依赖 JEI 或 EMI。

标签输入规则：配方目录保留 `#tag` 元数据；在 JEI 中通过 `addRichTooltipCallback` 显示原标签标识，在 EMI 中优先以带数量的 `TagKey` 或保留堆叠数的多候选项构造 `EmiIngredient` 并附加标签提示。单次注册构建内共享标签成员缓存，避免重复全表扫描。

## §5 实测

在各目标加载器分别运行 Machinera 单独安装、仅加 The One Probe、仅加 Curios 和两者同装四种组合，以及附带 JEI / EMI 的客户端启动校验。探针读取有液与空罐、有电与用电后的设备及电动船。背饰测试从实际装备栈读取充电前后电量，并核对充电座的差额。配方查看器核对 18 类分类注册、流体槽显示、标签提示与堆叠数保真。
