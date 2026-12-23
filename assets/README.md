# 机电纪元 / Machinera 美术工作区

本目录存放 **机电纪元 / Machinera（`mhera`）** 打包进入各平台发行 JAR 的生产资源，按 `mhera` 命名空间组织。例如打粉机正面纹理路径为 `assets/mhera/textures/blocks/machine/processing/basic/macerator_front.png`。

| 目录（相对本目录） | 内容 |
|---|---|
| `mhera/textures/blocks/{machine,generator,general}/` | 机器工作面、发电机、通用壳体及方向面 |
| `mhera/textures/blocks/wiring/` | 电缆世界模型、储电箱、充电台、变压器 |
| `mhera/textures/items/` | 物品图标、线缆手持图、装备图标及各档状态 |
| `mhera/textures/models/armor/` 与 `mhera/equipment/` | 盔甲与装备穿戴层纹理及图层索引 |
| `mhera/geo/` 与 `mhera/textures/armor/` | 立体装备、背包、发光遮罩 |
| `mhera/models/item/` 与 `mhera/textures/item/` | 工具手持模型与共享图集 |
| `mhera/gui/` | 机器与能源设备 GUI 贴图及布局元数据 |
| `mhera/era_wiki/` | 百科纪元（Wikiera）内置中英双语指南资源包 |

1. 按[纹理规格](../spec/assets/textures.md)新增或维护资源路径，使用空白画布独立创作；同一纹理供多个模型使用时只交付一次。
2. 每个纳入版本追踪的生产资源必须在 [SOURCES.md](SOURCES.md) 中以 `| <path> | new | ... |` 登记作者、来源、许可与日期，并由 Gradle `checkAssetIsolation` 任务自动门禁校验。工作草图保存在打包目录之外。
3. 项目原创游戏美术、模型与音效统一采用 `CC BY-SA 4.0`（代码与内置百科文档采用 `LGPL-3.0-only`）；品牌标识见[品牌条款](../docs/branding.md)。严禁将已废弃的 `ia2` 或 `ic2` 命名空间资源重新引入打包目录。
4. [对象与纹理目录](CATALOG.md)说明 `mhera:` 注册对象清单与纹理批次划分，[逐文件来源与哈希](PRODUCTION-TEXTURES.csv)与[来源登记](SOURCES.md)记录成品资源的校验哈希、作者与许可归属。

## 立体装备与工具

[ngdaniel1404 的原始贡献](https://github.com/spectrum527/Machinera/pull/121)包含装备几何、贴图、工具模型和首版渲染实现。五端共用 [ArmorVisuals](../src/minecraft/shared/src/main/java/com/machinera/mhera/client/armor3d/ArmorVisuals.java)。增加新外观时先核对 `ArmorEffects.PIECES` 的装备槽位，再登记模型和图集。背包的胸部穿戴、第一人称和 Curios 背部外观使用同一套定义。

- 每个 `*.geo.json` 导出一个 Bedrock 1.12.0 几何体，立方体使用逐面 UV。支持立方体旋转，骨骼跟随原版人形模型。纳米和量子套装的头、躯干、手臂与大腿以首个立方体作为内衬，第三人称显示时按内衬尺寸适配皮肤外层。
- 胸甲需要 `armorBody`、`armorRightArm` 和 `armorLeftArm`。独立背包还需要 `armorBack`。套装背部变体仅需 `armorBack`，可选 `armorWings`。基础贴图缺失或关键骨骼为空时保留原版显示。发光遮罩缺失时仍可画基础贴图。带纹饰的护甲沿用原版模型。
- 以 `models/item/painter.json` 为滚筒刷模板。修改后在仓库根目录运行 `python3 tools/art/generate_painters.py --write`，按图集顺序更新 16 色变体。省略 `--write` 可只做一致性检查。
- `qa/armor3d/nano_layer_2.png` 是作者提供的备用贴图原稿。立体纳米套装的四个部位共用 `nano_layer_1.png`。备用原稿留存于仓库，发行包排除 `qa/` 目录。

## 机器工作动画

在仓库根目录运行以下命令，可从[机器各面清单](../src/datagen/machine-surfaces.tsv)和[像素绘制程序](../tools/art/MachineSprites.java)重新生成机器贴图并更新登记。生产构建直接打包已生成的文件。

```sh
java tools/art/MachineSprites.java
python3 tools/art/register_machine_art.py
```

每格 16×16 像素。待机模型和背包物品使用静态图，工作模型按 `.png.mcmeta` 的帧时长循环播放纵向排列的八帧。动画只表示机器在运转，画面中的液位、物料与循环相位不代表实际库存或配方进度。变压器的 `active` 属性表示升压模式，用静态箭头表示方向。
