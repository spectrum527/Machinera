# 素材来源登记

## 电池与特高压储能设备
## 合金炉
每项生产素材登记一行。`resource_path` 为成品中的完整路径，例如 `assets/mhera/textures/blocks/machine/processing/basic/macerator_front.png`。机器、物品、线缆的投产纹理一律登记为 `new`。共享材质按唯一包内路径登记，多个使用者列入批次交接。

- `status` 只能为 `legacy` 或 `new`；`date` 填写登记日期。
- `legacy` 素材只能存放于独立私有素材仓库，永不进入主仓库 Git 历史；新作素材协议不适用于它们。
- 游戏美术及登记的原创模型、声音按 CC BY-SA 4.0 记录作者与来源。品牌图、验收截图分别依相应条目的许可和用途登记。
- 构建测试自造的临时资源不是生产素材，不得列入本表或混入成品。
- 正式发行以生产 JAR 核对清单，资产登记完整性由 Gradle `checkAssetIsolation` 自动校验。

| resource_path | status | author | license | source | date |
|---|---|---|---|---|---|
| `assets/mhera/era_wiki/entries/en_us/lead_acid_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 电池与特高压设备百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/lithium_iron_phosphate_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 电池与特高压设备百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/ternary_lithium_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 电池与特高压设备百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/uhv_storage.json` | new | Machinera 项目 | LGPL-3.0-only | 电池与特高压设备百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/uhv_storage_chargepad.json` | new | Machinera 项目 | LGPL-3.0-only | 电池与特高压设备百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/lead_acid_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 电池与特高压设备百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/lithium_iron_phosphate_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 电池与特高压设备百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/ternary_lithium_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 电池与特高压设备百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/uhv_storage.json` | new | Machinera 项目 | LGPL-3.0-only | 电池与特高压设备百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/uhv_storage_chargepad.json` | new | Machinera 项目 | LGPL-3.0-only | 电池与特高压设备百科 | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_uhv_storage_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_uhv_storage_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_uhv_storage_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_uhv_storage_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_uhv_storage_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_uhv_storage_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_uhv_storage_left_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_uhv_storage_left_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_uhv_storage_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_uhv_storage_right_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_uhv_storage_right_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_uhv_storage_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_uhv_storage_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_uhv_storage_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/storage/uhv_storage_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/storage/uhv_storage_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/wiring/storage/uhv_storage_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/battery/lead_acid_battery.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/BatterySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/battery/lithium_iron_phosphate_battery.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/BatterySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/battery/ternary_lithium_battery.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/BatterySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/cell/deuterium_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 沿用项目通用流体单元外框，逐像素绘制 16×16 氘气气体纹样 | 2026-12-18 |
| `assets/mhera/textures/items/bucket_contents/deuterium.png` | new | Machinera 项目 | CC BY-SA 4.0 | 氘气桶口原创像素纹理 | 2026-12-17 |
| `assets/mhera/textures/items/cell/tritium_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 沿用项目通用流体单元外框，逐像素绘制 16×16 氚气气体纹样 | 2026-12-18 |
| `assets/mhera/textures/items/bucket_contents/tritium.png` | new | Machinera 项目 | CC BY-SA 4.0 | 氚气桶口原创像素纹理 | 2026-12-17 |
| `assets/mhera/textures/items/cell/superheavy_water_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 沿用项目通用流体单元外框，逐像素绘制 16×16 超重水液面 | 2026-12-18 |
| `assets/mhera/textures/items/bucket_contents/superheavy_water.png` | new | Machinera 项目 | CC BY-SA 4.0 | 超重水桶口原创像素纹理 | 2026-12-17 |
| `assets/mhera/textures/items/cell/fusion_fuel_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 沿用项目通用流体单元外框，逐像素绘制 16×16 热核反应燃料气体纹样 | 2026-12-18 |
| `assets/mhera/textures/items/bucket_contents/fusion_fuel.png` | new | Machinera 项目 | CC BY-SA 4.0 | 热核反应燃料桶口原创像素纹理 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/deuterium.json` | new | Machinera 项目 | LGPL-3.0-only | 4.0.0 独立编写中文百科词条 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/tritium.json` | new | Machinera 项目 | LGPL-3.0-only | 4.0.0 独立编写中文百科词条 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/superheavy_water.json` | new | Machinera 项目 | LGPL-3.0-only | 4.0.0 独立编写中文百科词条 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/fusion_fuel.json` | new | Machinera 项目 | LGPL-3.0-only | 4.0.0 独立编写中文百科词条 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/deuterium.json` | new | Machinera 项目 | LGPL-3.0-only | 4.0.0 独立编写英文百科词条 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/tritium.json` | new | Machinera 项目 | LGPL-3.0-only | 4.0.0 独立编写英文百科词条 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/superheavy_water.json` | new | Machinera 项目 | LGPL-3.0-only | 4.0.0 独立编写英文百科词条 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/fusion_fuel.json` | new | Machinera 项目 | LGPL-3.0-only | 4.0.0 独立编写英文百科词条 | 2026-12-17 |
| `assets/mhera/textures/blocks/machine/processing/advanced/alloy_furnace_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/machine/processing/advanced/alloy_furnace_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/machine/processing/advanced/alloy_furnace_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/machine/processing/advanced/alloy_furnace_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/machine/processing/advanced/alloy_furnace_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/machine/processing/advanced/alloy_furnace_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/machine/processing/advanced/alloy_furnace_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/machine/processing/advanced/alloy_furnace_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/alloy_furnace.json` | new | Machinera 项目 | CC BY-SA 4.0 | 合金炉中文百科词条 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/alloy_furnace.json` | new | Machinera 项目 | CC BY-SA 4.0 | 合金炉英文百科词条 | 2026-12-17 |
| `assets/mhera/lang/en_us.json` | new | Machinera 项目 | CC BY-SA 4.0 | P2-T7 客户端状态页英文文案 | 2026-11-19 |
| `assets/mhera/lang/zh_cn.json` | new | Machinera 项目 | CC BY-SA 4.0 | P2-T7 客户端状态页中文文案 | 2026-11-19 |
| `assets/mhera/status/client.json` | new | Machinera 项目 | CC BY-SA 4.0 | P2-T7 客户端状态资源默认文案 | 2026-11-19 |

## 1.0.4 物品栏图标修订

锻造锤、量子四件的空电图和亮灯层来自本次手工像素稿。两张基础流体单元沿用项目先前的 `items/cell/empty_cell.png` 外框，本次手排水、熔岩的像素。画稿记录固定调色板、16×16 网格及亮灯坐标，Pillow 只负责写入透明 PNG 并以整数倍最近邻生成审阅图。署名为 Machinera 项目，按 CC BY-SA 4.0 登记。

## 基础切片原创纹理（2026-11-20）

本批原创纹理归档包 SHA-256：`2ac848f7874700311f1e887a1717c5d5a83c9a0a3f8d72eb20d0daf36eb87cba`。成品哈希及来源见 [PRODUCTION-TEXTURES.csv](PRODUCTION-TEXTURES.csv)，后续修订文件依各自条目的作者和版本登记。项目原创游戏美术统一采用 CC BY-SA 4.0，许可与声明见[授权说明](../docs/01-legal.md)。青铜穿戴层按游戏目标格式存于 `mhera` 命名空间。

| resource_path | status | author | license | source | date |
|---|---|---|---|---|---|
| `assets/mhera/textures/blocks/general/machine_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/general/machine_bottom.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/general/machine_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/general/machine_side.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/generator/electric/generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/generator_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/compressor_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/compressor_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/compressor_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/compressor_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/compressor_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/electric_furnace_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/electric_furnace_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/electric_furnace_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/electric_furnace_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/electric_furnace_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/extractor_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/extractor_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/extractor_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/extractor_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/extractor_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/extractor_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/extractor_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/iron_furnace_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/iron_furnace_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/iron_furnace_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/iron_furnace_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/iron_furnace_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/macerator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/macerator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/macerator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/macerator_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/macerator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/macerator_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/resource/machine.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/resource/machine.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/ore/deepslate_tin_ore.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创矿石像素稿，按深板岩色板重绘岩纹与矿粒边缘 | 2026-12-17 |
| `assets/mhera/textures/blocks/resource/ore/tin_ore.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创矿石像素稿，按石头色板重绘岩纹与矿粒边缘 | 2026-12-17 |
| `assets/mhera/textures/blocks/resource/rubber_leaves.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/resource/rubber_sapling.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/resource/rubber_wood_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/resource/rubber_wood_dry_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/resource/rubber_wood_dry_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/resource/rubber_wood_dry_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/resource/rubber_wood_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/resource/rubber_wood_wet_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/resource/rubber_wood_wet_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/resource/rubber_wood_wet_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_0.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_0.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_black.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_black.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_blue.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_blue.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_brown.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_brown.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_cyan.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_cyan.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_gray.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_gray.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_green.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_green.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_light_blue.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_light_blue.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_light_gray.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_light_gray.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_lime.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_lime.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_magenta.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_magenta.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_orange.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_orange.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_pink.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_pink.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_purple.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_purple.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_red.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_red.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_white.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_white.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/copper_cable_1_yellow.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/copper_cable_1_yellow.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_0.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_0.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_black.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_black.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_blue.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_blue.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_brown.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_brown.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_cyan.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_cyan.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_gray.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_gray.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_green.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_green.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_light_blue.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_light_blue.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_light_gray.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_light_gray.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_lime.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_lime.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_magenta.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_magenta.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_orange.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_orange.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_pink.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_pink.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_purple.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_purple.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_red.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_red.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_white.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_white.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/tin_cable_1_yellow.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/tin_cable_1_yellow.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/storage/batbox_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/batbox_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/batbox_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/batbox_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/batbox_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/entity/equipment/humanoid/bronze.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创装备纹理包（bronze_layer_1.png） | 2026-11-20 |
| `assets/mhera/textures/entity/equipment/humanoid_leggings/bronze.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创装备纹理包（bronze_layer_2.png） | 2026-11-20 |
| `assets/mhera/textures/items/armor/bronze_boots.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/armor/bronze_boots.png` | 2026-11-20 |
| `assets/mhera/textures/items/armor/bronze_chestplate.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/armor/bronze_chestplate.png` | 2026-11-20 |
| `assets/mhera/textures/items/armor/bronze_helmet.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/armor/bronze_helmet.png` | 2026-11-20 |
| `assets/mhera/textures/items/armor/bronze_leggings.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/armor/bronze_leggings.png` | 2026-11-20 |
| `assets/mhera/textures/items/battery/re_battery_0.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/battery/re_battery_0.png` | 2026-11-20 |
| `assets/mhera/textures/items/battery/re_battery_1.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/battery/re_battery_1.png` | 2026-11-20 |
| `assets/mhera/textures/items/battery/re_battery_2.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/battery/re_battery_2.png` | 2026-11-20 |
| `assets/mhera/textures/items/battery/re_battery_3.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/battery/re_battery_3.png` | 2026-11-20 |
| `assets/mhera/textures/items/battery/re_battery_4.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/battery/re_battery_4.png` | 2026-11-20 |
| `assets/mhera/textures/items/cable/copper_cable_0.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/cable/copper_cable_0.png` | 2026-11-20 |
| `assets/mhera/textures/items/cable/copper_cable_1.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/cable/copper_cable_1.png` | 2026-11-20 |
| `assets/mhera/textures/items/cable/tin_cable_0.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/cable/tin_cable_0.png` | 2026-11-20 |
| `assets/mhera/textures/items/cable/tin_cable_1.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/cable/tin_cable_1.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/circuit.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/circuit.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/rubber.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/rubber.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/casing/tin.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/casing/tin.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/crushed/copper.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/crushed/copper.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/crushed/tin.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/crushed/tin.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/bronze.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/bronze.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/coal.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/coal.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/iron.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/iron.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/ingot/bronze.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/ingot/bronze.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/ingot/tin.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/ingot/tin.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/copper.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/plate/copper.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/iron.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/plate/iron.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/tin.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/plate/tin.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/raw/tin.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/raw/tin.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/resin.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/resin.png` | 2026-11-20 |
| `assets/mhera/textures/items/tool/bronze_pickaxe.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/tool/bronze_pickaxe.png` | 2026-11-20 |
| `assets/mhera/textures/items/tool/cutter.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/tool/cutter.png` | 2026-11-20 |
| `assets/mhera/textures/items/tool/forge_hammer.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 原创 32×32 双平面锻造锤，横向钢锤头、柄箍与直木柄 | 2026-12-01 |
| `assets/mhera/textures/items/tool/treetap.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/tool/treetap.png` | 2026-11-20 |
| `assets/mhera/textures/items/tool/rubber_bark_blade.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/models/armor/bronze_layer_1.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创装备纹理包（bronze_layer_1.png） | 2026-11-20 |
| `assets/mhera/textures/models/armor/bronze_layer_2.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创装备纹理包（bronze_layer_2.png） | 2026-11-20 |

## 运输与储罐批次（2026-11-20）

颜色派生图按项目原创素材的运行时着色台账逐像素相乘，保留透明度；原创 PNG 与颜色派生图统一沿用 CC BY-SA 4.0 许可。

| resource_path | status | author | license | source | date |
|---|---|---|---|---|---|
| `assets/mhera/textures/blocks/bronze_tank_cap.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/bronze_tank_cap.png` | 2026-12-08 |
| `assets/mhera/textures/blocks/bronze_tank_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/bronze_tank_side.png` | 2026-12-08 |
| `assets/mhera/textures/blocks/iron_tank_cap.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/iron_tank_cap.png` | 2026-12-08 |
| `assets/mhera/textures/blocks/iron_tank_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/iron_tank_side.png` | 2026-12-08 |
| `assets/mhera/textures/blocks/steel_tank_cap.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/steel_tank_cap.png` | 2026-12-08 |
| `assets/mhera/textures/blocks/steel_tank_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/steel_tank_side.png` | 2026-12-08 |
| `assets/mhera/textures/blocks/iridium_tank_cap.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/iridium_tank_cap.png` | 2026-12-08 |
| `assets/mhera/textures/blocks/iridium_tank_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/iridium_tank_side.png` | 2026-12-08 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_tank_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/machine/fluid/fluid_tank_bottom.png` | 2026-12-08 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_tank_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/machine/fluid/fluid_tank_side.png` | 2026-12-08 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_tank_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/machine/fluid/fluid_tank_top.png` | 2026-12-08 |
| `assets/mhera/textures/blocks/machine/fluid/tank_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/tank_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/tank_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/transport/bronze/pipe_large.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/transport/pipe_large.png，逐像素乘色 #AE5111` | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/bronze/pipe_medium.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/transport/pipe_medium.png，逐像素乘色 #AE5111` | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/bronze/pipe_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/transport/pipe_side.png，逐像素乘色 #AE5111` | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/bronze/pipe_small.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/transport/pipe_small.png，逐像素乘色 #AE5111` | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/bronze/pipe_tiny.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/transport/pipe_tiny.png，逐像素乘色 #AE5111` | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/pipe_large.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/transport/pipe_large.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/pipe_medium.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/transport/pipe_medium.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/pipe_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/transport/pipe_side.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/pipe_small.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/transport/pipe_small.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/pipe_tiny.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/transport/pipe_tiny.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/steel/pipe_large.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/transport/pipe_large.png，逐像素乘色 #808080` | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/steel/pipe_medium.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/transport/pipe_medium.png，逐像素乘色 #808080` | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/steel/pipe_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/transport/pipe_side.png，逐像素乘色 #808080` | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/steel/pipe_small.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/transport/pipe_small.png，逐像素乘色 #808080` | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/steel/pipe_tiny.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/blocks/transport/pipe_tiny.png，逐像素乘色 #808080` | 2026-11-20 |
| `assets/mhera/textures/items/cover/pump_background.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/items/cover/pump_background.png` | 2026-11-20 |
| `assets/mhera/textures/items/cover/pump_foreground.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/items/cover/pump_foreground.png` | 2026-11-20 |
| `assets/mhera/textures/items/cover/pump_foreground_lv.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/items/cover/pump_foreground.png，逐像素乘色 #00FF00` | 2026-11-20 |
| `assets/mhera/textures/items/cover/pump_foreground_mv.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/items/cover/pump_foreground.png，逐像素乘色 #FFFF00` | 2026-11-20 |
| `assets/mhera/textures/items/resource/casing/bronze.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/items/resource/casing/bronze.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/casing/gold.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/items/resource/casing/gold.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/casing/steel.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/items/resource/casing/steel.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/ingot/steel.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/items/resource/ingot/steel.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/bronze.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/items/resource/plate/bronze.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/gold.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/items/resource/plate/gold.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/steel.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/items/resource/plate/steel.png` | 2026-11-20 |
| `assets/mhera/textures/items/tool/crowbar.png` | new | Machinera 项目 | CC BY-SA 4.0 | `assets/mhera/textures/items/tool/crowbar.png` | 2026-11-20 |
| `assets/mhera/textures/items/tool/wrench.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 原创 32×32 青铜直柄开口扳手，窄柄脊线及柄尾挂孔 | 2026-12-01 |

## 扩展储电和电缆批次（2026-11-20）

| resource_path | status | author | license | source | date |
|---|---|---|---|---|---|
| `assets/mhera/textures/blocks/wiring/cable/detector_cable_0.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/detector_cable_0.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/detector_cable_0_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/detector_cable_0_active.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_white.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/glass_cable_0_white.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_0.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/gold_cable_0.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_black.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/gold_cable_1_black.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_black.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/gold_cable_2_black.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_0.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/iron_cable_0.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_black.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/iron_cable_1_black.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_black.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/iron_cable_2_black.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_black.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/iron_cable_3_black.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/splitter_cable_0.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/splitter_cable_0.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/splitter_cable_0_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/blocks/wiring/cable/splitter_cable_0_active.png` | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/storage/cesu_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/cesu_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/cesu_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/cesu_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/mfe_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/mfe_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/mfe_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/mfe_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/mfsu_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/mfsu_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/mfsu_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/items/cable/detector_cable.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/cable/detector_cable.png` | 2026-11-20 |
| `assets/mhera/textures/items/cable/glass_cable.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/cable/glass_cable.png` | 2026-11-20 |
| `assets/mhera/textures/items/cable/gold_cable_0.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/cable/gold_cable_0.png` | 2026-11-20 |
| `assets/mhera/textures/items/cable/gold_cable_1.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/cable/gold_cable_1.png` | 2026-11-20 |
| `assets/mhera/textures/items/cable/gold_cable_2.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/cable/gold_cable_2.png` | 2026-11-20 |
| `assets/mhera/textures/items/cable/iron_cable_0.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/cable/iron_cable_0.png` | 2026-11-20 |
| `assets/mhera/textures/items/cable/iron_cable_1.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/cable/iron_cable_1.png` | 2026-11-20 |
| `assets/mhera/textures/items/cable/iron_cable_2.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/cable/iron_cable_2.png` | 2026-11-20 |
| `assets/mhera/textures/items/cable/iron_cable_3.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/cable/iron_cable_3.png` | 2026-11-20 |
| `assets/mhera/textures/items/cable/splitter_cable.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/cable/splitter_cable.png` | 2026-11-20 |
| `assets/mhera/textures/items/cell/empty_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/cell/empty_cell.png` | 2026-11-20 |

