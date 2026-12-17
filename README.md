<h1><img src="assets/brand/icon.png" width="56" height="56" align="absmiddle" alt=""> 机电纪元 (Machinera)</h1>

**简体中文** · [English](README.en.md)

![机电纪元 (Machinera) 项目封面](assets/brand/cover.jpg)

> `main` 维护 4.x，[Legacy](https://github.com/spectrum527/Machinera/tree/Legacy) 保留 3.9.9。升级 3.2.5 或 3.9.9 世界时，先退出游戏或停服，复制世界并保留原档。仅在相同 Minecraft 和加载器版本的副本上，把已安装的纪元模组一起换成 4.0.0。首次打开世界时，机电纪元会[自动备份并迁移](tools/migration/README.md)，失败时阻止加载。请保留原版模组和配置，4.x 世界无法降级。
> [4.0.0 变更与升级说明](docs/4.0.0.md)

**机电纪元 (Machinera / `mhera`)** 是 **纪元（Era）科技模组生态** 的核心工业模组，受 IC2 启发而制作，融合了大量自创机制与体系化科技玩法，涵盖 FE 电网、加工机器、管道物流与核工业体系。

## 游戏画廊

中文界面截图启用了 Modern UI；点击图片可查看原图。

<table>
  <tr>
    <td align="center">
      <a href="docs/gallery/01-machine-wall.png"><img src="docs/gallery/01-machine-wall.png" alt="设备墙" width="260"></a><br>
      设备墙
    </td>
    <td align="center">
      <a href="docs/gallery/zh-cn/01-gui-macerator.png"><img src="docs/gallery/zh-cn/01-gui-macerator.png" alt="打粉机（Modern UI）" width="260"></a><br>
      打粉机（Modern UI）
    </td>
    <td align="center">
      <a href="docs/gallery/zh-cn/02-gui-chemical-reaction-pool.png"><img src="docs/gallery/zh-cn/02-gui-chemical-reaction-pool.png" alt="化学反应池（Modern UI）" width="260"></a><br>
      化学反应池（Modern UI）
    </td>
  </tr>
</table>

## 下载与安装

以下是 4.0.0 本地构建的文件名。按 Minecraft 版本选择下表中的一个 JAR，放入对应实例的 `mods/` 目录。联机时客户端和专服安装同一份文件。

| Minecraft | 加载器 | Java | 下载 |
| --- | --- | ---: | --- |
| 1.19.2 | Forge 43.5.0 | 17 | `mhera-forge-1.19.2-4.0.0.jar` |
| 1.20.1 | Forge 47.4.28 | 17 | `mhera-forge-1.20.1-4.0.0.jar` |
| 1.21.1 | NeoForge 21.1.265 | 21 | `mhera-neoforge-1.21.1-4.0.0.jar` |
| 26.1.2 | NeoForge 26.1.2.128 | 25 | `mhera-neoforge-26.1.2-4.0.0.jar` |
| 26.2 | NeoForge 26.2.0.95 | 25 | `mhera-neoforge-26.2-4.0.0.jar` |

游玩的整体思路从寻找橡胶树、搭建第一台火力发电机与基础机器开始。详细起步路线、接线示例与进阶产线请参阅 [玩家指南与入门教程](docs/first-playable.md)；搭配同生态的 **百科纪元 (Wikiera)** 还可在游戏内直接浏览全套图文词条与合成配方。

铅酸电池可储存 800 万 FE，电能等级与能量水晶相同。磷酸铁锂电池和三元锂电池分别可储存 8,000 万和 1.6 亿 FE，电能等级与兰波顿水晶相同。用两种锂电池各两枚升级超高压储电箱，可制成特高压储电箱，再加工成特高压充电座。两台设备的容量均为 6.4 亿 FE，电网输入和输出上限均为 32,768 FE/t。与三元锂电池直接充放电时，速率最高可达 131,072 FE/t。设备存电充足时，约 61 秒可充满一枚空电池。

同口径的物品管或流体管可以混用不同材质。普通管面可收货、送货，主动取货需装抽吸嘴。注入嘴仅将所在面设为单向输出。物品可用染色管、限制管、红石分流管和管道分拣器控制去向。详见[管道运输规则](spec/logistics/routing.md)。

打开机器界面，可从面板外侧的齿轮按钮分别设置六面的自动化权限。漏斗和管道可以给机器供料、装入合适的电池，并从产物格或已加工完成的工作格收货。详见 [管嘴合成与面权限](spec/logistics/nozzles-and-side-access.md)。

The One Probe、JEI / EMI、Jade / WTHIT 和 Curios 均可按需安装。信息提示模组会显示机器的实际电量和储罐液量；Curios 提供背饰栏，安装后可把电池背包或电动喷气背包装在背饰位，并站上对应等级的充电座为其充电。详见 [联动与实测](spec/platform/optional-integrations.md)。

## 纪元（Era）模组生态

机电纪元 (`mhera`) 作为底层能源与工业核心，可与以下附属模组联动游玩：

| 附属模组 | 玩法方向与联动 | 当前进度 |
| --- | --- | --- |
| [经贸纪元 (Monetera)](https://github.com/Alexme9125/Monetera) | 自创的经营策略玩法，包括工业铸币、商业银行与动态经济 | 基本可玩 |
| [物流纪元 (Transitera)](https://github.com/spectrum527/Transitera) | 自创的实体物流玩法，包括自动运输船与电动货运无人机 | 基本可玩 |
| 农厨纪元 | 中央厨房流水线预制菜玩法，与农夫乐事联动 | 正在开发 |
| [环保纪元 (Ecolera)](https://github.com/Alexme9125/Ecolera) | 承接经典工业 2 高级太阳能附属的玩法，并加入自创的高级清洁能源玩法 | 正常维护 |
| 动力纪元 | 与机械动力（Create）联动 | 已出计划 |
| [冒险纪元 (Advera)](https://github.com/spectrum527/Advera) | 与各大冒险模组联动，让工业参与冒险模组的发展过程 | 基本可玩 |
| [计算纪元 (Computera)](https://github.com/MongolslingoNavy/computera-minecraft-mod) | 可编程计算机集群、终端脚本自动化与网络物流（当前仅支持 NeoForge 26.1.2） | 基本可玩 |
| [百科纪元 (Wikiera)](https://github.com/spectrum527/Wikiera) | 为机电纪元及所有现有附属模组提供游戏内百科全书 | 正常维护 |

**注：**“基本可玩”的进度落后于“正常维护”，意味着数值平衡或部分机制尚不完善，游玩时可能遇到流程不够流畅等问题。上述分布于 `spectrum527`、`Alexme9125` 与 `MongolslingoNavy` 账号下的纪元生态仓库均由同一作者与维护团队（Alex9125 / Era Ecosystem）统一维护。

## 开源协议与声明

本项目由社区独立创作与维护，**与 IndustrialCraft² 原作权利方无商业或官方隶属关系**。

- **源代码**：采用 **LGPL-3.0-only** 开源（[LICENSE](LICENSE) · [COPYING](COPYING)）。
- **原创游戏美术与资源**：采用 **CC BY-SA 4.0**（[LICENSE-ASSETS](LICENSE-ASSETS) · [逐项素材来源](assets/SOURCES.md)）。
- **项目图标与封面**：仅供标识本项目使用（[品牌标识条款](docs/branding.md)）。
- **权利与署名声明**：详见随发行包分发的 [NOTICE.md](NOTICE.md)。

## 参与开发与源码构建

维护团队承诺项目保持**开源、非营利**，官方构建免费下载。欢迎提交 PR，也欢迎就玩法开发、多版本维护、原创美术、文档或测试申请共创。报告问题时请附上 Minecraft 和加载器版本、复现步骤及实际结果。

[提交问题](https://github.com/spectrum527/Machinera/issues/new/choose) · [提交 PR](https://github.com/spectrum527/Machinera/compare) · [申请共创](https://github.com/spectrum527/Machinera/issues/new?template=co-creation.yml)

五个平台（Forge 1.19.2、Forge 1.20.1、NeoForge 1.21.1、NeoForge 26.1.2、NeoForge 26.2）均在同一 `main` 分支的单一 Gradle 工程下统一维护。在仓库根目录运行以下命令（Windows 使用 `gradlew.bat`）：

```sh
# 格式化与静态门禁检查 + 单元测试
./gradlew spotlessApply check

# 统一构建全部五端发行包（NeoForge 三端 + Forge 1.19.2 / 1.20.1 SRG 重混淆）
./gradlew build :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar

# 按需单独构建 NeoForge 三端或 Forge 两端
./gradlew :neoforge:1.21.1:jar :neoforge:26.1.2:jar :neoforge:26.2:jar
./gradlew :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar
```

## 鸣谢与友情链接
本项目获得来自LINUX.DO的社区支持：[LINUX.DO](https://linux.do)
