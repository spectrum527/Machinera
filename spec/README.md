# spec/ — 行为规格

## 目录与模板

`spec/` 记录机电纪元 (**Machinera / `mhera`**) 的机器、能量网络、物流、配置、反应堆、平台与注册表行为规格（输入 / 输出 / 边界 / 失败模式与带单位数值表）。

## 模板

- [`_schema/machine.md`](_schema/machine.md) —— 机器行为、升级与自动化
- [`_schema/block.md`](_schema/block.md) / [`_schema/item.md`](_schema/item.md) —— 方块与物品
- [`_schema/recipe.md`](_schema/recipe.md) / [`_schema/gui.md`](_schema/gui.md) / [`_schema/energy.md`](_schema/energy.md) —— 配方、界面与能量
- 打粉机规格见[打粉机样板](machines/macerator.md)。

物流的管段容量、管嘴和配方见[物品管、流体管与泵盖](logistics/pipes.md)与[管嘴与六面权限](logistics/nozzles-and-side-access.md)。直管每刻到货量、出口分配、满仓重试及跨区块重连见[路由与恢复样本](logistics/routing.md)。

## 四目标与 Forge 1.19.2

39 项基础切片的输入、期望值和负例见[逐项规格](registry/mvp-39.md)。统一仓库中 `:forge:1.19.2`（Forge 43.5.0 / Java 17）的平台与基础机器契约分别见[Forge 1.19.2 平台契约](platform/forge-1.19.2.md)与[Forge 1.19.2 基础火力机宿主契约](machines/forge-1.19.2.md)。四端统一验证体系见[四目标统一构建与测试框架](platform/verification.md)。

## 2.3.0 零 Mixin 扩展体系

自 `2.3.0` 起，机电纪元向生态附属与第三方模组开放全套零 Mixin / 零私有反射扩展总线（`MachineraExtensionProvider` SPI、命名流体单元 `CellFamily`/`CellPlatform`、全机器与热工/燃料/UU/查看器注册表、核反应堆 `ReactorComponentRegistry`、电网/导体/过压/电动物品 `EuItem` & `EuItems`/混穿套装 `ArmorEffects.SuitPiece`、热能 `WorldHeatSource`/动能 `WorldKineticSource`/共享转子 `RotorRegistry`、升级 SPI `UpgradeIds` & `UpgradeRegistry`、对称 `MachineAutomation`、`EraMachineSupport` 及 `BlockEntity.class` 动态 HUD 探针），同时 100% 向下兼容 `2.2.2` 二进制契约。详见[附属模组与零 Mixin 扩展接入指南](../docs/ADDON_INTEGRATION.md)。