## 被动加工材料批次（2026-11-20）

| resource_path | status | author | license | source | date |
|---|---|---|---|---|---|
| `assets/mhera/textures/items/crafting/advanced_circuit.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/advanced_circuit.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/alloy.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/alloy.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/ashes.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/ashes.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/bio_chaff.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/bio_chaff.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/carbon_fibre.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/carbon_fibre.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/carbon_mesh.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/carbon_mesh.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/carbon_plate.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/carbon_plate.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/cf_powder.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/cf_powder.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/clay.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/clay.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/coal_ball.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/coal_ball.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/coal_block.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/coal_block.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/coal_chunk.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/coal_chunk.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/coal_fuel.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/coal_fuel.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/coil.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/coil.png` | 2026-11-20 |
| `assets/mhera/textures/items/coin.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/coin.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/coke.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/coke.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/compressed_hydrated_coal.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/compressed_hydrated_coal.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/compressed_plants.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/compressed_plants.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/copper_boiler.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/copper_boiler.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/casing/copper.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/casing/copper.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/copper.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/copper.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/ingot/copper.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/ingot/copper.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/crushed/gold.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/crushed/gold.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/crushed/iron.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/crushed/iron.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/crushed/lead.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/crushed/lead.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/crushed/silver.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/crushed/silver.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/crushed/uranium.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/crushed/uranium.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/dense_bronze.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/plate/dense_bronze.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/dense_copper.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/plate/dense_copper.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/dense_gold.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/plate/dense_gold.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/dense_iron.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/plate/dense_iron.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/dense_lapis.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/plate/dense_lapis.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/dense_lead.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/plate/dense_lead.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/dense_obsidian.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/plate/dense_obsidian.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/dense_steel.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/plate/dense_steel.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/dense_tin.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/plate/dense_tin.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/diamond.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/diamond.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/electric_motor.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/electric_motor.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/emerald.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/emerald.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/ender_pearl.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/ender_pearl.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/energium.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/energium.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/gold.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/gold.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/heat_conductor.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/heat_conductor.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/tin_hydrated.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理，已随湿锡粉移除，仅保留署名 | 2026-11-20 |
| `assets/mhera/textures/items/crafting/industrial_diamond.png` | new | Machinera 项目 | CC BY-SA 4.0 | 按用户提供的轮廓参考，以 ImageGen 起稿后手工重绘 16×16 像素纹理 | 2026-12-09 |
| `assets/mhera/textures/items/crafting/iridium.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/iridium.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/iridium_ore.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/iridium_ore.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/iridium_shard.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/iridium_shard.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/casing/iron.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/casing/iron.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/lapis.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/lapis.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/lapis.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/plate/lapis.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/casing/lead.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/casing/lead.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/lead.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/lead.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/ingot/lead.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/ingot/lead.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/lead.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/plate/lead.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/lithium.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/lithium.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/ingot/mixed_metal.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/ingot/mixed_metal.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/mox.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/nuclear/mox.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/mox_pellet.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/nuclear/mox_pellet.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/netherrack.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/netherrack.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/obsidian.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/obsidian.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/plate/obsidian.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/plate/obsidian.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/pellet.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/pellet.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/plant_ball.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/plant_ball.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/plutonium.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/nuclear/plutonium.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/power_unit.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/power_unit.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/purified/copper.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/purified/copper.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/purified/gold.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/purified/gold.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/purified/iron.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/purified/iron.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/purified/lead.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/purified/lead.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/purified/silver.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/purified/silver.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/purified/tin.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/purified/tin.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/purified/uranium.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/purified/uranium.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/raw/lead.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/raw/lead.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/raw/uranium.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/raw/uranium.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/ingot/refined_iron.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/ingot/refined_iron.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/scrap.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/scrap.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/silicon_dioxide.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/silicon_dioxide.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/silver.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/silver.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/ingot/silver.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/ingot/silver.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/slag.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/slag.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/small_bronze.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/small_bronze.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/small_copper.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/small_copper.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/small_diamond.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/small_diamond.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/small_emerald.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/small_emerald.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/small_gold.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/small_gold.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/small_iron.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/small_iron.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/small_lapis.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/small_lapis.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/small_lead.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/small_lead.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/small_lithium.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/small_lithium.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/small_obsidian.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/small_obsidian.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/small_plutonium.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/nuclear/small_plutonium.png` | 2026-11-20 |
| `assets/mhera/textures/items/crafting/small_power_unit.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/crafting/small_power_unit.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/small_silver.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/small_silver.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/small_sulfur.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/small_sulfur.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/small_tin.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/small_tin.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/small_uranium_235.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/nuclear/small_uranium_235.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/small_uranium_238.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/nuclear/small_uranium_238.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/stone.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/stone.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/sulfur.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/sulfur.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/dust/tin.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/dust/tin.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/uranium.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/nuclear/uranium.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/uranium_235.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/nuclear/uranium_235.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/uranium_238.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/nuclear/uranium_238.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/ingot/uranium.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/ingot/uranium.png` | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/uranium_pellet.png` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创纹理包：`assets/mhera/textures/items/resource/nuclear/uranium_pellet.png` | 2026-11-20 |
| `assets/mhera/textures/armor/jetpack_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/capacitor_empty.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/capacitor_full.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/capacitor_has_energy.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/capacitor_has_room.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/charge_empty.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/charge_full.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/charge_partial.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/discharge_empty.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/discharge_full.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/discharge_partial.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/energy_flowing.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/energy_not_flowing.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/full_heat.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/has_fuel.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/has_scrap.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/no_fuel.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/no_full_heat.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/no_scrap.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/not_working.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/bcTrigger/working.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/foam.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/reinforced_foam.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_black.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_black_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_blue_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_brown.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_brown_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_cyan.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_cyan_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_gray_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_green.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_green_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_light_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_light_blue_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_light_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_light_gray_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_lime.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_lime_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_magenta.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_magenta_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_orange.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_orange_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_pink.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_pink_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_purple.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_purple_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_red.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_red_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_white.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_white_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_yellow.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/cf/wall_yellow_smooth.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/acacia_sapling_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/acacia_sapling_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/acacia_sapling_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/acacia_sapling_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/acacia_sapling_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/aurelia_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/aurelia_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/aurelia_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/aurelia_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/aurelia_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/beetroots_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/beetroots_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/beetroots_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/beetroots_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/birch_sapling_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/birch_sapling_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/birch_sapling_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/birch_sapling_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/birch_sapling_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/blackthorn_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/blackthorn_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/blackthorn_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/blackthorn_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/blazereed_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/blazereed_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/blazereed_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/blazereed_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/bobs_yer_uncle_ranks_berries_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/bobs_yer_uncle_ranks_berries_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/bobs_yer_uncle_ranks_berries_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/bobs_yer_uncle_ranks_berries_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/brown_mushroom_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/brown_mushroom_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/brown_mushroom_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/carrots_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/carrots_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/carrots_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/carrots_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/cocoa_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/cocoa_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/cocoa_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/cocoa_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/corium_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/corium_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/corium_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/corium_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/corpse_plant_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/corpse_plant_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/corpse_plant_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/corpse_plant_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/creeper_weed_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/creeper_weed_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/creeper_weed_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/creeper_weed_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/cyazint_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/cyazint_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/cyazint_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/cyazint_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/cyprium_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/cyprium_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/cyprium_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/cyprium_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/dandelion_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/dandelion_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/dandelion_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/dandelion_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/dark_oak_sapling_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/dark_oak_sapling_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/dark_oak_sapling_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/dark_oak_sapling_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/dark_oak_sapling_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/diareed_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/diareed_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/diareed_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/diareed_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/eating_plant_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/eating_plant_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/eating_plant_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/eating_plant_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/eating_plant_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/eating_plant_5.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/egg_plant_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/egg_plant_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/egg_plant_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/ender_blossom_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/ender_blossom_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/ender_blossom_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/ender_blossom_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/ferru_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/ferru_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/ferru_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/ferru_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/flax_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/flax_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/flax_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/flax_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/infested_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/infested_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/infested_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/infested_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/infested_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/jungle_sapling_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/jungle_sapling_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/jungle_sapling_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/jungle_sapling_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/jungle_sapling_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/meat_rose_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/meat_rose_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/meat_rose_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/meat_rose_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/melon_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/melon_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/melon_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/melon_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/milk_wart_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/milk_wart_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/milk_wart_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/nether_wart_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/nether_wart_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/nether_wart_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/oak_sapling_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/oak_sapling_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/oak_sapling_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/oak_sapling_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/oak_sapling_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/oil_berries_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/oil_berries_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/oil_berries_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/plumbiscus_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/plumbiscus_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/plumbiscus_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/plumbiscus_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/poppy_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/poppy_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/poppy_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/poppy_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/potato_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/potato_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/potato_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/potato_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/pumpkin_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/pumpkin_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/pumpkin_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/pumpkin_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/red_mushroom_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/red_mushroom_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/red_mushroom_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/red_wheat_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/red_wheat_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/red_wheat_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/red_wheat_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/red_wheat_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/red_wheat_5.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/red_wheat_6.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/reed_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/reed_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/reed_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/reed_33.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/shining_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/shining_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/shining_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/shining_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/shining_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/slime_plant_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/slime_plant_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/slime_plant_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/slime_plant_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/spidernip_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/spidernip_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/spidernip_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/spidernip_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/spruce_sapling_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/spruce_sapling_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/spruce_sapling_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/spruce_sapling_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/spruce_sapling_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/stagnium_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/stagnium_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/stagnium_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/stagnium_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/stick.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/stick2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/stick_upgraded.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/sticky_reed_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/sticky_reed_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/sticky_reed_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/sticky_reed_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/tearstalks_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/tearstalks_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/tearstalks_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/tearstalks_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/terra_wart_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/terra_wart_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/terra_wart_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/tulip_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/tulip_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/tulip_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/tulip_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/venomilia_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/venomilia_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/venomilia_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/venomilia_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/venomilia_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/venomilia_5.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/weed_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/weed_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/weed_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/weed_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/weed_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/wheat_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/wheat_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/wheat_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/wheat_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/wheat_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/wheat_5.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/wheat_6.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/wheat_7.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/withereed_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/withereed_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/withereed_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/crop/withereed_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/explosive/dynamite.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/explosive/dynamite_remote.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/explosive/itnt_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/explosive/itnt_sides.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/explosive/itnt_top.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/explosive/nuke_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/explosive/nuke_sides.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/explosive/nuke_top.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/fence_iron.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/coolant_flow.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/coolant_flow.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | 按对应纹理的游戏播放参数编制帧序和帧时 | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/coolant_still.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/coolant_still.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | 按对应纹理的游戏播放参数编制帧序和帧时 | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/fluid_2_still.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/fluid_2_still.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | 按对应纹理的游戏播放参数编制帧序和帧时 | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/fluid_3_still.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/fluid_3_still.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | 按对应纹理的游戏播放参数编制帧序和帧时 | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/fluid_flow.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/fluid_flow.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | 按对应纹理的游戏播放参数编制帧序和帧时 | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/fluid_still.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/fluid_still.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | 按对应纹理的游戏播放参数编制帧序和帧时 | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/fluid_water_flow.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/fluid_water_flow.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | 按对应纹理的游戏播放参数编制帧序和帧时 | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/fluid_water_still.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/fluid_water_still.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | 按对应纹理的游戏播放参数编制帧序和帧时 | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/hot_coolant_flow.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/hot_coolant_flow.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | 按对应纹理的游戏播放参数编制帧序和帧时 | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/hot_coolant_still.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/hot_coolant_still.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | 按对应纹理的游戏播放参数编制帧序和帧时 | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/pahoehoe_lava_still.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/pahoehoe_lava_still.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | 按对应纹理的游戏播放参数编制帧序和帧时 | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/uu_matter_flow.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/uu_matter_flow.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | 按对应纹理的游戏播放参数编制帧序和帧时 | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/uu_matter_still.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/fluid/uu_matter_still.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | 按对应纹理的游戏播放参数编制帧序和帧时 | 2026-11-20 |
| `assets/mhera/textures/blocks/general/machine_top.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/generator/electric/creative_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/creative_generator_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/creative_generator_side_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/creative_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/geo_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/geo_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/geo_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/geo_generator_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/geo_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/kinetic_generator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/kinetic_generator_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/kinetic_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/kinetic_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/kinetic_generator_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/kinetic_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/rt_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/rt_generator_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/rt_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/rt_generator_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/semifluid_generator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/semifluid_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/semifluid_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/semifluid_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/semifluid_generator_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/semifluid_generator_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/semifluid_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/solar_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/solar_generator_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/solar_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/stirling_generator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/stirling_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/stirling_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/stirling_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/stirling_generator_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/stirling_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/water_generator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/water_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/water_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/water_generator_left.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/water_generator_right.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/water_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/wind_generator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/wind_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/wind_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/wind_generator_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/wind_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/electric_heat_generator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/electric_heat_generator_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/electric_heat_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/electric_heat_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/electric_heat_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/electric_heat_generator_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/electric_heat_generator_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/electric_heat_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/electric_heat_generator_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/fluid_heat_generator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/fluid_heat_generator_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/fluid_heat_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/fluid_heat_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/fluid_heat_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/fluid_heat_generator_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/fluid_heat_generator_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/fluid_heat_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/rt_heat_generator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/rt_heat_generator_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/rt_heat_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/rt_heat_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/rt_heat_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/rt_heat_generator_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/rt_heat_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/rt_heat_generator_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/solid_heat_generator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/solid_heat_generator_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/solid_heat_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/solid_heat_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/solid_heat_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/solid_heat_generator_left.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/solid_heat_generator_left_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/solid_heat_generator_right.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/solid_heat_generator_right_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/solid_heat_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/electric_kinetic_generator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/electric_kinetic_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/electric_kinetic_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/electric_kinetic_generator_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/electric_kinetic_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/manual_kinetic_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/manual_kinetic_generator_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/manual_kinetic_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/steam_kinetic_generator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/steam_kinetic_generator_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/steam_kinetic_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/steam_kinetic_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/steam_kinetic_generator_left_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/steam_kinetic_generator_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/steam_kinetic_generator_right_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/steam_kinetic_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/stirling_kinetic_generator_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/stirling_kinetic_generator_bottomtop_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/stirling_kinetic_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/stirling_kinetic_generator_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/stirling_kinetic_generator_leftrightback_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/water_kinetic_generator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/water_kinetic_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/water_kinetic_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/water_kinetic_generator_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/water_kinetic_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/wind_kinetic_generator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/wind_kinetic_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/wind_kinetic_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/wind_kinetic_generator_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/wind_kinetic_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/reactor/nuclear_reactor_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/reactor/nuclear_reactor_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/reactor/nuclear_reactor_leftrightback_active.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/generator/reactor/nuclear_reactor_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/reactor/nuclear_reactor_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/reactor/reactor_access_hatch.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/generator/reactor/reactor_chamber_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/reactor/reactor_chamber_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/reactor/reactor_chamber_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/reactor/reactor_fluid_port.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/generator/reactor/reactor_redstone_port.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/generator/reactor/reactor_vessel.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/generator/reactor/reactor_vessel_plain.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/iridium_storage_box.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/iron_scaffold_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/iron_scaffold_sides.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/machine/chunk_loader_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/chunk_loader_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/chunk_loader_side_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/chunk_loader_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/condenser_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/condenser_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/condenser_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/condenser_frontback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/condenser_left_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/condenser_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/condenser_right_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/condenser_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/condenser_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_bottler_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_bottler_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_bottler_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_bottler_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_bottler_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_bottler_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_bottler_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_distributor_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_distributor_bottomtop_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_distributor_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_distributor_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_distributor_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_distributor_leftrightback_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_regulator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_regulator_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_regulator_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_regulator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_regulator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_regulator_left_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_regulator_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_regulator_right_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/liquid_heat_exchanger_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/liquid_heat_exchanger_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/liquid_heat_exchanger_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/liquid_heat_exchanger_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/liquid_heat_exchanger_left_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/liquid_heat_exchanger_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/liquid_heat_exchanger_right_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/liquid_heat_exchanger_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/pump_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/pump_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/pump_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/pump_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/pump_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/pump_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/pump_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/solar_distiller_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/solar_distiller_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/solar_distiller_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/steam_generator_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/steam_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/steam_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/steam_generator_frontback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/steam_generator_left_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/steam_generator_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/steam_generator_right_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/steam_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/weighted_fluid_distributor_in.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/weighted_fluid_distributor_out.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/industrial_workbench_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/industrial_workbench_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/industrial_workbench_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/industrial_workbench_left.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/industrial_workbench_right.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/industrial_workbench_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/item_buffer_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/item_buffer_frontback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/item_buffer_left.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/item_buffer_right.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/luminator.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/machine/misc/luminator_active.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/machine/misc/magnetizer_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/magnetizer_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/magnetizer_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/rci_lzh_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/rci_lzh_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/rci_lzh_sides_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/rci_rsh_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/rci_rsh_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/rci_rsh_sides_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_left.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_right.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/teleporter_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/teleporter_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/teleporter_sides_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/teleporter_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/teleporter_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/terraformer_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/terraformer_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/terraformer_sides_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/terraformer_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/tesla_coil_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/tesla_coil_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/weighted_item_distributor_in.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/weighted_item_distributor_out.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/blast_furnace_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/blast_furnace_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/blast_furnace_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/blast_furnace_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/blast_furnace_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/blast_furnace_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/blast_furnace_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/block_cutter_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/block_cutter_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/block_cutter_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/block_cutter_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/block_cutter_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/block_cutter_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/centrifuge_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/centrifuge_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/centrifuge_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/centrifuge_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/centrifuge_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/centrifuge_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/centrifuge_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/centrifuge_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/fermenter_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/fermenter_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/fermenter_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/fermenter_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/fermenter_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/fermenter_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/fermenter_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/fermenter_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/induction_furnace_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/induction_furnace_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/induction_furnace_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/induction_furnace_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/induction_furnace_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/induction_furnace_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/metal_former_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/metal_former_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/metal_former_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/metal_former_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/metal_former_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/metal_former_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/ore_washing_plant_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/ore_washing_plant_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/ore_washing_plant_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/ore_washing_plant_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/ore_washing_plant_left.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/ore_washing_plant_left_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/ore_washing_plant_right.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/ore_washing_plant_right_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/ore_washing_plant_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/canner_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/canner_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/canner_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/canner_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/canner_left_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/canner_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/canner_right_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/canner_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/recycler_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/recycler_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/recycler_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/recycler_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/recycler_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/recycler_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/solid_canner_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/solid_canner_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/solid_canner_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/solid_canner_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/solid_canner_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/advanced_miner_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/advanced_miner_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/advanced_miner_bottom_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/advanced_miner_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/advanced_miner_frontback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/advanced_miner_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/advanced_miner_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/advanced_miner_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/crop_harvester_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/crop_harvester_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/crop_harvester_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/cropmatron_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/cropmatron_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/cropmatron_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/cropmatron_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/cropmatron_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/cropmatron_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/miner_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/miner_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/miner_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/miner_bottom_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/miner_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/miner_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/miner_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/miner_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/miner_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/mining_pipe.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/machine/resource/mining_pipe_tip.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/machine/uu/mass_fabricator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/mass_fabricator_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/mass_fabricator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/mass_fabricator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/mass_fabricator_left.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/mass_fabricator_left_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/mass_fabricator_right.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/mass_fabricator_right_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/mass_fabricator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/matter_generator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/matter_generator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/matter_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/matter_generator_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/matter_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/pattern_storage_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/pattern_storage_frontback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/pattern_storage_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/pattern_storage_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_left.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_left_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_right.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_right_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/scanner_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/scanner_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/scanner_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/scanner_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/scanner_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/uu_assembly_bench_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/uu_assembly_bench_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/uu_assembly_bench_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/personal/energy_o_mat_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/personal/energy_o_mat_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/personal/energy_o_mat_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/personal/energy_o_mat_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/personal/personal_chest_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创保险箱像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/personal/personal_chest_case_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/personal/personal_chest_case_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创保险箱像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/personal/personal_chest_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创保险箱像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/personal/personal_chest_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创保险箱像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/personal/personal_chest_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创保险箱像素稿 `tools/art/MachineSprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/personal/trade_o_mat_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/personal/trade_o_mat_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/personal/trade_o_mat_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/personal/trade_o_mat_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/personal/trading_terminal_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/personal/trading_terminal_front.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/personal/trading_terminal_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/personal/trading_terminal_top.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/personal/wireless_trade_o_mat_side.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/raw_lead_block.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/reinforced_door_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/reinforced_door_top.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/reinforced_glass.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/reinforced_iron_scaffold_sides.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/reinforced_wood_scaffold_sides.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resin_sheet.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/advanced_machine.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/basalt.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/bronze_block.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/copper_block.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/copper_ore.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/lead_block.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/ore/deepslate_lead_ore.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创矿石像素稿，按深板岩色板重绘岩纹与矿粒边缘 | 2026-12-17 |
| `assets/mhera/textures/blocks/resource/ore/deepslate_uranium_ore.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创矿石像素稿，按深板岩色板重绘岩纹与矿粒边缘 | 2026-12-17 |
| `assets/mhera/textures/blocks/resource/ore/lead_ore.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创矿石像素稿，按石头色板重绘岩纹与矿粒边缘 | 2026-12-17 |
| `assets/mhera/textures/blocks/resource/ore/raw_lead_block.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/ore/raw_tin_block.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/ore/raw_uranium_block.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/ore/uranium_ore.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创矿石像素稿，按石头色板重绘岩纹与矿粒边缘 | 2026-12-17 |
| `assets/mhera/textures/blocks/resource/reinforced_stone.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/rubber/door_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/resource/rubber/door_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/resource/rubber/planks.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/resource/rubber/trapdoor.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/resource/silver_block.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/steel_block.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/stripped_rubber_log.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/resource/stripped_rubber_log_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/blocks/resource/tin_block.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/uranium_block_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/resource/uranium_block_sides.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/rubber_sheet.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/steam/coke_kiln.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/steam/coke_kiln_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/steam/coke_kiln_grate.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/steam/coke_kiln_hatch.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/steam/refractory_bricks.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/storage_box.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/storage_box/bronze_bottom.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.5 手工绘制 16×16 储物箱纹理 | 2026-11-22 |
| `assets/mhera/textures/blocks/storage_box/bronze_side.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.5 手工绘制 16×16 储物箱纹理 | 2026-11-22 |
| `assets/mhera/textures/blocks/storage_box/bronze_top.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.5 手工绘制 16×16 储物箱纹理 | 2026-11-22 |
| `assets/mhera/textures/blocks/storage_box/iron_bottom.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.5 手工绘制 16×16 储物箱纹理 | 2026-11-22 |
| `assets/mhera/textures/blocks/storage_box/iron_side.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.5 手工绘制 16×16 储物箱纹理 | 2026-11-22 |
| `assets/mhera/textures/blocks/storage_box/iron_top.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.5 手工绘制 16×16 储物箱纹理 | 2026-11-22 |
| `assets/mhera/textures/blocks/storage_box/steel_bottom.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.5 手工绘制 16×16 储物箱纹理 | 2026-11-22 |
| `assets/mhera/textures/blocks/storage_box/steel_side.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.5 手工绘制 16×16 储物箱纹理 | 2026-11-22 |
| `assets/mhera/textures/blocks/storage_box/steel_top.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.5 手工绘制 16×16 储物箱纹理 | 2026-11-22 |
| `assets/mhera/textures/blocks/storage_box/wooden_bottom.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.5 手工绘制 16×16 储物箱纹理 | 2026-11-22 |
| `assets/mhera/textures/blocks/storage_box/wooden_side.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.5 手工绘制 16×16 储物箱纹理 | 2026-11-22 |
| `assets/mhera/textures/blocks/storage_box/wooden_top.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.5 手工绘制 16×16 储物箱纹理 | 2026-11-22 |
| `assets/mhera/textures/blocks/storage_box_old.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/pipe_large_old.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/pipe_medium_old.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/pipe_side_old.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/pipe_small_old.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/transport/pipe_tiny_old.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_black.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_brown.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_cyan.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_green.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_light_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_light_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_lime.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_magenta.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_orange.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_pink.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_purple.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_red.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/glass_cable_0_yellow.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_brown.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_cyan.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_green.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_light_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_light_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_lime.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_magenta.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_orange.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_pink.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_purple.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_red.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_white.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_1_yellow.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_brown.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_cyan.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_green.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_light_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_light_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_lime.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_magenta.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_orange.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_pink.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_purple.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_red.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_white.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/gold_cable_2_yellow.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_brown.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_cyan.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_green.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_light_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_light_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_lime.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_magenta.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_orange.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_pink.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_purple.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_red.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_white.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_1_yellow.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_brown.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_cyan.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_green.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_light_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_light_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_lime.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_magenta.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_orange.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_pink.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_purple.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_red.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_white.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_2_yellow.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_brown.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_cyan.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_green.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_light_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_light_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_lime.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_magenta.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_orange.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_pink.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_purple.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_red.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_white.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/cable/iron_cable_3_yellow.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_batbox_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_batbox_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_batbox_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_batbox_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_batbox_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_batbox_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_cesu_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_cesu_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_cesu_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_cesu_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_cesu_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_cesu_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfe_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfe_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfe_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfe_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfe_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfe_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfe_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfsu_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfsu_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfsu_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfsu_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfsu_left_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfsu_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfsu_right_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfsu_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfsu_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/electrolyzer_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/electrolyzer_leftrightback_active.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wiring/storage/electrolyzer_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/electrolyzer_sides_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/electrolyzer_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/ev_transformer_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/ev_transformer_bottomtop_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/ev_transformer_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/ev_transformer_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/ev_transformer_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/ev_transformer_leftrightback_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/hv_transformer_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/hv_transformer_bottomtop_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/hv_transformer_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/hv_transformer_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/hv_transformer_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/hv_transformer_leftrightback_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/lv_transformer_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/lv_transformer_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/lv_transformer_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/lv_transformer_side_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/mv_transformer_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/mv_transformer_bottomtop_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/mv_transformer_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/mv_transformer_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/mv_transformer_leftrightback.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/transformer/mv_transformer_leftrightback_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wood_scaffold_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/blocks/wood_scaffold_sides.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/entity/boat/boat_carbon.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/entity/boat/boat_electric.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/entity/boat/boat_rubber.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/gui/workshop-layouts.json` | new | Machinera 项目 | CC BY-SA 4.0 | Machinera 原创 GUI 图稿量测与界面布局坐标 | 2026-11-20 |
| `assets/mhera/textures/gui/common.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/gui_canner_classic.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/gui_trading_terminal.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guiadvminer.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guibatchcrafter.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guiblastfurnace.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guiblastfurnacenew.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guiblockcutter.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guibottler.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guicanner.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创重构工业 UI 纹理（双竖向刻度流体槽、储罐互换键与模式面板） | 2026-12-11 |
| `assets/mhera/textures/gui/guichargepadblock.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guichunkloader.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guicokekiln.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/illustrations/coke_kiln_layers.png` | new | Machinera 项目 | CC BY-SA 4.0 | 百科纪元焦炭窑三层俯视图 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guiclassicelectrolyzer.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guimanualkineticgenerator.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guicondenser.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guicontainmentbox.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guicropharvester.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guicropmatron.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guicropmatronold.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guicropnalyzer.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guielectricblock.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guielectricheatgenerator.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guielectrickineticgenerator.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guielectrolyzer.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guienergyomatclosed.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guienergyomatopen.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guifermenter.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guifluiddistributor.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guifluidgenerator.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guifluidheatgenerator.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guifluidregulator.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guiheatsourcefluid.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guiindustrialworkbench.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guiitembuffer.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guikineticgenerator.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guilathe.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guimagnetizer.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guimatter.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guimetalformer.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guiminer.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guinuclearreactor.png` | new | Machinera 项目 | CC BY-SA 4.0 | 核反应堆原生控制面板，tools/art/ReactorPanels.java | 2026-12-17 |
| `assets/mhera/textures/gui/guinuclearreactorfluid.png` | new | Machinera 项目 | CC BY-SA 4.0 | 核反应堆原生控制面板，tools/art/ReactorPanels.java | 2026-12-17 |
| `assets/mhera/textures/gui/guinuke.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guiorewashingplant.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guioverlay.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guipatternstorage.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guireactorfluidport.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guireplicator.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guirtheatgenerator.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guiscanner.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guisolardestiller.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guisolidcanner.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guisolidheatgenerator.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guisortingmachine.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guisteamgenerator.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guisteamkineticgenerator.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guisteamrepressurizer.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guistirlinggenerator.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guistirlingkineticgenerator.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guithermalcentrifuge.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guitoolbox.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guitooleumeter.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guitoolscanner.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guitradeomatclosed.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guitradeomatopen.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guitransfomer.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guiwaterkineticgenerator.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/guiweightedfluiddistributor.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guiweighteditemdistributor.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/guiwindkineticgenerator.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器界面与仪表 `tools/art/WorkshopSprites.java` | 2026-12-17 |
| `assets/mhera/textures/gui/icons/side_access_gear.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.6 手工绘制 16×16 六面权限齿轮图标 | 2026-11-22 |
| `assets/mhera/textures/gui/infobutton.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/overlay/blast_furnace.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/overlay/canner_arrow.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/overlay/induction_furnace_input.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/overlay/induction_furnace_output.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/overlay/pump_arrow.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/overlay/solar_sun.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/scrapboxrecipes.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/gui/side_access.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 六面权限面板、方向指示与通道图标 | 2026-12-15 |
| `assets/mhera/textures/items/36.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/armor/advanced_batpack.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/armor/alloy_chestplate.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/armor/batpack.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/armor/cf_pack.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/armor/energy_pack.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/armor/hazmat_chestplate.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标 | 2026-12-15 |
| `assets/mhera/textures/items/armor/hazmat_helmet.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标 | 2026-12-15 |
| `assets/mhera/textures/items/armor/hazmat_leggings.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标 | 2026-12-15 |
| `assets/mhera/textures/items/armor/jetpack.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/armor/jetpack_electric.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/armor/lappack.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/armor/nano_boots.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标 | 2026-12-15 |
| `assets/mhera/textures/items/armor/nano_chestplate.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标 | 2026-12-15 |
| `assets/mhera/textures/items/armor/nano_helmet.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标 | 2026-12-15 |
| `assets/mhera/textures/items/armor/nano_leggings.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标 | 2026-12-15 |
| `assets/mhera/textures/items/armor/nightvision_goggles.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/armor/quantum_boots.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标底图 | 2026-12-15 |
| `assets/mhera/textures/items/armor/quantum_boots_overlay.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标亮灯层 | 2026-12-15 |
| `assets/mhera/textures/items/armor/quantum_chestplate.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标底图 | 2026-12-15 |
| `assets/mhera/textures/items/armor/quantum_chestplate_overlay.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标亮灯层 | 2026-12-15 |
| `assets/mhera/textures/items/armor/quantum_helmet.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标底图 | 2026-12-15 |
| `assets/mhera/textures/items/armor/quantum_helmet_overlay.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标亮灯层 | 2026-12-15 |
| `assets/mhera/textures/items/armor/quantum_leggings.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标底图 | 2026-12-15 |
| `assets/mhera/textures/items/armor/quantum_leggings_overlay.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标亮灯层 | 2026-12-15 |
| `assets/mhera/textures/items/armor/rubber_boots.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 16×16 装备图标 | 2026-12-15 |
| `assets/mhera/textures/items/armor/solar_helmet.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/armor/static_boots.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/advanced_charging_re_battery_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/advanced_charging_re_battery_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/advanced_charging_re_battery_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/advanced_charging_re_battery_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/advanced_charging_re_battery_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/advanced_re_battery_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/advanced_re_battery_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/advanced_re_battery_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/advanced_re_battery_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/advanced_re_battery_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/charging_energy_crystal_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/charging_energy_crystal_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/charging_energy_crystal_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/charging_energy_crystal_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/charging_energy_crystal_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/charging_lapotron_crystal_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/charging_lapotron_crystal_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/charging_lapotron_crystal_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/charging_lapotron_crystal_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/charging_lapotron_crystal_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/charging_re_battery_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/charging_re_battery_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/charging_re_battery_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/charging_re_battery_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/charging_re_battery_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/energy_crystal_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/energy_crystal_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/energy_crystal_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/energy_crystal_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/energy_crystal_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/lapotron_crystal_0.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/lapotron_crystal_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/lapotron_crystal_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/lapotron_crystal_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/lapotron_crystal_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/battery/single_use_battery.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/boat/broken_rubber_boat.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/boat/carbon_boat.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/boat/electric_boat.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/boat/rubber_boat.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/bucket/biomass.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/fluid_still 与注册流体色 0xB63D7A28 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket/construction_foam.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/fluid_3_still 与注册流体色 0xF4222222 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket/coolant.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/coolant_still 与注册流体色 0xFF145A6A 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket/creosote.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/fluid_still 与注册流体色 0xEC45400C 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket/heavy_water.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/fluid_still 与注册流体色 0xFD4E6FE4 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket/hot_coolant.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/hot_coolant_still 与注册流体色 0xFFB52834 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket/hot_water.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/fluid_water_still 与注册流体色 0xDA46F1F5 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket/pahoehoe_lava.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/pahoehoe_lava_still 与注册流体色 0xFF7B746C 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket/uu_matter.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/uu_matter_still 与注册流体色 0xFF3B0533 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/cell/air_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/bio_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/basic_lava_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.4 沿用项目作者的基础空单元外框，手工绘制 16×16 彩色液面 | 2026-11-21 |
| `assets/mhera/textures/items/cell/basic_water_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.4 沿用项目作者的基础空单元外框，手工绘制 16×16 彩色液面 | 2026-11-21 |
| `assets/mhera/textures/items/cell/biogas_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/biomass_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/cf_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/coal_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/coolant_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/creosote_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 沿用项目通用流体单元外框，逐像素绘制 16×16 杂酚油液面 | 2026-12-01 |
| `assets/mhera/textures/items/cell/distilled_water_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/electrolyzed_water_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/fluid_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/fluid_cell_window.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/heavy_water_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 沿用项目通用流体单元外框，逐像素绘制 16×16 重水液面 | 2026-12-01 |
| `assets/mhera/textures/items/cell/hot_coolant_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/hot_water_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 沿用项目通用流体单元外框，逐像素绘制 16×16 热水液面 | 2026-12-01 |
| `assets/mhera/textures/items/cell/hydrogen_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 沿用项目通用流体单元外框，逐像素绘制 16×16 氢气气体纹样 | 2026-12-01 |
| `assets/mhera/textures/items/cell/lava_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/oxygen_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 沿用项目通用流体单元外框，逐像素绘制 16×16 氧气气体纹样 | 2026-12-01 |
| `assets/mhera/textures/items/cell/pahoehoelava_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/ref_bio_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/ref_coal_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/steam_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/superheated_steam_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/uu_matter_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/cell/water_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/bronze_rotor_blade.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/bronze_shaft.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/carbon_rotor_blade.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/crystal_memory.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/diamond_block_cutting_blade.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/fuel_rod.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/iron_block_cutting_blade.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/iron_rotor_blade.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/iron_shaft.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/jetpack_attachment_plate.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/mfsu_upgrade_kit.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/raw_crystal_memory.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/scrap_box.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/steam_turbine.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/steam_turbine_blade.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/steel_block_cutting_blade.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/steel_rotor_blade.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/steel_shaft.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/tin_can.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crafting/wood_rotor_blade.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crop/bobs_yer_uncle_ranks_berry.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crop/crop_invalid.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crop/crop_seed_bag.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crop/crop_stick.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crop/crop_unknown.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crop/cropnalyzer.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crop/fertilizer.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crop/hydration_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crop/milk_wart.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crop/oil_berry.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crop/terra_wart.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crop/weed.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/crop/weeding_trowel.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/dcp.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/dynamite.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/dynamite_sticky.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/filled_tin_can.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/fuel_can.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/fuel_can_empty.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/iodine_tablet.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/advanced_heat_exchanger.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/advanced_heat_vent.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/component_heat_exchanger.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/component_heat_vent.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/containment_plating.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/fuel_rod/dual_mox.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/fuel_rod/dual_uranium.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/fuel_rod/isotope.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/fuel_rod/lithium.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/fuel_rod/mox.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/fuel_rod/quad_mox.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/fuel_rod/quad_uranium.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/fuel_rod/tritium.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/fuel_rod/uranium.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/heat_exchanger.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/heat_plating.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/heat_storage.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/heat_vent.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/heatpack.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/hex_heat_storage.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/iridium_reflector.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/lzh_condensator.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/neutron_reflector.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/overclocked_heat_vent.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/plating.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/reactor_heat_exchanger.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/reactor_heat_vent.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/rsh_condensator.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/thick_neutron_reflector.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/tri_heat_storage.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/uran_empty_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reactor/uran_enriched_cell.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/reinforced_door.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/resource/iodine.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/depleted_dual_mox.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/depleted_dual_uranium.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/depleted_mox.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/depleted_quad_mox.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/depleted_quad_uranium.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/depleted_uranium.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/resource/nuclear/rtg_pellet.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/resource/uu_matter.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/rotor/bronze_rotor.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/rotor/bronze_rotor_model.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/rotor/carbon_rotor.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/rotor/carbon_rotor_model.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/rotor/iron_rotor.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/rotor/iron_rotor_model.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/rotor/steel_rotor.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/rotor/steel_rotor_model.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/rotor/wood_rotor.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/rotor/wood_rotor_model.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/rubber_door.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/items/rubber_sign.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/textures/items/tfbp/blank.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tfbp/chilling.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tfbp/cultivation.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tfbp/desertification.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tfbp/flatification.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tfbp/irrigation.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tfbp/mushroom.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/attachment_remover.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/attachment_remover_bronze.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/bronze_axe.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/bronze_hoe.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/bronze_shovel.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/bronze_sword.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/containment_box.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/crowbar_body.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/crowbar_body_bronze.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/crowbar_bronze.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/crowbar_handle.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/debug_item.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/advanced_scanner.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/chainsaw.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/diamond_drill.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/drill.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/electric_hoe.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/electric_treetap.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/electric_wrench.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 原创 32×32 电动扳手，钢制开口、橙色电机外壳及嵌入式开关 | 2026-12-01 |
| `assets/mhera/textures/items/tool/electric/iridium_drill.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/mining_laser.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/nano_saber.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/nano_saber/active_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/nano_saber/active_10.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/nano_saber/active_2.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/nano_saber/active_3.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/nano_saber/active_4.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/nano_saber/active_5.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/nano_saber/active_6.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/nano_saber/active_7.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/nano_saber/active_8.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/nano_saber/active_9.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/nano_saber/inactive.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/obscurator.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/obscurator_mask.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/plasma_launcher.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/plasma_launcher.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | 按对应纹理的游戏播放参数编制帧序和帧时 | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/scanner.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/electric/wind_meter.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/foam_sprayer.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/frequency_transmitter.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/meter.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_black.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_brown.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_cyan.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_green.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_light_blue.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_light_gray.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_lime.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_magenta.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_orange.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_pink.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_purple.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_red.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_white.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/painter/painter_yellow.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/remote.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/tool_box.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/tool/tool_box_open.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_ejector.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_ejector_down.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_ejector_east.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_ejector_north.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_ejector_south.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_ejector_up.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_ejector_west.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_fluid_ejector.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_fluid_ejector_down.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_fluid_ejector_east.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_fluid_ejector_north.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_fluid_ejector_south.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_fluid_ejector_up.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_fluid_ejector_west.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_fluid_pulling.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_fluid_pulling_down.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_fluid_pulling_east.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_fluid_pulling_north.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_fluid_pulling_south.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_fluid_pulling_up.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_fluid_pulling_west.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_pulling.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_pulling_down.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_pulling_east.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_pulling_north.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_pulling_south.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_pulling_up.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/advanced_pulling_west.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/ejector.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/ejector_down.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/ejector_east.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/ejector_north.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/ejector_south.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/ejector_up.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/ejector_west.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/energy_storage.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/fluid_ejector.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/fluid_ejector_down.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/fluid_ejector_east.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/fluid_ejector_north.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/fluid_ejector_south.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/fluid_ejector_up.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/fluid_ejector_west.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/fluid_pulling.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/fluid_pulling_down.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/fluid_pulling_east.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/fluid_pulling_north.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/fluid_pulling_south.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/fluid_pulling_up.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/fluid_pulling_west.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/overclocker.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/pulling.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/pulling_down.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/pulling_east.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/pulling_north.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/pulling_south.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/pulling_up.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/pulling_west.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/redstone_inverter.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/remote_interface.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/upgrade/transformer.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/mob_effect/radiation.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/models/armor/advanced_batpack_layer_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/models/armor/batpack_layer_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/models/armor/energy_pack_layer_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/models/armor/solar_helmet_layer_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/models/armor/static_boots_layer_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/models/beam.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/models/laser.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/models/newsafe.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创纹理包，同名 PNG | 2026-11-20 |
| `assets/mhera/textures/items/bucket_contents/air.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/fluid_2_still 与注册流体色 0x5FFDFDFD 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket_contents/biogas.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/fluid_3_still 与注册流体色 0xF4C4B259 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket_contents/distilled_water.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/fluid_water_still 与注册流体色 0xDA4F61F7 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket_contents/hydrogen.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/fluid_2_still 与注册流体色 0x86BDD4D5 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket_contents/oxygen.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/fluid_2_still 与注册流体色 0x86BABFD5 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket_contents/steam.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/fluid_3_still 与注册流体色 0xF4DCDCDC 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket_contents/superheated_steam.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创桶口像素纹理，按 blocks/fluid/fluid_3_still 与注册流体色 0xF4ECF5F5 绘制 | 2026-12-06 |
| `assets/mhera/sounds.json` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/block/nuke/explode.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/generator/generator/loop.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/generator/geothermal/loop.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/generator/nuclear/loop.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/generator/nuclear/power/high.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/generator/nuclear/power/low.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/generator/nuclear/power/medium.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/generator/water/loop.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/generator/wind/loop.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/battery/use.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/chainsaw/idle.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/chainsaw/stop.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/chainsaw/use1.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/chainsaw/use2.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/crowbar/use.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/cutter/use.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/drill/hard.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/drill/idle.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/drill/soft.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/electric/shutdown.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/laser/explosive.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/laser/long_range.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/laser/low_focus.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/laser/scatter.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/laser/shoot.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/nanosaber/idle.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.5 手工设计的低强度扫频与滤波气流，音源脚本 synthesize_audio.py | 2026-11-22 |
| `assets/mhera/sounds/item/nanosaber/power_up.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.5 手工设计的低强度扫频与滤波气流，音源脚本 synthesize_audio.py | 2026-11-22 |
| `assets/mhera/sounds/item/nanosaber/swing1.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.5 手工设计的低强度扫频与滤波气流，音源脚本 synthesize_audio.py | 2026-11-22 |
| `assets/mhera/sounds/item/nanosaber/swing2.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.5 手工设计的低强度扫频与滤波气流，音源脚本 synthesize_audio.py | 2026-11-22 |
| `assets/mhera/sounds/item/nanosaber/swing3.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.5 手工设计的低强度扫频与滤波气流，音源脚本 synthesize_audio.py | 2026-11-22 |
| `assets/mhera/sounds/item/painter/use.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/scanner/use.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/treetap/electric/use.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/treetap/use.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/item/wrench/use.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/canner/operate.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/canner/reverse.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/compressor/operate.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/electrolyzer/loop.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/extractor/operate.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/fabricator/loop.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/fabricator/scrap.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/furnace/electric/loop.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/furnace/electric/start.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/furnace/electric/stop.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/furnace/induction/loop.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/furnace/induction/start.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/furnace/induction/stop.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/furnace/iron/operate.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/interrupt1.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/macerator/operate.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/miner/operate.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/o_mat/operate.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/overload.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/pump/operate.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/recycler/operate.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/teleporter/charge.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/teleporter/use.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/sounds/machine/terraformer/loop.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 独立工业音效合成，音源脚本 synthesize_audio.py | 2026-11-20 |
| `assets/mhera/textures/entity/equipment/humanoid/alloy.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创装备纹理包（alloy_layer_1.png），适配 mhera 装备路径 | 2026-11-20 |
| `assets/mhera/textures/entity/equipment/humanoid/hazmat.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 头盔、胸甲与靴子穿戴贴图 | 2026-12-15 |
| `assets/mhera/textures/entity/equipment/humanoid/nano.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 头盔、胸甲与靴子穿戴贴图 | 2026-12-15 |
| `assets/mhera/textures/entity/equipment/humanoid/night_vision.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创装备纹理包（night_vision_layer_1.png），适配 mhera 装备路径 | 2026-11-20 |
| `assets/mhera/textures/entity/equipment/humanoid/quantum.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 头盔、胸甲与靴子穿戴贴图 | 2026-12-15 |
| `assets/mhera/textures/entity/equipment/humanoid/quantum_overlay.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 头盔、胸甲与靴子穿戴亮灯层 | 2026-12-15 |
| `assets/mhera/textures/entity/equipment/humanoid/solar_helmet.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创装备纹理包（solar_1.png），适配 mhera 装备路径 | 2026-11-20 |
| `assets/mhera/textures/entity/equipment/humanoid/static_boots.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创装备纹理包（static_boots_layer_1.png），适配 mhera 装备路径 | 2026-11-20 |
| `assets/mhera/textures/entity/equipment/humanoid_leggings/hazmat.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 护腿穿戴贴图 | 2026-12-15 |
| `assets/mhera/textures/entity/equipment/humanoid_leggings/nano.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 护腿穿戴贴图 | 2026-12-15 |
| `assets/mhera/textures/entity/equipment/humanoid_leggings/quantum.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 护腿穿戴贴图 | 2026-12-15 |
| `assets/mhera/textures/entity/equipment/humanoid_leggings/quantum_overlay.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 护腿穿戴亮灯层 | 2026-12-15 |
| `assets/mhera/textures/models/armor/alloy_layer_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创装备纹理包（alloy_layer_1.png），适配 mhera 装备路径 | 2026-11-20 |
| `assets/mhera/textures/models/armor/hazmat_layer_1.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 头盔、胸甲与靴子穿戴贴图 | 2026-12-15 |
| `assets/mhera/textures/models/armor/hazmat_layer_2.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 护腿穿戴贴图 | 2026-12-15 |
| `assets/mhera/textures/models/armor/nano_layer_1.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 头盔、胸甲与靴子穿戴贴图 | 2026-12-15 |
| `assets/mhera/textures/models/armor/nano_layer_2.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 护腿穿戴贴图 | 2026-12-15 |
| `assets/mhera/textures/models/armor/night_vision_layer_1.png` | new | Machinera 项目 | CC BY-SA 4.0（项目登记） | Machinera 原创装备纹理包（night_vision_layer_1.png），适配 mhera 装备路径 | 2026-11-20 |
| `assets/mhera/textures/models/armor/quantum_layer_1.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 头盔、胸甲与靴子穿戴贴图 | 2026-12-15 |
| `assets/mhera/textures/models/armor/quantum_layer_1_overlay.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 头盔、胸甲与靴子穿戴亮灯层 | 2026-12-15 |
| `assets/mhera/textures/models/armor/quantum_layer_2.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 护腿穿戴贴图 | 2026-12-15 |
| `assets/mhera/textures/models/armor/quantum_layer_2_overlay.png` | new | Machinera 项目 | CC BY-SA 4.0 | 参考本模组原有配色，以 ImageGen 起稿后逐像素重绘 128×64 护腿穿戴亮灯层 | 2026-12-15 |
| `assets/mhera/equipment/alloy.json` | new | Machinera 项目 | CC BY-SA 4.0 | 本项目编写的原生装备图层索引 | 2026-11-20 |
| `assets/mhera/models/block/coke_kiln_frame.json` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.5 手工编写的成形焦炉钢箍几何，使用已登记的钢块材质 | 2026-11-22 |
| `assets/mhera/equipment/hazmat.json` | new | Machinera 项目 | CC BY-SA 4.0 | 本项目编写的原生装备图层索引 | 2026-11-20 |
| `assets/mhera/equipment/nano.json` | new | Machinera 项目 | CC BY-SA 4.0 | 本项目编写的原生装备图层索引 | 2026-11-20 |
| `assets/mhera/equipment/night_vision.json` | new | Machinera 项目 | CC BY-SA 4.0 | 本项目编写的原生装备图层索引 | 2026-11-20 |
| `assets/mhera/equipment/quantum.json` | new | Machinera 项目 | CC BY-SA 4.0 | 本项目编写的原生装备图层索引 | 2026-11-20 |
| `assets/mhera/equipment/solar_helmet.json` | new | Machinera 项目 | CC BY-SA 4.0 | 本项目编写的原生装备图层索引 | 2026-11-20 |
| `assets/mhera/equipment/static_boots.json` | new | Machinera 项目 | CC BY-SA 4.0 | 本项目编写的原生装备图层索引 | 2026-11-20 |
| `assets/mhera/textures/entity/signs/rubber.png` | new | Machinera 项目 | CC BY-SA 4.0 | 橡胶树与木作，空白画布原创像素画 | 2026-12-16 |
| `assets/mhera/gui/power-layouts.json` | new | Machinera 项目 | CC BY-SA 4.0 | 根据作者专用 GUI 图稿、游戏公开槽位和像素测量重新编写的玩家界面布局 | 2026-11-20 |
| `assets/qa/first-playable-0.1.0/processing-comparison.png` | new | Machinera 项目 | 验收文档图；作者纹理及游戏元素保留原许可 | 原创 GUI 图稿与实际游戏中成形机、洗矿机的并列验证图，仅供文档使用 | 2026-11-20 |
| `assets/qa/first-playable-0.1.0/workbench-comparison.png` | new | Machinera 项目 | 验收文档图；作者纹理及游戏元素保留原许可 | 工业工作台实机运行验证截图，仅供文档使用 | 2026-11-20 |
| `assets/qa/gameplay-fixes/electrolyzer_running.png` | new | Machinera 项目 | 验收文档图，作者纹理及游戏元素保留原许可 | 1.21.1 最终候选原始游戏截图，电解机通电后显示入水与五个输出窗口 | 2026-11-21 |
| `assets/qa/gameplay-fixes/canner_pack_product.png` | new | Machinera 项目 | 验收文档图，作者纹理及游戏元素保留原许可 | 1.21.1 最终候选原始游戏截图，流体/固体装罐机封装完成，容器、原料与产品使用作者布局 | 2026-11-21 |
| `assets/qa/gameplay-fixes/solid_canner_pack_product.png` | new | Machinera 项目 | 验收文档图，作者纹理及游戏元素保留原许可 | 1.21.1 最终候选原始游戏截图，独立固体装罐机的原料、容器和成品槽 | 2026-11-21 |
| `assets/qa/gameplay-fixes/1.19.2/electrolyzer_running.png` | new | Machinera 项目 | 验收文档图，作者纹理及游戏元素保留原许可 | Forge 1.19.2 最终候选原始游戏截图，电解机通电后显示入水与五个输出窗口 | 2026-11-21 |
| `assets/qa/gameplay-fixes/1.19.2/canner_pack_product.png` | new | Machinera 项目 | 验收文档图，作者纹理及游戏元素保留原许可 | Forge 1.19.2 最终候选原始游戏截图，流体/固体装罐机封装完成，容器、原料与产品使用作者布局 | 2026-11-21 |
| `assets/qa/gameplay-fixes/1.19.2/solid_canner_pack_product.png` | new | Machinera 项目 | 验收文档图，作者纹理及游戏元素保留原许可 | Forge 1.19.2 最终候选原始游戏截图，独立固体装罐机的原料、容器和成品槽 | 2026-11-21 |
| `assets/qa/gameplay-fixes/top-live-water-tank.png` | new | Machinera 项目 | 实机验收图，游戏、模组界面与作者纹理保留原许可 | NeoForge 1.21.1，探针显示存水和容量 | 2026-11-21 |
| `assets/qa/gameplay-fixes/curios-live-back-slot.png` | new | Machinera 项目 | 实机验收图，游戏、模组界面与作者纹理保留原许可 | NeoForge 1.21.1，原生装备菜单中的背饰背包 | 2026-11-21 |

