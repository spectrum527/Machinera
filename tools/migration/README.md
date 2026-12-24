# 从 3.2.5 或 3.9.9 升级到 4.0.0

## 直接更换 JAR

1. 完全退出游戏或停服。复制世界，只在副本上升级。保留原世界、旧版模组和配置，确认有足够空间容纳一个完整世界和转换中的文件。建议预留两倍存档大小以上的空闲空间。
2. 保持 Minecraft、加载器和其他模组的版本不变。把已安装的纪元模组一起换成对应平台的 4.0.0 JAR，移走旧 JAR。只装了机电纪元的玩家只需换一个文件。
3. 照常打开世界或启动专服。机电纪元会先备份，核对通过后自动迁移，再继续加载。无需安装 Python 或运行命令。大世界首次打开需要时间，请等游戏完成。保存后再次打开不会重复迁移。

自动升级由机电纪元执行，支持下表中的五个平台。单人模式在本机处理，多人世界由服务端处理。存档记录的纪元模组须同为 3.2.5 或同为 3.9.9。旧电量先按 1 EU = 4 FE 换算，再四舍五入到整数 FE。正好 0.5 FE 时向上取整，小数不会阻止进入世界。缺少旧世界所用的模组、版本不符或电量记录冲突时会停止加载。普通新世界和已升级的世界无需转换。

| Minecraft | 加载器 | DataVersion | 试服 Java |
| --- | --- | ---: | ---: |
| 1.19.2 | Forge 43.5.0 | 3120 | 17 |
| 1.20.1 | Forge 47.4.28 | 3465 | 17 |
| 1.21.1 | NeoForge 21.1.265 | 3955 | 21 |
| 26.1.2 | NeoForge 26.1.2.128 | 4790 | 25 |
| 26.2 | NeoForge 26.2.0.95 | 4903 | 25 |

## 备份和恢复

- 在世界文件夹旁找到 `mhera-backups/<世界名和时间等标识>/world/`。例如单人世界的备份在 `saves/mhera-backups/` 下。每次使用独立目录，保留旧备份。完整备份包含世界内的玩家、维度、数据包和服务端配置，不复制正在使用的 `session.lock`。可在备份的 `world/` 内用上一级的 `SHA256SUMS` 核对文件。
- 游戏启动时会先读取全局配置。机电纪元在模组初始化期间单独转换可识别的旧版 `ecera-common.toml`、`trera/general.json` 和 `mnera/custom_mint_recipes.json`。改动前的原件留在同目录，文件名以 `.pre-4-<编号>.bak` 结尾。全局配置由多个世界共享，即使随后打开世界失败，也会保留已转换的配置。
- 请保留 `config/ecera-common.toml.last-fe.bak` 和 `ecera-common.toml.pre-4-*.bak`。前者记录环保纪元启动时加载的 FE 配置。旧版重新补回 EU 字段后，机电纪元会逐项比对两版共用的设置，保留与上次 FE 记录相同的值。如果没有 FE 记录，则用升级前备份中的 EU 值换算后比对。明确以 `EuPerTick` 结尾的旧功率项仍按 EU/t 换算。
- 如果旧版配置已被重复换算，或者两种备份都已丢失，请先退出游戏，用首次升级前确认无误的 3.x 配置恢复 `ecera-common.toml`。从未改过设置的玩家也可以先把这个文件移到别处，再启动 4.0.0 生成默认配置。机电纪元不会自动缩小已有的 FE 数值。
- 部分 `.mca` 区域文件末尾缺少扇区填充。只要文件头和索引指向的记录完整，机电纪元会在副本中补齐末尾的零字节。未被索引引用的旧实体不会重新出现。记录截断、索引越界或扇区重叠仍会阻止升级，请保留原件，勿删除区域文件或手动补零。
- 备份、转换或校验失败会阻止进入世界。单人游戏可返回选档，专服停止启动。在 `logs/latest.log` 搜索 `Machinera migration failed`，查看出错文件和原因。只有 `world/` 是完整备份，不要打开 `world.incomplete/` 或 `stage.incomplete/`。
- 机电纪元在副本上转换，只在核对后替换有变化的文件，最后替换 `level.dat`。替换失败会尝试恢复原文件。若写入被强制中断或恢复失败，世界内的 `.mhera-migration-incomplete` 会阻止再次加载，文件中记录了对应的备份路径。请勿直接删除标记。
- 需要恢复时，先完全退出或停服。把出错的整个世界目录移到别处，将完整备份中的 `world/` 复制到原位置并改回原名，避免混入新旧文件。用 4.0.0 打开恢复的副本会重新尝试升级。回到 3.x 时须同时恢复原来的 JAR 和配置。**4.x 世界不能降级。**

