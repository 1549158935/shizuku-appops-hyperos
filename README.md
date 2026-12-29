# shizuku-appops-hyperos

一个基于 Shizuku 的安卓应用管理小工具：查看应用权限、运行时权限和 AppOps（应用操作）状态，并在授权后切换可用操作。不需要 root，界面采用 HyperOS 风格的大圆角卡片。

## 截图

| 应用列表与筛选 | 应用详情与权限 | 列表浏览 |
| --- | --- | --- |
| ![应用列表](https://aka.doubaocdn.com/s/ynLbWOePNV) | ![应用详情](https://aka.doubaocdn.com/s/2VsIdOlgee) | ![列表浏览](https://aka.doubaocdn.com/s/tw0InjIYlZ) |

## 下载

- Release APK：[shizuku-appops-hyperos-v1.0-test-release.apk](https://aka.doubaocdn.com/s/ZcuMjvCKAe)
- 源码包：[shizuku-appops-hyperos-source.zip](https://aka.doubaocdn.com/s/no6HQhMg2j)

> 当前构建为测试版；APK 已使用离线 keystore 正式签名。源码仓库不包含 keystore 与密码。

## 先说清楚来源与许可证

本应用基于 [OmniShizuku](https://github.com/krishna3163/OmniShizuku) 的 AppOps 模块修改而来，是 GPL-3.0 衍生作品：

- 原项目：OmniShizuku（AppOps 模块）
- 原作者：krishna3163
- 原项目地址：https://github.com/krishna3163/OmniShizuku
- 原项目许可证：GNU General Public License v3.0（GPL-3.0）
- 许可证全文：https://www.gnu.org/licenses/gpl-3.0.html

本应用保留上游署名，不删除原作者信息。分发修改版本时，必须同样以 GPL-3.0 开源，并保留上述作者与许可证声明。

## 当前状态

- **测试版**：应用内关于页只显示“测试版”。
- 免费下载、无广告、无内购、无统计 / 埋点 SDK、无登录、无自动更新检查、无联网公告。
- 修改日期：2026-12-29
- 制作完成时间：2026-12-29 20:00–21:00
- 本程序按“现状”提供，不提供任何担保，作者不对使用后果承担责任。

## 功能

- 应用列表与按权限浏览，支持系统应用、用户应用、停用、停止、特权应用、特殊存取等筛选和搜索。
- 应用详情：系统权限、运行时权限、AppOps 状态查看与切换；电池优化白名单信息。
- 通过 Shizuku UserService（shell uid 2000）执行特权命令，不请求 root。
- 设置页包含三个分区：
  - **外观**：主题色 / 强调色预设色盘与自定义颜色，即时预览、持久化保存、可恢复默认。
  - **语言**：简体中文、English、繁體中文，单选切换并持久化。
  - **关于**：测试版说明、免费 / 无广告 / 无内购声明、GPL-3.0 署名与许可证入口。

## 使用前提

1. 设备已安装并启动 [Shizuku](https://shizuku.rikka.app/)。
2. 安装本应用 APK，并在应用内授权 Shizuku。
3. 未授权时，界面只展示普通列表；停用、权限开关、强制停止等特权操作不会执行。

本应用不包含 root、刷机、解锁 Bootloader 等功能。

## 技术栈与依赖

- Kotlin + Android framework View（未使用 Jetpack Compose）。
- `minSdk 24`，`targetSdk 35`，`compileSdk 35`，build-tools `35.0.0`。
- 运行时依赖只有：
  - `dev.rikka.shizuku:api:13.1.5`
  - `dev.rikka.shizuku:provider:13.1.5`
- 无广告 SDK、统计 / 埋点 SDK、登录 SDK、内购组件或自动更新组件。

## 构建步骤

环境要求：JDK 17、Android SDK Platform 35、Build-Tools 35.0.0、Gradle 8.8。

```bash
# 1. 在工程根目录创建 local.properties（本机私有文件，已被 .gitignore 排除）：
#    sdk.dir=/path/to/Android/Sdk

# 2. 编译 Debug APK（仅供对照）：
gradle assembleDebug

# 3. 编译 Release APK：
gradle assembleRelease
```

输出位置：

- Debug：`app/build/outputs/apk/debug/app-debug.apk`
- Release：`app/build/outputs/apk/release/app-release.apk`

## Release 签名说明

仓库内只保留签名配置骨架：`app/build.gradle` 读取工程根目录的 `keystore.properties`；该文件不存在时，Release 不配置签名，公共克隆者仍可正常编译。

`keystore.properties`、keystore 文件（`*.jks` / `*.keystore` / `*.p12` / `*.pfx`）、store 密码和 key 密码均被 `.gitignore` 排除，不进入源码仓库。正式发布所用签名 keystore 与密码需离线单独备份；更换签名者需自行生成 keystore 并填写本地 `keystore.properties`，字段为 `storeFile`、`storePassword`、`keyAlias`、`keyPassword`。

## 主要修改

1. 界面调整为类似 HyperOS 风格；
2. 原文字按钮改为圆角矩形；
3. 拆分为独立应用以便单独分发；
4. 增加主题色色盘与三语言设置。

## 已知限制

当前没有真机 Shizuku 授权环境，权限 / AppOps 切换操作未在真机实测；以上结论基于代码审查、编译与签名校验。
