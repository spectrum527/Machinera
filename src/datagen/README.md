# 资源与数据包生成器 (`src/datagen`)

`generate_resources.py` 为五个发行目标生成适配对应数据包格式的模型、方块状态、物品定义、配方、战利品表与世界生成 JSON。静态纹理和双语语言文件分别位于仓库根目录 `assets/mhera/textures/` 与 `assets/mhera/lang/`，素材登记见 `assets/SOURCES.md`。配方布局依据 `spec/` 规格定义；锻造锤和板材切割剪刀合成后的保留及耐久损耗由对应平台物品实现。

各模块的 `generateMheraResources` / `processResources` 任务会自动运行生成器，输出到各模块的 `build/generated/mhera-resources/`。需要 Python 3.9 及以上，可用 `-Pmhera.python=/path/to/python3` 指定解释器。Forge 目标也可单独运行：

```sh
python3 src/datagen/generate_resources.py --target forge-1.19.2 --output build/generated/mhera-resources
python3 src/datagen/generate_resources.py --target forge-1.20.1 --output build/generated/mhera-resources
```

`--output` 指向可清空的生成目录，不要指向仓库源文件目录。生成结果以 `assets/`、`data/` 为顶层，直接合并进资源包：
- `forge-1.19.2` 使用复数目录 `recipes`、`loot_tables`、`tags/blocks`；
- `forge-1.20.1` 使用复数目录与 `forge:` 标签，额外生成 `assets/minecraft/atlases/blocks.json`、`minecraft:any_of` 战利品条件、`location` 方块放置进度条件以及 Curios 5.x 数据驱动背饰栏 JSON；
- `neoforge-1.21.1` 使用单数目录和 1.21 物品模型格式；
- `neoforge-26.1.2` 与 `neoforge-26.2` 额外生成 `assets/mhera/items/` 与装备定义，并使用 26.x 配方及树配置格式。

修改脚本后应分别运行五端构建与测试检查，验证资源加载、配方、世界生成、放置与重载行为。

## 可选生成开关

- `--extended-energy`（`-Pmhera.extendedEnergy=true`）：启用扩展储电与电缆资源。
- `--logistics`（`-Pmhera.logistics=true`，生产构建默认启用）：启用青铜/钢运输管、泵覆盖板、储罐与对应材料，并自动包含扩展能量与材料批次；传入 `-Pmhera.logistics=false` 可仅生成基础切片用于诊断。
- `--materials`（`-Pmhera.materials=true`）：单独启用被动材料批次（`--logistics` 已隐含该选项）。材料纹理与双语名称来自 `material-assets.tsv`，熔炉时长与经验值来自 `spec/registry/repair-smelting.tsv`。