## 项目标识（2026-11-21）

两份原始 JPEG 由作者提供，限用于标识本项目。GitHub README 直接引用这两张图。 [使用条款](../docs/branding.md)

| resource_path | status | author | license | source | date |
| --- | --- | --- | --- | --- | --- |
| `assets/brand/icon.jpg` | new | 项目作者 | 仅供本项目标识使用 | 用户提供的图标原图，SHA-256 `1339c4e395cc5a62207c869df3eb6b197e630dc9b97da2b63e099f8ad0668d44` | 2026-11-21 |
| `assets/brand/icon.png` | new | 项目作者 | 仅供本项目标识使用 | 由 `assets/brand/icon.jpg` 导出的 512×512 透明圆角 PNG 商店图标，SHA-256 `d1038e7caefd33fd212be8e90080d6ff7e099b8341b7c73cdfd56857c3edf373` | 2026-12-08 |
| `assets/brand/logo.png` | new | 项目作者 | 仅供本项目标识使用 | 由 `assets/brand/icon.jpg` 导出的 128×128 透明圆角 PNG 模组列表图标，SHA-256 `a58cafb354da421e3b21e8b2ee11f809d3a01cfb7aaeeebf899ae3ff5f0f9a34` | 2026-12-08 |
| `assets/brand/cover.jpg` | new | 项目作者 | 仅供本项目标识使用 | 项目作者于 2026-11-21 提供封面原图，ImageGen 更新右侧项目名称。SHA-256 `50ab1bae1b6239d7b65f49647604a6f5ae0a6870a1c0552891fe43953bbc9711` | 2026-11-28 |

