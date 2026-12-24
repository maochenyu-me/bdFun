# bdFun 二改功能记录

> 本文件记录 fork（maochenyu-me/bdFun）相对上游（QxTeak/bdFun）的全部二改功能与改动位置。

## 构建与发布（2026-12-24）
- 仅保留 arm64-v8a：`app/build.gradle.kts`（defaultConfig.ndk.abiFilters）
- 正式包包名后缀 `.release`：`app/build.gradle.kts`（release buildTypes.applicationIdSuffix）
- 默认版本号改为 0.0.1（与上游版本线断开）：`app/build.gradle.kts`（releaseVersion 默认值）
- 自定义签名 `kemiaomoretti`：本地 `keystore.properties` + `keystore/kemiaomoretti.jks`（均被 `.gitignore` 忽略）；CI 用 `KEMIAOMORETTI_*` secrets
- 本地构建脚本：`build-local.ps1`
- 自定义 GitHub 工作流（手动选 debug/release，正式包可选发 Release）：`.github/workflows/fork-build.yml`
- 检查更新通道指向 fork 的 Releases：
  - `infra/bili/src/main/kotlin/com/aritxonly/bdfun/infra/bili/update/GithubUpdateRepository.kt`
  - `infra/bili/src/main/kotlin/com/aritxonly/bdfun/infra/bili/update/GithubReleaseMapper.kt`
  - `infra/storage/src/main/kotlin/com/aritxonly/bdfun/infra/storage/update/UpdateDownloader.kt`
  - `infra/bili/src/test/resources/update/github-releases.json`（测试样本下载地址同步为 fork）