## 可选的 3.9.9 离线工具

`migrate.py` 在停服状态下把 3.9.9 的世界写入新的 4.0.0 副本。源目录只读，不会启动游戏、给玩家补发物品或推进机器。4.0.0 的副本不能降级，回退时须恢复原版服务端、模组、配置和原世界。

### 离线工具的适用范围

工具使用 Python 3.9 以上版本的标准库，要求支持 POSIX 文件锁和原子重命名的本地文件系统。只接受上表中相同 Minecraft、加载器及版本的组合。计算纪元仅支持 26.1.2。

1. 完全关闭服务器或单人游戏，保留可独立恢复的 3.9.9 实例。用取得发行包时的校验清单核对 JAR。工具会验证存档的 FML 模组表、版本、目标和两端实际安装包的元数据，记录 SHA-256。它不验证发行人身份。
2. 准备相同模组组合的 4.0.0 实例。第三方 JAR 原样保留。将全部 JAR 放在各自的 `mods/` 根目录。元数据不能核实的嵌套依赖会阻止迁移。
3. 预留至少源世界和配置总大小的两倍空间，另为试开副本预留空间。输出目录必须是新的空目录，或上次运行留下的完整检查点。源世界、各模组目录和输出目录不能重叠。不要让两次转换共用同一输出目录。
4. 从机电纪元仓库根目录执行下列命令。把示例路径换成本地路径，路径含空格时加引号。

```sh
python3 -B tools/migration/migrate.py \
  /srv/era399/world /srv/audits/world-400 \
  --source-mods /srv/era399/mods \
  --config /srv/era399/config \
  --target-mods /srv/era400/mods
```

省略 `--source-mods` 时使用源世界同级的 `mods`。省略 `--config` 时使用源模组目录同级的 `config`。世界内的 `serverconfig` 和 `datapacks` 随世界复制。世界外只处理纪元各模组的配置，写入审计目录内单独的 `config/`。服务器本身、模组、其他模组配置、玩家白名单和世界外的第三方数据库需由原实例保留。

### 怎样判断离线结果

| 退出码 | 结果 | 操作 |
| ---: | --- | --- |
| 0 | `offline_verified` | 已核对副本文件、每项转换、原件和 JAR。先试开另一份复制品。 |
| 1 | 出错 | 查看终端中指明的文件、区块或字段。修正环境后重试。若来源或检查点改变，另选新目录。 |
| 2 | `needs_review` | 保留报告和 `world.incomplete/`，核实报告中的问题后再试开。单纯的舍入差额不会触发此状态。 |