## 1.0.6 管道抽吸嘴与注入嘴

图标与世界模型纹理为独立手工像素稿。青铜与钢沿用作者管体的材料配色，管嘴环、流向标记与像素布局均为本次绘制。

| resource_path | status | author | license | source | date |
|---|---|---|---|---|---|
| `assets/mhera/textures/items/cover/pipe_extraction_nozzle.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.6 手工绘制 16×16 抽吸嘴图标 | 2026-11-22 |
| `assets/mhera/textures/items/cover/pipe_injection_nozzle.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.6 手工绘制 16×16 注入嘴图标 | 2026-11-22 |
| `assets/mhera/textures/blocks/transport/bronze/nozzle.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.6 手工绘制青铜管嘴 UV，参照项目作者青铜管配色 | 2026-11-22 |
| `assets/mhera/textures/blocks/transport/steel/nozzle.png` | new | Machinera 项目（逐像素绘制） | CC BY-SA 4.0 | 1.0.6 手工绘制钢管嘴 UV，参照项目作者钢管配色 | 2026-11-22 |

## 1.0.7 透明镂空管道纹理

青铜与钢制物品/流体管道的透明镂空（cutout）管壁、管核、端面与物品出口环纹理为本次独立绘制。

| resource_path | status | author | license | source | date |
|---|---|---|---|---|---|
| `assets/mhera/textures/blocks/transport/bronze/fluid_pipe_arm.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.7 手工绘制青铜流体管道镂空管壁 | 2026-11-26 |
| `assets/mhera/textures/blocks/transport/bronze/fluid_pipe_core.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.7 手工绘制青铜流体管道镂空管核 | 2026-11-26 |
| `assets/mhera/textures/blocks/transport/bronze/fluid_pipe_end.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.7 手工绘制青铜流体管道端面 | 2026-11-26 |
| `assets/mhera/textures/blocks/transport/bronze/item_pipe_arm.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.7 手工绘制青铜物品管道镂空管壁 | 2026-11-26 |
| `assets/mhera/textures/blocks/transport/bronze/item_pipe_core.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.7 手工绘制青铜物品管道镂空管核 | 2026-11-26 |
| `assets/mhera/textures/blocks/transport/bronze/item_pipe_end.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.7 手工绘制青铜物品管道端面 | 2026-11-26 |
| `assets/mhera/textures/blocks/transport/bronze/item_pipe_outlet.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.7 手工绘制青铜物品管道出口环 | 2026-11-26 |
| `assets/mhera/textures/blocks/transport/steel/fluid_pipe_arm.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.7 手工绘制钢制流体管道镂空管壁 | 2026-11-26 |
| `assets/mhera/textures/blocks/transport/steel/fluid_pipe_core.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.7 手工绘制钢制流体管道镂空管核 | 2026-11-26 |
| `assets/mhera/textures/blocks/transport/steel/fluid_pipe_end.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.7 手工绘制钢制流体管道端面 | 2026-11-26 |
| `assets/mhera/textures/blocks/transport/steel/item_pipe_arm.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.7 手工绘制钢制物品管道镂空管壁 | 2026-11-26 |
| `assets/mhera/textures/blocks/transport/steel/item_pipe_core.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.7 手工绘制钢制物品管道镂空管核 | 2026-11-26 |
| `assets/mhera/textures/blocks/transport/steel/item_pipe_end.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.7 手工绘制钢制物品管道端面 | 2026-11-26 |
| `assets/mhera/textures/blocks/transport/steel/item_pipe_outlet.png` | new | Machinera 项目 | CC BY-SA 4.0 | 1.0.7 手工绘制钢制物品管道出口环 | 2026-11-26 |

