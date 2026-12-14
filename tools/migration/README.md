# 纪元 3.9.9 世界副本升级工具

`migrate.py` 在停服状态下把 3.9.9 的世界写入新的 4.0.0 副本。源目录只读，不会启动游戏、给玩家补发物品或推进机器。4.0.0 的副本不能降级，回退时须恢复原版服务端、模组、配置和原世界。

## 适用范围

工具使用 Python 3.9 以上版本的标准库，要求支持 POSIX 文件锁和原子重命名的本地文件系统。只接受下表中相同 Minecraft、加载器及版本的组合。计算纪元仅支持 26.1.2。

| Minecraft | 加载器 | DataVersion | 试服 Java |
| --- | --- | ---: | ---: |
| 1.19.2 | Forge 43.5.0 | 3120 | 17 |
| 1.20.1 | Forge 47.4.28 | 3465 | 17 |
| 1.21.1 | NeoForge 21.1.265 | 3955 | 21 |
| 26.1.2 | NeoForge 26.1.2.128 | 4790 | 25 |
| 26.2 | NeoForge 26.2.0.95 | 4903 | 25 |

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

## 怎样判断结果

| 退出码 | 结果 | 操作 |
| ---: | --- | --- |
| 0 | `offline_verified` | 已核对副本文件、每项转换、原件和 JAR。先试开另一份复制品。 |
| 1 | 出错 | 查看终端中指明的文件、区块或字段。修正环境后重试。若来源或检查点改变，另选新目录。 |
| 2 | `needs_review` | 报告中存在未结算的细分 FE。保留记录和 `world.incomplete/`，不要试开。 |

- `manifest.json` 记录输入清单、配置、每个文件的输出摘要和记录摘要。断点按完整文件提交。每个已完成文件都对应 `records/<路径摘要>.json`，内容含记录位置、旧类型、单位、值、结果和单项摘要。区块以区域文件与绝对区块坐标定位，外置区块的数值明细归所属区域。
- `report.json` 汇总数量、退款和待核问题。进度、订单、金额等独立摘要写在 `preserved` 记录中。清单及报告可能含路径、物品和存档信息，请按世界备份保护。
- 中断后原样重新运行。已提交文件和记录逐个校验，未写完的记录从源文件重算。成功后再运行只读校验。若输出被游戏写过或原件发生变化，工具会停止。
- 通过离线核对后，将输出的 `world/` 再复制到全新的隔离服，并将已转换的 `config/` 合并到该测试实例。保留原审计目录不动。先核对注册、配方和组件日志，再加载各维度、离线玩家物品、在途订单及多方块。保存、停服、重启，按同一时间边界核对能量、退款、物品和账户。未决差异全部处理后再决定是否启用。

## 字段与账目

映射以 [records.py](records.py)、[trade.py](trade.py) 和 [data_files.py](data_files.py) 为准。方块记录依据 `id`、所在区块和坐标识别。物品在 Forge 使用 `tag`，在 NeoForge 使用 `components` 及其中的 `minecraft:custom_data`。递归覆盖世界内嵌玩家、离线玩家、末影箱、装备、实体、掉落物、载具、箱子和可识别的嵌套物品。

| 所有者 | 3.9.9 记录 | 4.0.0 处理 |
| --- | --- | --- |
| 机电纪元 | `stored_energy`、`mhera_energy`、`eu`，含 `machine.eu` 和 `generator.stored_energy` | `fe` 为 Long。分开转换 `credit_fe`、`offer_fe`、`output`、`water_fraction` 和 `mhera_amplifier`，保留加工 tick 与液量。旧面板权限分别复制到物品和流体掩码。 |
| 机电纪元物品 | `mhera_energy` 或 `mhera:eu`，独立的 `mhera_mounted_jetpack` 或 `mhera:mounted_jetpack` | 按加载器写入 `mhera_fe` 或 `mhera:fe`。挂载键增加 `_fe`，上限 120,000 FE。保留已装空电与未安装的区别。 |
| 冒险纪元 | `StoredEu`、`PendingEu`、`PendingFuelMaxEu` 及 NeoForge 的 `avera_*` | `fe`、`pending_fe`、`pending_max_fe_per_tick` 均为 Long，燃料和模式保留。 |
| 环保纪元 | 太阳能、量子、燃气与分子设备的储能、产能、总费用、已用和待用量 | `fe`、`pending_fe`、`total_fe`、`energy_used_fe`、`energy_in_fe` 分列，`production_fe` 为 Int。头盔 `EceraEnergy` 或 `ecera:eu` 写入物品 FE。 |
| 农厨纪元 | `cvera` 和物品 `cvera_machine` 的版本 1 | 版本 2。转换 `energy` 至 `fe`、`draw`、`reserve` 和 `signature.power`，保留 `paid`、`ticks`、库存与酒质。 |
| 物流纪元 | 站点根记录或 `trera` 子记录，终端 `treraTerminalEu` | 余额转为 FE，保留优先级、绑定、航线和已结算标志。在途货物只处理物品记录。 |
| 经贸纪元 | 铸币机、ATM、终端与仓库 `Storage[].N`、`storage[].n` | 终端别名值必须一致。燃料剩余量与总量分别转换。Forge 解析物品标签 SNBT，NeoForge 解析完整物品 SNBT。保留金额、面值、单号和支付状态。 |
| 计算纪元 | 机柜和 `cpera:eu_adapter` 的 `Energy.energy` | 原生 FE 按 1 倍校验，原样保留。 |
| 百科纪元 | `machine_recipe` 的 `energy_unit`、`energy_per_tick`、`total_energy` | 明确声明 EU 的配方转换为 FE。无单位的旧整型配方补记 EU。已是 FE、HU 或 KU 的保留。客户端收藏仍按原锚点链接旧设备的迁移说明。 |

- 旧 EU 按 NBT 原存储精度乘四，逐笔核对整 FE、待退 FE 和有理数余量。遇到非有限值、负值、溢出、别名冲突、已知容量越界或含余额的多件堆叠就停止。无法整除的 FE 留存精确分数，当前没有把这部分计入运行时余额的方案。
- 旧 LV、MV、HV、EV 分别变为对应的分流合流器，IV 变为四级分流合流器。保留主面，旧模式 0 映射至固定合流 2，旧模式 1 映射至固定分流 1。原变压器改名后模式不变。IV 每条支路上限为 8,192 FE/t，安装后检查直连与各支路负载。IV 主缓冲最多 163,840 FE，满电时另存 98,304 FE 至 `refund_fe`，由玩家持电池在设备上领取。物品形态可放置后领取。离线工具不会执行领取。
- 旧颜色 0 无法区分未染色与原来的黑色，迁移保留为未染色。需要黑色隔离的线路请重新上色。

## 支持边界和复验

五端实测范围与工件校验见 [VERIFICATION.md](VERIFICATION.md)。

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

脚本保留 `legacy.txt`、`audit/`、`initial.txt` 和 `restart.txt`。检查每个旧转换器的原始电量、模式、目标余额及两个 IV 的退款。试开后正向整排可发生合法传输，按全排合计 250,880 FE 核对，另核对每台上限与反向各台余额。