- `manifest.json` 记录输入清单、配置、每个文件的输出摘要和记录摘要。断点按完整文件提交。每个已完成文件都对应 `records/<路径摘要>.json`，内容含记录位置、旧类型、单位、值、结果和单项摘要。区块以区域文件与绝对区块坐标定位，外置区块的数值明细归所属区域。
- `report.json` 汇总数量、退款和待核问题。进度、订单、金额等独立摘要写在 `preserved` 记录中。清单及报告可能含路径、物品和存档信息，请按世界备份保护。
- 同版工具中断后原样重新运行。旧版工具的检查点采用不同的舍入规则，请从原件重新转换到新目录。已提交文件和记录逐个校验，未写完的记录从源文件重算。成功后再运行只读校验。若输出被游戏写过或原件发生变化，工具会停止。
- 通过离线核对后，将输出的 `world/` 再复制到全新的隔离服，并将已转换的 `config/` 合并到该测试实例。保留原审计目录不动。先核对注册、配方和组件日志，再加载各维度、离线玩家物品、在途订单及多方块。保存、停服、重启，按同一时间边界核对能量、退款、物品和账户。未决差异全部处理后再决定是否启用。

## 字段与账目

JAR 内的升级逻辑使用同一套字段规则。离线工具的映射以 [records.py](records.py)、[trade.py](trade.py) 和 [data_files.py](data_files.py) 为准。方块记录依据 `id`、所在区块和坐标识别。物品在 Forge 使用 `tag`，在 NeoForge 使用 `components` 及其中的 `minecraft:custom_data`。递归覆盖世界内嵌玩家、离线玩家、末影箱、装备、实体、掉落物、载具、箱子和可识别的嵌套物品。

| 所有者 | 3.x 记录 | 4.0.0 处理 |
| --- | --- | --- |
| 机电纪元 | `stored_energy`、`mhera_energy`、`eu`，含 `machine.eu` 和 `generator.stored_energy` | `fe` 为 Long。分开转换 `credit_fe`、`offer_fe`、`output`、`water_fraction` 和 `mhera_amplifier`，保留加工 tick 与液量。旧面板权限分别复制到物品和流体掩码。 |
| 机电纪元物品 | `mhera_energy` 或 `mhera:eu`，独立的 `mhera_mounted_jetpack` 或 `mhera:mounted_jetpack` | 按加载器写入 `mhera_fe` 或 `mhera:fe`。挂载键增加 `_fe`，普通飞行模块上限 400,000 FE。保留已装空电与未安装的区别。 |
| 冒险纪元 | `StoredEu`、`PendingEu`、`PendingFuelMaxEu` 及 NeoForge 的 `avera_*` | `fe`、`pending_fe`、`pending_max_fe_per_tick` 均为 Long，燃料和模式保留。 |
| 环保纪元 | 太阳能、量子、燃气与分子设备的储能、产能、总费用、已用和待用量 | `fe`、`pending_fe`、`total_fe`、`energy_used_fe`、`energy_in_fe` 分列，`production_fe` 为 Int。头盔 `EceraEnergy` 或 `ecera:eu` 写入物品 FE。 |
| 农厨纪元 | `cvera` 和物品 `cvera_machine` 的版本 1 | 版本 2。转换 `energy` 至 `fe`、`draw`、`reserve` 和 `signature.power`，保留 `paid`、`ticks`、库存与酒质。 |
| 物流纪元 | 站点根记录或 `trera` 子记录，终端 `treraTerminalEu` | 余额转为 FE，保留优先级、绑定、航线和已结算标志。在途货物只处理物品记录。 |
| 经贸纪元 | 铸币机、ATM、终端与仓库 `Storage[].N`、`storage[].n` | 终端别名值必须一致。燃料剩余量与总量分别转换。Forge 解析物品标签 SNBT，NeoForge 解析完整物品 SNBT。保留金额、面值、单号和支付状态。 |
| 计算纪元 | 机柜和 `cpera:eu_adapter` 的 `Energy.energy` | 原生 FE 按 1 倍校验，原样保留。 |
| 百科纪元 | `machine_recipe` 的 `energy_unit`、`energy_per_tick`、`total_energy` | 明确声明 EU 的配方转换为 FE。无单位的旧整型配方补记 EU。已是 FE、HU 或 KU 的保留。客户端收藏仍按原锚点链接旧设备的迁移说明。 |