## 2.2.0 化学反应池（Chemical Reaction Pool）原创资源

| resource_path | status | author | license | source | date |
|---|---|---|---|---|---|
| `assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/items/upgrade/fluid_tank_expansion.png` | new | Machinera 项目 | CC BY-SA 4.0 | 2.2.0 独立绘制流体罐扩展升级贴图 | 2026-12-03 |
| `assets/mhera/textures/items/upgrade/item_tray.png` | new | Machinera 项目 | CC BY-SA 4.0 | 2.2.0 独立绘制物体托盘升级贴图 | 2026-12-03 |
| `assets/mhera/textures/items/upgrade/rapid_reaction.png` | new | Machinera 项目 | CC BY-SA 4.0 | 2.2.0 独立绘制快速反应升级贴图 | 2026-12-03 |
| `assets/mhera/textures/items/upgrade/magnetic_stirring.png` | new | Machinera 项目 | CC BY-SA 4.0 | 2.2.0 独立绘制磁力搅拌升级贴图 | 2026-12-03 |
| `assets/mhera/textures/gui/guichemicalpool.png` | new | Machinera 项目 | CC BY-SA 4.0 | 2.2.1 重绘化学反应池拉丝钢工业风格 GUI 面板与动态控件图集 | 2026-12-04 |

## 2.2.0 百科纪元（Wikiera）词条式双语百科资源包

以下中英双语游戏内词条式百科与分类树 JSON 为项目独立编写，用于接入百科纪元（Wikiera）系统。

