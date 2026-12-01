# 机电纪元 / Machinera 注册对象与纹理目录

`REGISTRY-ART-CATALOG.csv` 汇总了 `mhera:` 命名空间下的规划与已实现方块/物品对象及其对应纹理路径，每个命名空间 ID 占一行（记录于 2026-11-20，涵盖 292 个方块条目与 552 个物品条目，合并为 637 个独立 ID，其中 207 个同时具有方块与物品形态）。流体、实体与声音属于各自独立注册表，不计入方块或物品总数。

CSV 字段说明（沿用历史表头列名以保持工具兼容）：

- `registry_id`：`mhera:` 命名空间对象 ID。
- `runtime_block_1_2_4` / `runtime_item_1_2_4`：该 ID 是否对应方块或物品形态。
- `user_redraw_png_paths`：该对象在 `assets/mhera/textures/` 中对应的原创纹理路径列表；多朝向、工作态、作物阶段、电量档位与配色可归属同一行，多个 ID 亦可共享同一张纹理。
- `external_reference_only`：仅记录外部可选联动标记，不代表项目包含或再分发外部资源。
- `scope`：分批开发与资产交付范围标记，包括 `first_playable_target`、`energy_target`、`logistics_target`、`material_target` 等；标为 `observed_reference_only` 的条目属于规划储备列表，不代表当前版本已全部开放获取。

所有投产 PNG、GUI 布局、音效与百科资源的作者、许可与逐文件哈希见 [SOURCES.md](SOURCES.md) 与 [PRODUCTION-TEXTURES.csv](PRODUCTION-TEXTURES.csv)。