- JAR 和离线工具都在换算后取整。例如 0.1 EU 对应 0.4 FE，存为 0 FE。0.125 EU 对应 0.5 FE，存为 1 FE。离线明细中的 `remainder_fe` 是换算值减去入账和退款后的差额，可以为负。原本就支持小数的发电输出和水力发电余量保留精度。
- 分子重组仪已用和待用的两笔电量同时进位时，如果旧记录相符，待用电量最多计入剩余额度。非有限值、负值、溢出、别名冲突、已知容量越界或含余额的多件堆叠仍会阻止迁移。
- 旧 LV、MV、HV、EV 分别变为对应的分流合流器，IV 变为四级分流合流器。保留主面，旧模式 0 映射至固定合流 2，旧模式 1 映射至固定分流 1。原变压器改名后模式不变。IV 每条支路上限为 8,192 FE/t，安装后检查直连与各支路负载。IV 主缓冲最多 163,840 FE，满电时另存 98,304 FE 至 `refund_fe`，由玩家持电池在设备上领取。物品形态可放置后领取。离线工具不会执行领取。
- 旧颜色 0 无法区分未染色与原来的黑色，迁移保留为未染色。需要黑色隔离的线路请重新上色。

## 支持边界和复验

五端自动升级与离线工具的复验范围见 [VERIFICATION.md](VERIFICATION.md)。

支持 Java 版大端 NBT、GZip、zlib、无压缩 Anvil 区域和外置 `.mcc`，以及已登记的 JSON、TOML 和 ZIP 数据包结构。工作目录内的符号链接、异常调色板、缺失实体、未知区域编码、过大记录和可识别但未解析的旧引用会停止转换。单个 NBT 解压和 ZIP 条目上限为 64 MiB。未识别的第三方私有二进制容器、外部数据库、脚本和自定义序列化不在保证范围内，使用这些格式时先为其补读写器。离线核对无法替代玩家重连、多人领取和跨区块运输测试。

```sh
python3 -B -m unittest discover -s tools/migration -v
```

[verify_fixture.py](verify_fixture.py) 可以在临时实例用两套真实发行 JAR 建样并测试两次独立启动。需要已安装相同版本的专服目录（包含 `libraries/` 和 `unix_args.txt`）、对应 JDK 及测试环境已接受的 `eula.txt`。脚本只监听回环地址，要求两个实例目录都尚不存在。以下例子使用完整组合。两次都改用 `--core-only` 可测试单装机电、下界及潜影盒。两次都省略组合参数可测精简组合。

```sh
python3 -B tools/migration/verify_fixture.py 1.20.1 /tmp/era-399-test \
  --launcher /srv/forge-1.20.1 --java /opt/jdk17/bin/java \
  --eula /srv/forge-1.20.1/eula.txt --mods /srv/era399/mods --full --create
python3 -B tools/migration/verify_fixture.py 1.20.1 /tmp/era-400-test \
  --launcher /srv/forge-1.20.1 --java /opt/jdk17/bin/java \
  --eula /srv/forge-1.20.1/eula.txt --mods /srv/era400/mods --full \
  --source /tmp/era-399-test/world
```

如要测试 JAR 内的自动升级，在第二条命令中加 `--automatic`。测试 3.2.5 时两条命令均加 `--legacy-version 3.2.5`，第一条命令改用相应的旧版模组目录。给自动升级测试加 `--reject corrupt`、`--reject backup` 或 `--reject interrupted`，可以分别验证损坏文件、备份路径被占用和上次写入中断的拒绝路径。每次使用新的测试目录。

默认离线测试保留 `legacy.txt`、`audit/`、`initial.txt` 和 `restart.txt`。检查每个旧转换器的原始电量、模式、目标余额及两个 IV 的退款。试开后正向整排可发生合法传输，按全排合计 250,880 FE 核对，另核对每台上限与反向各台余额。