| resource_path | status | author | license | source | date |
|---|---|---|---|---|---|
| `assets/mhera/era_wiki/book.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分区元数据 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/armor_vehicles.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/batteries_packs.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/cables.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/components_rotors.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/crops_construction.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/energy_storage.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/eu_generators.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/fluids_cells.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/generators.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/heat_steam.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/kinetic_generators.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/logistics_upgrades.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/machines.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/materials_agriculture.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/nuclear.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/nuclear_materials.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/ore_material_machines.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/ores_metals_items.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/overview.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/pipes_attachments.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/power_grid.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/reactor_blocks.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/reactor_components.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/tanks_boxes.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/tools_armor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/tools_weapons.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/transformers.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/upgrades.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/uu_machines.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/categories/world_machines.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写百科分类定义 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/advanced_batpack.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/advanced_charging_re_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/advanced_circuit.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/advanced_ejector_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/advanced_heat_exchanger.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/advanced_heat_vent.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/advanced_machine.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/advanced_miner.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/advanced_pulling_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/advanced_re_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/advanced_scanner.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/air_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/alloy.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/alloy_chestplate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/batbox.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/batbox_chargepad.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/batch_crafter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/batpack.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bio_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/biofuel_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/biogas.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/biomass.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/blank_tfbp.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/blast_furnace.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/block_cutter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bobs_yer_uncle_ranks_berry.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bronze_axe.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bronze_boots.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bronze_chestplate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bronze_fluid_pipes.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bronze_helmet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bronze_hoe.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bronze_ingot.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bronze_item_pipes.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bronze_leggings.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bronze_pickaxe.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bronze_rotor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bronze_shovel.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bronze_storage_box.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bronze_sword.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/bronze_tank.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/canner.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/carbon_boat.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/carbon_plate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/carbon_rotor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/centrifuge.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/cesu.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/cesu_chargepad.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/cf_pack.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/chainsaw.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/charging_energy_crystal.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/charging_lapotron_crystal.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/charging_re_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/chemical_reaction_pool.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/chunk_loader.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/circuit.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/coalfuel_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/coil.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/coin.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/coke.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/coke_kiln.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/component_heat_exchanger.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/component_heat_vent.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/compressor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/condenser.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/construction_foam.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/containment_box.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/containment_reactor_plating.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/coolant.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/copper_boiler.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/copper_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/copper_plate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/creative_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/creosote.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/crop_harvester.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/crop_stick.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/cropmatron.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/cropnalyzer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/crowbar.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/crushed_uranium.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/crystal_memory.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/cutter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/depleted_isotope_fuel_rod.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/detector_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/diamond_cutting_blade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/diamond_drill.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/diamond_dust.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/distilled_water.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/drill.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/ejector_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/electric_boat.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/electric_furnace.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/electric_heat_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/electric_jetpack.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/electric_kinetic_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/electric_motor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/electric_treetap.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/electric_wrench.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/electrolyzer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/empty_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/empty_fuel_can.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/energium_dust.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/energy_crystal.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/energy_o_mat.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/energy_pack.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/energy_storage_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/ev_transformer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/extractor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/fermenter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/fertilizer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/fluid_bottler.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/fluid_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/fluid_distributor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/fluid_ejector_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/fluid_heat_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/fluid_pulling_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/fluid_regulator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/fluid_tank_expansion_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/foam_sprayer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/foam_wall.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/forge_hammer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/frequency_transmitter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/fuel_rod.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/geo_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/getting_started.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/glass_fibre_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/gold_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/gold_plate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/hazmat_chestplate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/hazmat_helmet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/hazmat_leggings.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/heat_conductor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/heat_exchanger.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/heat_vent.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/heatpack.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/heavy_water.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/hot_coolant.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/hot_water.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/hv_transformer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/hydrated_coal_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/hydration_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/hydrogen.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/induction_furnace.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/industrial_diamond.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/industrial_workbench.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/iodine_tablet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/iridium.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/iridium_drill.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/iridium_neutron_reflector.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/iridium_storage_box.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/iridium_tank.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/iron_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/iron_cutting_blade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/iron_furnace.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/iron_plate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/iron_rotor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/iron_storage_box.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/iron_tank.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/item_buffer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/item_tray_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/itnt.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/jetpack.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/jetpack_attachment_plate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/kinetic_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/lapis_plate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/lapotron_crystal.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/lead_ore.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/liquid_heat_exchanger.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/lithium_dust.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/lithium_fuel_rod.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/lv_transformer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/lzh_condensator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/macerator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/machine.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/magnetic_stirring_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/magnetizer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/manual_kinetic_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/matter_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/metal_former.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/meter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/mfe.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/mfe_chargepad.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/mfsu.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/mfsu_chargepad.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/milk_wart.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/miner.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/mining_laser.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/mining_pipe.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/mox.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/mox_fuel_rod.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/mv_transformer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/nano_boots.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/nano_chestplate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/nano_helmet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/nano_leggings.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/nano_saber.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/near_depleted_uranium.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/neutron_reflector.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/night_vision_goggles.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/nuclear_reactor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/nuke.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/obscurator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/obsidian_plate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/oil_berry.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/ore_washing_plant.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/overclocked_heat_vent.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/overclocker_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/oxygen.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/pahoehoe_lava.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/painter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/pattern_storage.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/personal_chest.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/pipe_extraction_nozzle.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/pipe_injection_nozzle.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/plutonium.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/power_unit.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/pulling_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/pump.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/pump_cover_lv.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/pump_cover_mv.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/quantum_boots.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/quantum_chestplate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/quantum_helmet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/quantum_leggings.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/rapid_reaction_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/rci_lzh.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/rci_rsh.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/re_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/reactor_access_hatch.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/reactor_chamber.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/reactor_coolant_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/reactor_fluid_port.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/reactor_heat_exchanger.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/reactor_heat_plating.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/reactor_heat_vent.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/reactor_plating.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/reactor_redstone_port.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/reactor_vessel.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/recycler.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/redstone_inverter_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/reinforced_door.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/reinforced_glass.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/reinforced_stone.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/remote_interface_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/replicator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/rsh_condensator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/rt_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/rt_heat_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/rtg_pellet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/rubber.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/rubber_boat.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/rubber_boots.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/rubber_sapling.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/rubber_sheet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/scanner.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/scrap.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/semifluid_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/sextuple_reactor_coolant_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/silver_ingot.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/single_use_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/slag.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/small_power_unit.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/solar_distiller.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/solar_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/solar_helmet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/solid_canner.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/solid_heat_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/sorting_machine.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/splitter_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/static_boots.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/steam.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/steam_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/steam_kinetic_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/steam_repressurizer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/steam_turbine.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/steel_cutting_blade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/steel_fluid_pipes.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/steel_ingot.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/pipe_routing.json` | new | Machinera 项目 | LGPL-3.0-only | 管道分拣与分流百科词条 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/steel_item_pipes.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/steel_rotor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/steel_storage_box.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/steel_tank.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/stirling_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/stirling_kinetic_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/stone_dust.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/superheated_steam.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/tank.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/teleporter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/terra_wart.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/terraformer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/tesla_coil.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/thick_neutron_reflector.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/tin_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/tin_can.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/tin_ore.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/tool_box.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/trade_o_mat.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/transformer_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/treetap.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/rubber_bark_blade.json` | new | Machinera 项目 | LGPL-3.0-only | 橡胶树皮切割刀片百科词条 | 2026-12-16 |
| `assets/mhera/era_wiki/entries/en_us/triple_reactor_coolant_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/uranium.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/uranium_235.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/uranium_238.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/uranium_fuel_rod.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/uranium_ore.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/uu_assembly_bench.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/uu_matter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/uu_scanner.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/water_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/water_kinetic_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/weed.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/weighted_fluid_distributor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/weighted_item_distributor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/wind_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/wind_kinetic_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/wind_meter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/wooden_rotor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/wooden_scaffold.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/wooden_storage_box.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/en_us/wrench.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写英文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/advanced_batpack.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/advanced_charging_re_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/advanced_circuit.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/advanced_ejector_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/advanced_heat_exchanger.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/advanced_heat_vent.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/advanced_machine.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/advanced_miner.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/advanced_pulling_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/advanced_re_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/advanced_scanner.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/air_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/alloy.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/alloy_chestplate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/batbox.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/batbox_chargepad.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/batch_crafter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/batpack.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bio_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/biofuel_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/biogas.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/biomass.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/blank_tfbp.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/blast_furnace.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/block_cutter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bobs_yer_uncle_ranks_berry.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bronze_axe.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bronze_boots.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bronze_chestplate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bronze_fluid_pipes.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bronze_helmet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bronze_hoe.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bronze_ingot.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bronze_item_pipes.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bronze_leggings.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bronze_pickaxe.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bronze_rotor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bronze_shovel.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bronze_storage_box.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bronze_sword.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/bronze_tank.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/canner.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/carbon_boat.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/carbon_plate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/carbon_rotor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/centrifuge.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/cesu.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/cesu_chargepad.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/cf_pack.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/chainsaw.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/charging_energy_crystal.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/charging_lapotron_crystal.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/charging_re_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/chemical_reaction_pool.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/chunk_loader.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/circuit.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/coalfuel_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/coil.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/coin.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/coke.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/coke_kiln.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/component_heat_exchanger.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/component_heat_vent.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/compressor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/condenser.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/construction_foam.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/containment_box.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/containment_reactor_plating.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/coolant.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/copper_boiler.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/copper_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/copper_plate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/creative_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/creosote.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/crop_harvester.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/crop_stick.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/cropmatron.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/cropnalyzer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/crowbar.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/crushed_uranium.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/crystal_memory.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/cutter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/depleted_isotope_fuel_rod.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/detector_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/diamond_cutting_blade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/diamond_drill.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/diamond_dust.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/distilled_water.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/drill.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/ejector_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/electric_boat.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/electric_furnace.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/electric_heat_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/electric_jetpack.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/electric_kinetic_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/electric_motor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/electric_treetap.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/electric_wrench.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/electrolyzer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/empty_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/empty_fuel_can.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/energium_dust.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/energy_crystal.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/energy_o_mat.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/energy_pack.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/energy_storage_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/ev_transformer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/extractor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/fermenter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/fertilizer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/fluid_bottler.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/fluid_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/fluid_distributor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/fluid_ejector_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/fluid_heat_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/fluid_pulling_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/fluid_regulator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/fluid_tank_expansion_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/foam_sprayer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/foam_wall.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/forge_hammer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/frequency_transmitter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/fuel_rod.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/geo_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/getting_started.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/glass_fibre_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/gold_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/gold_plate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/hazmat_chestplate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/hazmat_helmet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/hazmat_leggings.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/heat_conductor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/heat_exchanger.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/heat_vent.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/heatpack.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/heavy_water.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/hot_coolant.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/hot_water.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/hv_transformer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/hydrated_coal_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/hydration_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/hydrogen.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/induction_furnace.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/industrial_diamond.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/industrial_workbench.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/iodine_tablet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/iridium.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/iridium_drill.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/iridium_neutron_reflector.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/iridium_storage_box.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/iridium_tank.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/iron_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/iron_cutting_blade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/iron_furnace.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/iron_plate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/iron_rotor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/iron_storage_box.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/iron_tank.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/item_buffer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/item_tray_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/itnt.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/jetpack.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/jetpack_attachment_plate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/kinetic_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/lapis_plate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/lapotron_crystal.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/lead_ore.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/liquid_heat_exchanger.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/lithium_dust.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/lithium_fuel_rod.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/lv_transformer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/lzh_condensator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/macerator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/machine.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/magnetic_stirring_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/magnetizer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/manual_kinetic_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/matter_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/metal_former.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/meter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/mfe.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/mfe_chargepad.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/mfsu.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/mfsu_chargepad.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/milk_wart.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/miner.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/mining_laser.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/mining_pipe.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/mox.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/mox_fuel_rod.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/mv_transformer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/nano_boots.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/nano_chestplate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/nano_helmet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/nano_leggings.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/nano_saber.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/near_depleted_uranium.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/neutron_reflector.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/night_vision_goggles.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/nuclear_reactor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/nuke.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/obscurator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/obsidian_plate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/oil_berry.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/ore_washing_plant.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/overclocked_heat_vent.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/overclocker_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/oxygen.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/pahoehoe_lava.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/painter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/pattern_storage.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/personal_chest.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/pipe_extraction_nozzle.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/pipe_injection_nozzle.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/plutonium.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/power_unit.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/pulling_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/pump.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/pump_cover_lv.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/pump_cover_mv.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/quantum_boots.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/quantum_chestplate.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/quantum_helmet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/quantum_leggings.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/rapid_reaction_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/rci_lzh.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/rci_rsh.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/re_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/reactor_access_hatch.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/reactor_chamber.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/reactor_coolant_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/reactor_fluid_port.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/reactor_heat_exchanger.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/reactor_heat_plating.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/reactor_heat_vent.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/reactor_plating.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/reactor_redstone_port.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/reactor_vessel.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/recycler.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/redstone_inverter_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/reinforced_door.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/reinforced_glass.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/reinforced_stone.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/remote_interface_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/replicator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/rsh_condensator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/rt_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/rt_heat_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/rtg_pellet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/rubber.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/rubber_boat.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/rubber_boots.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/rubber_sapling.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/rubber_sheet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/scanner.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/scrap.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/semifluid_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/sextuple_reactor_coolant_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/silver_ingot.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/single_use_battery.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/slag.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/small_power_unit.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/solar_distiller.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/solar_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/solar_helmet.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/solid_canner.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/solid_heat_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/sorting_machine.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/splitter_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/static_boots.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/steam.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/steam_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/steam_kinetic_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/steam_repressurizer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/steam_turbine.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/steel_cutting_blade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/steel_fluid_pipes.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/steel_ingot.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/pipe_routing.json` | new | Machinera 项目 | LGPL-3.0-only | 管道分拣与分流百科词条 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/steel_item_pipes.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/steel_rotor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/steel_storage_box.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/steel_tank.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/stirling_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/stirling_kinetic_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/stone_dust.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/superheated_steam.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/tank.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/teleporter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/terra_wart.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/terraformer.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/tesla_coil.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/thick_neutron_reflector.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/tin_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/tin_can.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/tin_ore.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/tool_box.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/trade_o_mat.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/transformer_upgrade.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/treetap.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/rubber_bark_blade.json` | new | Machinera 项目 | LGPL-3.0-only | 橡胶树皮切割刀片百科词条 | 2026-12-16 |
| `assets/mhera/era_wiki/entries/zh_cn/triple_reactor_coolant_cell.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/uranium.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/uranium_235.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/uranium_238.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/uranium_fuel_rod.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/uranium_ore.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/uu_assembly_bench.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/uu_matter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/uu_scanner.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/water_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/water_kinetic_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/weed.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/weighted_fluid_distributor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/weighted_item_distributor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/wind_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/wind_kinetic_generator.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/wind_meter.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/wooden_rotor.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/wooden_scaffold.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/wooden_storage_box.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |
| `assets/mhera/era_wiki/entries/zh_cn/wrench.json` | new | Machinera 项目 | LGPL-3.0-only | 2.2.0 独立编写中文百科词条 | 2026-12-04 |

## 化学纪元第二期原创资产与百科（2026-12-06）

含翻新电解机 GUI（`guielectrolyzer.png` 修订）、工业电解机六面纹理、矿物盐块与矿物盐、氯碱三流体单元与桶液层、高压火焰喷射器与化学喷射器像素图标及程序合成喷射音效（均为 CC BY-SA 4.0），以及新增中英双语百科词条（LGPL-3.0-only）。

| resource_path | status | author | license | source | date |
|---|---|---|---|---|---|
| `assets/mhera/textures/blocks/machine/industrial_electrolyzer_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/industrial_electrolyzer_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/industrial_electrolyzer_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/industrial_electrolyzer_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/industrial_electrolyzer_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/industrial_electrolyzer_sides_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/world/mineral_salt_block.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化学纪元第二期原创地下层状矿物盐块像素纹理 | 2026-12-06 |
| `assets/mhera/textures/items/material/mineral_salt.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化学纪元第二期原创立方岩盐结晶矿物盐物品图标 | 2026-12-06 |
| `assets/mhera/textures/items/cell/brine_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化学纪元第二期原创矿物盐水通用流体单元图标 | 2026-12-06 |
| `assets/mhera/textures/items/cell/sodium_hydroxide_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化学纪元第二期原创氢氧化钠溶液通用流体单元图标 | 2026-12-06 |
| `assets/mhera/textures/items/cell/chlorine_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化学纪元第二期原创氯气通用流体单元图标 | 2026-12-06 |
| `assets/mhera/textures/items/bucket_contents/brine.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化学纪元第二期原创矿物盐水桶液层纹理，原创桶口像素纹理，按 blocks/fluid/fluid_water_still 与注册流体色 0xE2C8D9CE 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket_contents/sodium_hydroxide.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化学纪元第二期原创氢氧化钠溶液桶液层纹理，原创桶口像素纹理，按 blocks/fluid/fluid_still 与注册流体色 0xF0EBF2F8 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/bucket_contents/chlorine.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化学纪元第二期原创氯气桶液层纹理，原创桶口像素纹理，按 blocks/fluid/fluid_2_still 与注册流体色 0x9ED6E84C 绘制 | 2026-12-06 |
| `assets/mhera/textures/items/tool/high_pressure_flamethrower.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化学纪元第二期原创高压火焰喷射器像素图标 | 2026-12-06 |
| `assets/mhera/textures/items/tool/chemical_sprayer.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化学纪元第二期原创化学喷射器像素图标 | 2026-12-06 |
| `assets/mhera/sounds/item/flamethrower/spray.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 化学纪元第二期程序合成高压火焰喷射器喷火音效（22050Hz 单声道 Vorbis） | 2026-12-06 |
| `assets/mhera/sounds/item/chemical_sprayer/spray.ogg` | new | Machinera 项目 | CC BY-SA 4.0 | 化学纪元第二期程序合成化学喷射器雾化喷气音效（22050Hz 单声道 Vorbis） | 2026-12-06 |
| `assets/mhera/era_wiki/entries/en_us/brine.json` | new | Machinera 项目 | LGPL-3.0-only | 化学纪元第二期独立编写英文百科词条 | 2026-12-06 |
| `assets/mhera/era_wiki/entries/en_us/chemical_sprayer.json` | new | Machinera 项目 | LGPL-3.0-only | 化学纪元第二期独立编写英文百科词条 | 2026-12-06 |
| `assets/mhera/era_wiki/entries/en_us/chlorine.json` | new | Machinera 项目 | LGPL-3.0-only | 化学纪元第二期独立编写英文百科词条 | 2026-12-06 |
| `assets/mhera/era_wiki/entries/en_us/classic_electrolyzer.json` | new | Machinera 项目 | LGPL-3.0-only | 化学纪元第二期独立编写英文百科词条 | 2026-12-06 |
| `assets/mhera/era_wiki/entries/en_us/high_pressure_flamethrower.json` | new | Machinera 项目 | LGPL-3.0-only | 化学纪元第二期独立编写英文百科词条 | 2026-12-06 |
| `assets/mhera/era_wiki/entries/en_us/mineral_salt.json` | new | Machinera 项目 | LGPL-3.0-only | 化学纪元第二期独立编写英文百科词条 | 2026-12-06 |
| `assets/mhera/era_wiki/entries/en_us/sodium_hydroxide.json` | new | Machinera 项目 | LGPL-3.0-only | 化学纪元第二期独立编写英文百科词条 | 2026-12-06 |
| `assets/mhera/era_wiki/entries/zh_cn/brine.json` | new | Machinera 项目 | LGPL-3.0-only | 化学纪元第二期独立编写中文百科词条 | 2026-12-06 |
| `assets/mhera/era_wiki/entries/zh_cn/chemical_sprayer.json` | new | Machinera 项目 | LGPL-3.0-only | 化学纪元第二期独立编写中文百科词条 | 2026-12-06 |
| `assets/mhera/era_wiki/entries/zh_cn/chlorine.json` | new | Machinera 项目 | LGPL-3.0-only | 化学纪元第二期独立编写中文百科词条 | 2026-12-06 |
| `assets/mhera/era_wiki/entries/zh_cn/classic_electrolyzer.json` | new | Machinera 项目 | LGPL-3.0-only | 化学纪元第二期独立编写中文百科词条 | 2026-12-06 |
| `assets/mhera/era_wiki/entries/zh_cn/high_pressure_flamethrower.json` | new | Machinera 项目 | LGPL-3.0-only | 化学纪元第二期独立编写中文百科词条 | 2026-12-06 |
| `assets/mhera/era_wiki/entries/zh_cn/mineral_salt.json` | new | Machinera 项目 | LGPL-3.0-only | 化学纪元第二期独立编写中文百科词条 | 2026-12-06 |
| `assets/mhera/era_wiki/entries/zh_cn/sodium_hydroxide.json` | new | Machinera 项目 | LGPL-3.0-only | 化学纪元第二期独立编写中文百科词条 | 2026-12-06 |
| `assets/mhera/textures/blocks/machine/processing/basic/heated_chemical_reaction_pool_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/heated_chemical_reaction_pool_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/heated_chemical_reaction_pool_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/heated_chemical_reaction_pool_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/heated_chemical_reaction_pool_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/gui/guiheatedchemicalpool.png` | new | Machinera 项目 | CC BY-SA 4.0 | 加热化学反应池三档热能指针表工业 GUI 面板与动态控件图集 | 2026-12-09 |
| `assets/mhera/textures/items/crop/organic_toxic_powder.png` | new | Machinera 项目 | CC BY-SA 4.0 | 有机毒性粉末原创 16x16 像素图标 | 2026-12-09 |
| `assets/mhera/textures/items/cell/sodium_chloride_solution_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 氯化钠溶液通用流体单元图标 | 2026-12-09 |
| `assets/mhera/textures/items/cell/sodium_chlorate_solution_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 氯酸钠溶液通用流体单元图标 | 2026-12-09 |
| `assets/mhera/textures/items/cell/organic_herbicide_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 有机除草剂通用流体单元图标 | 2026-12-09 |
| `assets/mhera/textures/items/cell/fertilizer_slurry_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 肥浆通用流体单元图标 | 2026-12-09 |
| `assets/mhera/textures/items/bucket_contents/sodium_chloride_solution.png` | new | Machinera 项目 | CC BY-SA 4.0 | 氯化钠溶液桶液层纹理，按 blocks/fluid/fluid_water_still 与注册流体色 0xE8D4E6E8 绘制 | 2026-12-09 |
| `assets/mhera/textures/items/bucket_contents/sodium_chlorate_solution.png` | new | Machinera 项目 | CC BY-SA 4.0 | 氯酸钠溶液桶液层纹理，按 blocks/fluid/fluid_still 与注册流体色 0xF08CE3DC 绘制 | 2026-12-09 |
| `assets/mhera/textures/items/bucket_contents/organic_herbicide.png` | new | Machinera 项目 | CC BY-SA 4.0 | 有机除草剂桶液层纹理，按 blocks/fluid/fluid_still 与注册流体色 0xF24F8C36 绘制 | 2026-12-09 |
| `assets/mhera/textures/items/bucket_contents/fertilizer_slurry.png` | new | Machinera 项目 | CC BY-SA 4.0 | 肥浆桶液层纹理，按 blocks/fluid/fluid_still 与注册流体色 0xFA6D4E28 绘制 | 2026-12-09 |
| `assets/mhera/era_wiki/entries/en_us/fertilizer_slurry.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写肥浆英文百科词条 | 2026-12-09 |
| `assets/mhera/era_wiki/entries/en_us/heated_chemical_reaction_pool.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写加热化学反应池英文百科词条 | 2026-12-09 |
| `assets/mhera/era_wiki/entries/en_us/organic_herbicide.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写有机除草剂英文百科词条 | 2026-12-09 |
| `assets/mhera/era_wiki/entries/en_us/organic_toxic_powder.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写有机毒性粉末英文百科词条 | 2026-12-09 |
| `assets/mhera/era_wiki/entries/en_us/sodium_chlorate_solution.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写氯酸钠溶液英文百科词条 | 2026-12-09 |
| `assets/mhera/era_wiki/entries/en_us/sodium_chloride_solution.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写氯化钠溶液英文百科词条 | 2026-12-09 |
| `assets/mhera/era_wiki/entries/zh_cn/fertilizer_slurry.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写肥浆中文百科词条 | 2026-12-09 |
| `assets/mhera/era_wiki/entries/zh_cn/heated_chemical_reaction_pool.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写加热化学反应池中文百科词条 | 2026-12-09 |
| `assets/mhera/era_wiki/entries/zh_cn/organic_herbicide.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写有机除草剂中文百科词条 | 2026-12-09 |
| `assets/mhera/era_wiki/entries/zh_cn/organic_toxic_powder.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写有机毒性粉末中文百科词条 | 2026-12-09 |
| `assets/mhera/era_wiki/entries/zh_cn/sodium_chlorate_solution.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写氯酸钠溶液中文百科词条 | 2026-12-09 |
| `assets/mhera/era_wiki/entries/zh_cn/sodium_chloride_solution.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写氯化钠溶液中文百科词条 | 2026-12-09 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_spreader_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_spreader_bottomtop.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_spreader_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_spreader_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_spreader_sides.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_spreader_sides_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/gui/guifluidspreader.png` | new | Machinera 项目 | CC BY-SA 4.0 | 流体散布机原创 176x184 拉丝钢 GUI 面板贴图 | 2026-12-09 |
| `assets/mhera/era_wiki/entries/en_us/fluid_spreader.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写流体散布机英文百科词条 | 2026-12-09 |
| `assets/mhera/era_wiki/entries/zh_cn/fluid_spreader.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写流体散布机中文百科词条 | 2026-12-09 |
| `assets/mhera/era_wiki/categories/energy_adapters.json` | new | Machinera 项目 | LGPL-3.0-only | 能源适配器中英文百科分类 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/lv_energy_adapter_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 低压能源适配器原创FE 正面像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/lv_energy_adapter_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 低压能源适配器原创FE 正面工作态像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/lv_energy_adapter_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | 低压能源适配器原创EU 侧背面像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/lv_energy_adapter_side_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 低压能源适配器原创EU 侧背面工作态像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/lv_energy_adapter_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 低压能源适配器原创EU 顶底面像素贴图 | 2026-12-14 |
| `assets/mhera/era_wiki/entries/zh_cn/lv_energy_adapter.json` | new | Machinera 项目 | LGPL-3.0-only | 低压能源适配器中文百科词条 | 2026-12-14 |
| `assets/mhera/era_wiki/entries/en_us/lv_energy_adapter.json` | new | Machinera 项目 | LGPL-3.0-only | 低压能源适配器英文百科词条 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/mv_energy_adapter_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 中压能源适配器原创FE 正面像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/mv_energy_adapter_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 中压能源适配器原创FE 正面工作态像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/mv_energy_adapter_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | 中压能源适配器原创EU 侧背面像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/mv_energy_adapter_side_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 中压能源适配器原创EU 侧背面工作态像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/mv_energy_adapter_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 中压能源适配器原创EU 顶底面像素贴图 | 2026-12-14 |
| `assets/mhera/era_wiki/entries/zh_cn/mv_energy_adapter.json` | new | Machinera 项目 | LGPL-3.0-only | 中压能源适配器中文百科词条 | 2026-12-14 |
| `assets/mhera/era_wiki/entries/en_us/mv_energy_adapter.json` | new | Machinera 项目 | LGPL-3.0-only | 中压能源适配器英文百科词条 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/hv_energy_adapter_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 高压能源适配器原创FE 正面像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/hv_energy_adapter_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 高压能源适配器原创FE 正面工作态像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/hv_energy_adapter_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | 高压能源适配器原创EU 侧背面像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/hv_energy_adapter_side_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 高压能源适配器原创EU 侧背面工作态像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/hv_energy_adapter_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 高压能源适配器原创EU 顶底面像素贴图 | 2026-12-14 |
| `assets/mhera/era_wiki/entries/zh_cn/hv_energy_adapter.json` | new | Machinera 项目 | LGPL-3.0-only | 高压能源适配器中文百科词条 | 2026-12-14 |
| `assets/mhera/era_wiki/entries/en_us/hv_energy_adapter.json` | new | Machinera 项目 | LGPL-3.0-only | 高压能源适配器英文百科词条 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/ev_energy_adapter_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 超高压能源适配器原创FE 正面像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/ev_energy_adapter_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 超高压能源适配器原创FE 正面工作态像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/ev_energy_adapter_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | 超高压能源适配器原创EU 侧背面像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/ev_energy_adapter_side_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 超高压能源适配器原创EU 侧背面工作态像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/ev_energy_adapter_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 超高压能源适配器原创EU 顶底面像素贴图 | 2026-12-14 |
| `assets/mhera/era_wiki/entries/zh_cn/ev_energy_adapter.json` | new | Machinera 项目 | LGPL-3.0-only | 超高压能源适配器中文百科词条 | 2026-12-14 |
| `assets/mhera/era_wiki/entries/en_us/ev_energy_adapter.json` | new | Machinera 项目 | LGPL-3.0-only | 超高压能源适配器英文百科词条 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/iv_energy_adapter_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 特高压能源适配器原创FE 正面像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/iv_energy_adapter_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 特高压能源适配器原创FE 正面工作态像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/iv_energy_adapter_side.png` | new | Machinera 项目 | CC BY-SA 4.0 | 特高压能源适配器原创EU 侧背面像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/iv_energy_adapter_side_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 特高压能源适配器原创EU 侧背面工作态像素贴图 | 2026-12-14 |
| `assets/mhera/textures/blocks/wiring/adapter/iv_energy_adapter_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 特高压能源适配器原创EU 顶底面像素贴图 | 2026-12-14 |
| `assets/mhera/era_wiki/entries/zh_cn/iv_energy_adapter.json` | new | Machinera 项目 | LGPL-3.0-only | 特高压能源适配器中文百科词条 | 2026-12-14 |
| `assets/mhera/era_wiki/entries/en_us/iv_energy_adapter.json` | new | Machinera 项目 | LGPL-3.0-only | 特高压能源适配器英文百科词条 | 2026-12-14 |

## 4.0 导线

| resource_path | status | author | license | source | date |
|---|---|---|---|---|---|
| `assets/mhera/textures/blocks/wiring/cable/high_speed_detector_cable_0.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/high_speed_detector_cable_0_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/high_speed_splitter_cable_0.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/high_speed_splitter_cable_0_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_black.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_blue.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_brown.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_cyan.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_gray.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_green.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_light_blue.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_light_gray.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_lime.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_magenta.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_orange.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_pink.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_purple.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_red.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_white.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/cable/uhv_cable_0_yellow.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/items/cable/high_speed_detector_cable.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/items/cable/high_speed_splitter_cable.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/items/cable/uhv_cable.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 tools/art/generate_fe_cables.py | 2026-12-15 |
| `assets/mhera/textures/items/resource/crushed/osmium.png` | new | Machinera 项目 | CC BY-SA 4.0 | 由本项目铁矿中间物调色，保留原像素轮廓和透明度 | 2026-12-15 |
| `assets/mhera/textures/items/resource/purified/osmium.png` | new | Machinera 项目 | CC BY-SA 4.0 | 由本项目铁矿中间物调色，保留原像素轮廓和透明度 | 2026-12-15 |
| `assets/mhera/textures/items/resource/dust/osmium.png` | new | Machinera 项目 | CC BY-SA 4.0 | 由本项目铁矿中间物调色，保留原像素轮廓和透明度 | 2026-12-15 |
| `assets/mhera/textures/items/resource/dust/small_osmium.png` | new | Machinera 项目 | CC BY-SA 4.0 | 由本项目铁矿中间物调色，保留原像素轮廓和透明度 | 2026-12-15 |
| `assets/mhera/textures/items/resource/crushed/nickel.png` | new | Machinera 项目 | CC BY-SA 4.0 | 由本项目铁矿中间物调色，保留原像素轮廓和透明度 | 2026-12-15 |
| `assets/mhera/textures/items/resource/purified/nickel.png` | new | Machinera 项目 | CC BY-SA 4.0 | 由本项目铁矿中间物调色，保留原像素轮廓和透明度 | 2026-12-15 |
| `assets/mhera/textures/items/resource/dust/nickel.png` | new | Machinera 项目 | CC BY-SA 4.0 | 由本项目铁矿中间物调色，保留原像素轮廓和透明度 | 2026-12-15 |
| `assets/mhera/textures/items/resource/dust/small_nickel.png` | new | Machinera 项目 | CC BY-SA 4.0 | 由本项目铁矿中间物调色，保留原像素轮廓和透明度 | 2026-12-15 |
| `assets/mhera/textures/items/resource/crushed/zinc.png` | new | Machinera 项目 | CC BY-SA 4.0 | 由本项目铁矿中间物调色，保留原像素轮廓和透明度 | 2026-12-15 |
| `assets/mhera/textures/items/resource/purified/zinc.png` | new | Machinera 项目 | CC BY-SA 4.0 | 由本项目铁矿中间物调色，保留原像素轮廓和透明度 | 2026-12-15 |
| `assets/mhera/textures/items/resource/dust/zinc.png` | new | Machinera 项目 | CC BY-SA 4.0 | 由本项目铁矿中间物调色，保留原像素轮廓和透明度 | 2026-12-15 |
| `assets/mhera/textures/items/resource/dust/small_zinc.png` | new | Machinera 项目 | CC BY-SA 4.0 | 由本项目铁矿中间物调色，保留原像素轮廓和透明度 | 2026-12-15 |
| `assets/mhera/era_wiki/entries/zh_cn/uhv_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 4.0.0 超高压导线 百科词条 | 2026-12-15 |
| `assets/mhera/era_wiki/entries/zh_cn/high_speed_detector_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 4.0.0 高速检测导线 百科词条 | 2026-12-15 |
| `assets/mhera/era_wiki/entries/zh_cn/high_speed_splitter_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 4.0.0 高速分流导线 百科词条 | 2026-12-15 |
| `assets/mhera/era_wiki/entries/en_us/uhv_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 4.0.0 Ultra High Voltage Cable 百科词条 | 2026-12-15 |
| `assets/mhera/era_wiki/entries/en_us/high_speed_detector_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 4.0.0 High-Speed Detector Cable 百科词条 | 2026-12-15 |
| `assets/mhera/era_wiki/entries/en_us/high_speed_splitter_cable.json` | new | Machinera 项目 | LGPL-3.0-only | 4.0.0 High-Speed Splitter Cable 百科词条 | 2026-12-15 |

## 4.0 机器表面与工作动画

| resource_path | status | author | license | source | date |
|---|---|---|---|---|---|
| `assets/mhera/textures/blocks/generator/electric/creative_generator_side_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/geo_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/kinetic_generator_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/kinetic_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/kinetic_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/kinetic_generator_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/kinetic_generator_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/rt_generator_sides_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/rt_generator_sides_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/rt_generator_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/semifluid_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/semifluid_generator_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/solar_generator_sides_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/solar_generator_sides_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/solar_generator_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/solar_generator_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/stirling_generator_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/stirling_generator_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/stirling_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/stirling_generator_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/stirling_generator_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/water_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/water_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/wind_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/electric/wind_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/electric_heat_generator_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/electric_heat_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/electric_heat_generator_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/electric_heat_generator_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/fluid_heat_generator_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/fluid_heat_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/fluid_heat_generator_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/rt_heat_generator_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/rt_heat_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/rt_heat_generator_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/solid_heat_generator_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/solid_heat_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/solid_heat_generator_left_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/heat/solid_heat_generator_right_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/electric_kinetic_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/electric_kinetic_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/electric_kinetic_generator_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/electric_kinetic_generator_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/manual_kinetic_generator_sides_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/manual_kinetic_generator_sides_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/steam_kinetic_generator_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/steam_kinetic_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/steam_kinetic_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/steam_kinetic_generator_left_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/steam_kinetic_generator_right_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/stirling_kinetic_generator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/stirling_kinetic_generator_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/stirling_kinetic_generator_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/stirling_kinetic_generator_bottomtop_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/stirling_kinetic_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/stirling_kinetic_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/stirling_kinetic_generator_leftrightback_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/stirling_kinetic_generator_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/stirling_kinetic_generator_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/stirling_kinetic_generator_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/water_kinetic_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/water_kinetic_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/water_kinetic_generator_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/water_kinetic_generator_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/wind_kinetic_generator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/wind_kinetic_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/wind_kinetic_generator_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/kinetic/wind_kinetic_generator_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/generator/reactor/nuclear_reactor_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/chunk_loader_side_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/condenser_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/condenser_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/condenser_left_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/condenser_right_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/condenser_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_bottler_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_bottler_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_distributor_bottomtop_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_distributor_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_distributor_leftrightback_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_regulator_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_regulator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_regulator_left_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_regulator_right_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_spreader_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_spreader_sides_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/liquid_heat_exchanger_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/liquid_heat_exchanger_left_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/liquid_heat_exchanger_right_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/pump_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/pump_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/solar_distiller_sides_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/solar_distiller_sides_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/solar_distiller_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/solar_distiller_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/steam_generator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/steam_generator_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/steam_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/steam_generator_left_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/steam_generator_right_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/tank_side_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/tank_side_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/weighted_fluid_distributor_in_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/weighted_fluid_distributor_in_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/weighted_fluid_distributor_out_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/fluid/weighted_fluid_distributor_out_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/industrial_electrolyzer_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/industrial_electrolyzer_sides_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/batch_crafter_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/batch_crafter_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/batch_crafter_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/batch_crafter_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/industrial_workbench_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/industrial_workbench_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/item_buffer_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/item_buffer_frontback_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/item_buffer_frontback_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/magnetizer_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/magnetizer_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/rci_lzh_sides_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/rci_rsh_sides_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_bottom_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_bottom_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_left_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_left_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_right_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_right_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/sorting_machine_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/teleporter_sides_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/teleporter_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/terraformer_sides_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/tesla_coil_sides_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/tesla_coil_sides_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/weighted_item_distributor_in_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/weighted_item_distributor_in_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/weighted_item_distributor_out_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/misc/weighted_item_distributor_out_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/blast_furnace_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/blast_furnace_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/blast_furnace_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/blast_furnace_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/block_cutter_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/block_cutter_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/centrifuge_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/centrifuge_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/centrifuge_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/fermenter_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/fermenter_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/fermenter_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/induction_furnace_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/induction_furnace_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/metal_former_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/metal_former_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/ore_washing_plant_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/ore_washing_plant_left_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/advanced/ore_washing_plant_right_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/canner_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/canner_left_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/canner_right_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/chemical_reaction_pool_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/classic_canner_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/classic_canner_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/classic_canner_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/compressor_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/electric_furnace_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/extractor_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/extractor_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/heated_chemical_reaction_pool_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/heated_chemical_reaction_pool_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/heated_chemical_reaction_pool_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/iron_furnace_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/macerator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/macerator_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/recycler_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/recycler_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/processing/basic/solid_canner_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/advanced_miner_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/advanced_miner_bottom_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/advanced_miner_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/advanced_miner_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/crop_harvester_sides_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/crop_harvester_sides_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/crop_harvester_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/crop_harvester_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/cropmatron_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/cropmatron_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/cropmatron_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/cropmatron_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/cropmatron_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/miner_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/miner_bottom_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/miner_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/resource/miner_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/classic_mass_fabricator_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/classic_mass_fabricator_back_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/classic_mass_fabricator_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/classic_mass_fabricator_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/classic_mass_fabricator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/classic_mass_fabricator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/classic_mass_fabricator_left.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/classic_mass_fabricator_left_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/classic_mass_fabricator_left_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/classic_mass_fabricator_right.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/classic_mass_fabricator_right_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/classic_mass_fabricator_right_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/mass_fabricator_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/mass_fabricator_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/mass_fabricator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/mass_fabricator_left_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/mass_fabricator_right_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/matter_generator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_left_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_right_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/replicator_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/scanner_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/scanner_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/scanner_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/scanner_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/uu_assembly_bench_side_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/uu_assembly_bench_side_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/uu_assembly_bench_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/machine/uu/uu_assembly_bench_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/personal/energy_o_mat_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/personal/energy_o_mat_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/personal/trade_o_mat_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/personal/trade_o_mat_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/steam/coke_kiln_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_batbox_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_batbox_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_batbox_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_cesu_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_cesu_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_cesu_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfe_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfe_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfe_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfe_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfsu_back_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfsu_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfsu_left_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfsu_right_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/chargepad/chargepad_mfsu_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/wiring/storage/electrolyzer_sides_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-15 |
| `assets/mhera/textures/blocks/fluid/ethanol_still.png` | new | Alex9125 / Era Ecosystem | CC BY-SA 4.0 | 农厨纪元原乙醇素材，随乙醇移入机电纪元 | 2026-12-17 |
| `assets/mhera/textures/blocks/fluid/ethanol_still.png.mcmeta` | new | Alex9125 / Era Ecosystem | CC BY-SA 4.0 | 农厨纪元原乙醇素材，随乙醇移入机电纪元 | 2026-12-17 |
| `assets/mhera/textures/blocks/fluid/ethanol_flow.png` | new | Alex9125 / Era Ecosystem | CC BY-SA 4.0 | 农厨纪元原乙醇素材，随乙醇移入机电纪元 | 2026-12-17 |
| `assets/mhera/textures/blocks/fluid/ethanol_flow.png.mcmeta` | new | Alex9125 / Era Ecosystem | CC BY-SA 4.0 | 农厨纪元原乙醇素材，随乙醇移入机电纪元 | 2026-12-17 |
| `assets/mhera/textures/items/cell/ethanol_cell.png` | new | Alex9125 / Era Ecosystem | CC BY-SA 4.0 | 农厨纪元原乙醇素材，随乙醇移入机电纪元 | 2026-12-17 |
| `assets/mhera/textures/items/bucket_contents/ethanol.png` | new | Alex9125 / Era Ecosystem | CC BY-SA 4.0 | 农厨纪元原乙醇素材，随乙醇移入机电纪元 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/ethanol.json` | new | Machinera 项目 | LGPL-3.0-only | 乙醇储存、发电和农厨纪元精馏联动百科词条 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/ethanol.json` | new | Machinera 项目 | LGPL-3.0-only | 乙醇储存、发电和农厨纪元精馏联动百科词条 | 2026-12-17 |
| `assets/mhera/textures/items/resource/dust/gypsum.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/resource/dust/sodium_sulfate.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/resource/precipitated_silica.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/resource/reinforced_rubber.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/resource/kelp_extract.png` | new | Machinera 项目 | CC BY-SA 4.0 | 海带浸膏像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/resource/boiler_descaler.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/resource/dust/steel.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/resource/gypsum_block.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/blocks/resource/gypsum_board.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/cell/sulfur_dioxide_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/cell/sulfur_trioxide_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/cell/sulfuric_acid_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/cell/hydrochloric_acid_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/cell/sodium_silicate_solution_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/cell/hydrolysate_cell.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/bucket_contents/sulfur_dioxide.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/bucket_contents/sulfur_trioxide.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/bucket_contents/sulfuric_acid.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/bucket_contents/hydrochloric_acid.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/bucket_contents/sodium_silicate_solution.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/textures/items/bucket_contents/hydrolysate.png` | new | Machinera 项目 | CC BY-SA 4.0 | 化工与建筑像素材质 `tools/art/ChemistrySprites.java` | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/sulfuric_acid.json` | new | Machinera 项目 | LGPL-3.0-only | 化学反应池产线与应用百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/sulfuric_acid.json` | new | Machinera 项目 | LGPL-3.0-only | 化学反应池产线与应用百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/hydrochloric_acid.json` | new | Machinera 项目 | LGPL-3.0-only | 化学反应池产线与应用百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/hydrochloric_acid.json` | new | Machinera 项目 | LGPL-3.0-only | 化学反应池产线与应用百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/gypsum.json` | new | Machinera 项目 | LGPL-3.0-only | 化学反应池产线与应用百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/gypsum.json` | new | Machinera 项目 | LGPL-3.0-only | 化学反应池产线与应用百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/sodium_silicate_solution.json` | new | Machinera 项目 | LGPL-3.0-only | 化学反应池产线与应用百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/sodium_silicate_solution.json` | new | Machinera 项目 | LGPL-3.0-only | 化学反应池产线与应用百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/zh_cn/hydrolysate.json` | new | Machinera 项目 | LGPL-3.0-only | 化学反应池产线与应用百科 | 2026-12-17 |
| `assets/mhera/era_wiki/entries/en_us/hydrolysate.json` | new | Machinera 项目 | LGPL-3.0-only | 化学反应池产线与应用百科 | 2026-12-17 |
| `assets/mhera/textures/blocks/generator/kinetic/kinetic_transmitter_in.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/blocks/generator/kinetic/kinetic_transmitter_in_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/blocks/generator/kinetic/kinetic_transmitter_in_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/blocks/generator/kinetic/kinetic_transmitter_out.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/blocks/generator/kinetic/kinetic_transmitter_out_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/blocks/generator/kinetic/kinetic_transmitter_out_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/era_wiki/entries/zh_cn/kinetic_transmitter.json` | new | Machinera 项目 | LGPL-3.0-only | 动能传递器机制与配方百科 | 2026-12-18 |
| `assets/mhera/era_wiki/entries/en_us/kinetic_transmitter.json` | new | Machinera 项目 | LGPL-3.0-only | 动能传递器机制与配方百科 | 2026-12-18 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_recycler_back.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_recycler_bottom.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_recycler_front.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_recycler_front_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_recycler_front_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_recycler_leftright.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_recycler_leftright_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_recycler_leftright_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_recycler_top.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_recycler_top_active.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创机器像素稿 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/blocks/machine/fluid/fluid_recycler_top_active.png.mcmeta` | new | Machinera 项目 | CC BY-SA 4.0 | 工作动画帧时长 `tools/art/MachineSprites.java` | 2026-12-18 |
| `assets/mhera/textures/gui/guifluidrecycler.png` | new | Machinera 项目 | CC BY-SA 4.0 | 流体回收机原创 176x166 GUI 面板贴图 | 2026-12-18 |
| `assets/mhera/era_wiki/entries/en_us/fluid_recycler.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写流体回收机英文百科词条 | 2026-12-18 |
| `assets/mhera/era_wiki/entries/zh_cn/fluid_recycler.json` | new | Machinera 项目 | LGPL-3.0-only | 独立编写流体回收机中文百科词条 | 2026-12-18 |
| `assets/mhera/geo/advanced_batpack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/alloy_chestplate.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/batpack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/cf_pack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/electric_jetpack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/energy_pack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/hazmat_armor.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/jetpack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/nano_armor.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何（修正左腿 UV）](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/nano_pack_advanced_batpack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/nano_pack_batpack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/nano_pack_electric_jetpack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/nano_pack_energy_pack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/nano_pack_jetpack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/night_vision_goggles.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/quantum_armor.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/quantum_pack_advanced_batpack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/quantum_pack_batpack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/quantum_pack_electric_jetpack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/quantum_pack_energy_pack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/quantum_pack_jetpack.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/solar_helmet.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/geo/static_boots.geo.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备几何](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/advanced_scanner.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/black_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/blue_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/brown_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/chainsaw.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/chemical_sprayer.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/containment_box.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/crowbar.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/cutter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/cyan_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/debug_item.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/diamond_drill.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/drill.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/electric_treetap.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/electric_wrench.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/foam_sprayer.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/forge_hammer.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/frequency_transmitter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/gray_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/green_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/high_pressure_flamethrower.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/iridium_drill.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/light_blue_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/light_gray_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/lime_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/magenta_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/meter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/mining_laser.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/nano_saber.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/nano_saber_active.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/obscurator.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/orange_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/pink_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/purple_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/red_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/rubber_bark_blade.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/scanner.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/tool_box.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/treetap.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/white_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/wind_meter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/wrench.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/models/item/yellow_painter.json` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具模型](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/armor/extra_armor_layer_1.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备贴图](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/armor/extra_armor_layer_1_glowmask.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备贴图](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/armor/hazmat_layer_1.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备贴图](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/armor/hazmat_layer_1_glowmask.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备贴图](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/armor/nano_layer_1.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备贴图](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/armor/nano_layer_1_glowmask.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备贴图](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/armor/packs_layer_1.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备贴图](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/armor/packs_layer_1_glowmask.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备贴图](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/armor/packs_layer_1_nano.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备贴图](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/armor/packs_layer_1_nano_glowmask.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备贴图](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/armor/packs_layer_1_quantum.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备贴图](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/armor/packs_layer_1_quantum_glowmask.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备贴图](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/armor/quantum_layer_1.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备贴图](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/armor/quantum_layer_1_glowmask.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备贴图](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/item/tools_atlas.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具图集](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/item/tools_atlas_cat4.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创工具图集](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/qa/armor3d/nano_layer_2.png` | new | ngdaniel1404 | CC BY-SA 4.0 | [原创装备纹理原稿（留档）](https://github.com/Alexme9125/Machinera/pull/121) | 2026-12-23 |
| `assets/mhera/textures/items/armor/compressed_gas_jetpack.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/JetpackSprites.java` | 2026-12-24 |
| `assets/mhera/geo/compressed_gas_jetpack.geo.json` | new | ngdaniel1404、Machinera 项目 | CC BY-SA 4.0 | 沿用本项目 `jetpack` 背带与装甲接口，独立设计推进器 | 2026-12-24 |
| `assets/mhera/geo/nano_pack_compressed_gas_jetpack.geo.json` | new | ngdaniel1404、Machinera 项目 | CC BY-SA 4.0 | 沿用本项目 `nano_pack_jetpack` 背带与装甲接口，独立设计推进器 | 2026-12-24 |
| `assets/mhera/geo/quantum_pack_compressed_gas_jetpack.geo.json` | new | ngdaniel1404、Machinera 项目 | CC BY-SA 4.0 | 沿用本项目 `quantum_pack_jetpack` 背带与装甲接口，独立设计推进器 | 2026-12-24 |
| `assets/mhera/textures/items/armor/high_voltage_electric_jetpack.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创像素稿 `tools/art/JetpackSprites.java` | 2026-12-24 |
| `assets/mhera/geo/high_voltage_electric_jetpack.geo.json` | new | ngdaniel1404、Machinera 项目 | CC BY-SA 4.0 | 沿用本项目 `electric_jetpack` 背带与装甲接口，独立设计推进器 | 2026-12-24 |
| `assets/mhera/geo/nano_pack_high_voltage_electric_jetpack.geo.json` | new | ngdaniel1404、Machinera 项目 | CC BY-SA 4.0 | 沿用本项目 `nano_pack_electric_jetpack` 背带与装甲接口，独立设计推进器 | 2026-12-24 |
| `assets/mhera/geo/quantum_pack_high_voltage_electric_jetpack.geo.json` | new | ngdaniel1404、Machinera 项目 | CC BY-SA 4.0 | 沿用本项目 `quantum_pack_electric_jetpack` 背带与装甲接口，独立设计推进器 | 2026-12-24 |
| `assets/mhera/era_wiki/entries/zh_cn/compressed_gas_jetpack.json` | new | Machinera 项目 | LGPL-3.0-only | 喷气背包飞行与补给说明 | 2026-12-24 |
| `assets/mhera/era_wiki/entries/zh_cn/high_voltage_electric_jetpack.json` | new | Machinera 项目 | LGPL-3.0-only | 喷气背包飞行与补给说明 | 2026-12-24 |
| `assets/mhera/era_wiki/entries/en_us/compressed_gas_jetpack.json` | new | Machinera 项目 | LGPL-3.0-only | 喷气背包飞行与补给说明 | 2026-12-24 |
| `assets/mhera/era_wiki/entries/en_us/high_voltage_electric_jetpack.json` | new | Machinera 项目 | LGPL-3.0-only | 喷气背包飞行与补给说明 | 2026-12-24 |
| `assets/mhera/textures/gui/jetpack_hud.png` | new | Machinera 项目 | CC BY-SA 4.0 | 原创喷气背包飞行仪表 `tools/art/JetpackHudSprites.java` | 2026-12-24 |
| `assets/mhera/textures/items/tool/electric/quantum_saber.png` | new | Advera 项目 | CC BY-SA 4.0 | 从冒险纪元迁入的量子光剑粒子贴图，原图 `assets/avera/textures/item/quantum_saber.png` | 2026-12-25 |
| `assets/mhera/textures/items/tool/electric/quantum_saber_active.png` | new | Advera 项目 | CC BY-SA 4.0 | 从冒险纪元迁入的量子光剑粒子贴图，原图 `assets/avera/textures/item/quantum_saber_active.png` | 2026-12-25 |
| `assets/mhera/era_wiki/entries/zh_cn/quantum_saber.json` | new | Machinera 项目 | LGPL-3.0-only | 量子光剑合成与充电说明 | 2026-12-25 |
| `assets/mhera/era_wiki/entries/en_us/quantum_saber.json` | new | Machinera 项目 | LGPL-3.0-only | 量子光剑合成与充电说明 | 2026-12-25 |
