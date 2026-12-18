<h1><img src="assets/brand/icon.png" width="56" height="56" align="absmiddle" alt=""> 机电纪元 (Machinera)</h1>

**简体中文** · [English](README.en.md)

![机电纪元 (Machinera) 项目封面](assets/brand/cover.jpg)

> `main` 分支维护 4.x，[Legacy](https://github.com/spectrum527/Machinera/tree/Legacy) 分支保留 3.9.9。升级 3.2.5 或 3.9.9 存档前，请先退出游戏或停服并复制存档备份，仅在相同 Minecraft 与加载器版本的副本上将已安装的纪元模组一并替换为 4.x。首次打开存档时，机电纪元会[自动备份并迁移](tools/migration/README.md)，迁移失败将阻止加载。请保留原有的 3.x 模组文件与配置备份，4.x 存档无法降级。
> [4.0.0 变更与升级说明](docs/4.0.0.md)

机电纪元（Machinera，Mod ID：`mhera`）是纪元（Era）科技模组生态的核心工业模组，受 IndustrialCraft² 启发并加入多项原创机制，包含 FE 电网与矿物化工机器，并提供物品和流体管道及核反应堆。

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

按 Minecraft 版本选择对应的 `4.1.0` 构建包，放入游戏实例的 `mods/` 目录。多人联机时，客户端与专服需安装同一份 JAR。

| Minecraft | 加载器 | Java | 构建产物 |
| --- | --- | ---: | --- |
| 1.19.2 | Forge 43.5.0 | 17 | `mhera-forge-1.19.2-4.1.0.jar` |
| 1.20.1 | Forge 47.4.28 | 17 | `mhera-forge-1.20.1-4.1.0.jar` |
| 1.21.1 | NeoForge 21.1.265 | 21 | `mhera-neoforge-1.21.1-4.1.0.jar` |
| 26.1.2 | NeoForge 26.1.2.128 | 25 | `mhera-neoforge-26.1.2-4.1.0.jar` |
| 26.2 | NeoForge 26.2.0.95 | 25 | `mhera-neoforge-26.2-4.1.0.jar` |

起步流程、接线示例与产线说明见 [玩家指南与入门教程](docs/first-playable.md)。同时安装百科纪元（Wikiera）可在游戏内查阅图文词条与机器配方。模组可选兼容 JEI 与 EMI 配方查询、Jade / WTHIT / The One Probe 信息提示以及 Curios 饰品栏，详见 [可选联动说明](spec/platform/optional-integrations.md)。

## 纪元（Era）模组生态

机电纪元（`mhera`）为以下同生态模组提供电力与工业支持。

| 附属模组 | 玩法方向与联动 | 当前进度 |
| --- | --- | --- |
| [经贸纪元 (Monetera)](https://github.com/Alexme9125/Monetera) | 工业铸币、商业银行、村庄贸易与动态经济 | 基本可玩 |
| [物流纪元 (Transitera)](https://github.com/spectrum527/Transitera) | 电动智能运输船、货运无人机与远程站点调度 | 基本可玩 |
| [农厨纪元 (Cultivera)](https://github.com/spectrum527/Cultivera) | 作物培育、自动化烹饪与酿造产线，可选联动农夫乐事 | 正在开发 |
| [环保纪元 (Ecolera)](https://github.com/Alexme9125/Ecolera) | 高阶光伏、风力与水力发电、3×3×3 多方块机器、清洁燃气与热核聚变 | 正常维护 |
| 动力纪元 | 与机械动力（Create）联动 | 已出计划 |
| [冒险纪元 (Advera)](https://github.com/spectrum527/Advera) | 怪物魔力流体转化、装备模具复刻与冒险模组可选联动 | 基本可玩 |
| [计算纪元 (Computera)](https://github.com/MongolslingoNavy/computera-minecraft-mod) | 可编程计算机集群、终端脚本与容器网络物流（当前支持 NeoForge 26.1.2） | 基本可玩 |
| [百科纪元 (Wikiera)](https://github.com/spectrum527/Wikiera) | 纪元生态通用的游戏内交互式百科手册 | 正常维护 |

“基本可玩”早于“正常维护”阶段，部分数值平衡或机制仍在调整。纪元生态各仓库分布在 `spectrum527`、`Alexme9125` 与 `MongolslingoNavy` 三个 GitHub 账号下，均由同一维护团队（Alex9125 / Era Ecosystem）开发维护。

## 开源协议与声明

本项目由社区独立开发维护，与 IndustrialCraft² 原作权利方无商业或官方隶属关系。

- 源代码采用 LGPL-3.0-only 许可（[LICENSE](LICENSE) · [COPYING](COPYING)）。
- 原创游戏美术与资源采用 CC BY-SA 4.0 许可（[LICENSE-ASSETS](LICENSE-ASSETS) · [素材来源清单](assets/SOURCES.md)）。
- 项目图标与封面仅供标识本项目使用（[品牌标识条款](docs/branding.md)）。
- 权利与署名说明见随发行包分发的 [NOTICE.md](NOTICE.md)。

## 参与开发与源码构建

本项目保持开源与非营利，构建包免费提供下载。欢迎提交 Pull Request，或参与玩法开发与多版本维护，也欢迎协助美术绘制和文档测试。反馈问题时请附上 Minecraft 与加载器版本、复现步骤和实际结果。

[提交问题](https://github.com/spectrum527/Machinera/issues/new/choose) · [提交 Pull Request](https://github.com/spectrum527/Machinera/compare) · [申请共创](https://github.com/spectrum527/Machinera/issues/new?template=co-creation.yml)

Forge（1.19.2、1.20.1）与 NeoForge（1.21.1、26.1.2 与 26.2）五个目标平台均在 `main` 分支的同一 Gradle 工程中维护。可在仓库根目录运行以下命令构建（Windows 使用 `gradlew.bat`）。

```sh
# 代码格式化、静态门禁检查与单元测试
./gradlew spotlessApply check

# 构建全部五端发行包（含 Forge 1.19.2 / 1.20.1 重混淆产物）
./gradlew build :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar

# 按需单独构建 NeoForge 三端或 Forge 两端
./gradlew :neoforge:1.21.1:jar :neoforge:26.1.2:jar :neoforge:26.2:jar
./gradlew :forge:1.19.2:reobfJar :forge:1.20.1:reobfJar
```

## 鸣谢与友情链接

本项目获得 LINUX.DO 社区支持：[LINUX.DO](https://linux.do)
