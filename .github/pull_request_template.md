## 变更摘要 / Summary

简要说明本次改动的目的与主要内容。

## 变更类型 / Type of Change

- [ ] Bug 修复 / Bug fix
- [ ] 新功能或玩法扩展 / Feature or gameplay addition
- [ ] 重构或性能优化 / Refactor or performance improvement
- [ ] 文档、本地化或美术资源 / Docs, localization, or assets
- [ ] 构建、测试或 CI / Build, tests, or CI

## 关联 Issue / Related Issues

- Closes #

## 验证方式 / Verification

列出本地运行的命令及关键结果（例如）：

```sh
./gradlew spotlessApply check
./gradlew build :forge:1.19.2:reobfJar
```

## 自查清单 / Checklist

- [ ] 代码已通过 `./gradlew spotlessApply check`（含 `checkCommonImports`、`checkAssetIsolation`、`spotlessCheck`）
- [ ] 改动已兼容四端目标（Forge 1.19.2 / NeoForge 1.21.1 / 26.1.2 / 26.2）
- [ ] 新增资源已在 `assets/SOURCES.md` 中正确登记
- [ ] 必要时已同步更新单元测试、文档或双语本地化
