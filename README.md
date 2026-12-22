# 鸣潮助手 · Android 原生客户端

非官方、个人自用的鸣潮数据助手，从 QQ 机器人插件生态移植为原生 Android App（Kotlin + Jetpack Compose）。

> 本项目与库洛游戏（Kuro Games）无任何关联，不包含游戏安装包、游戏素材或破解内容。
> 只调用库街区官方 App 使用的公开 HTTP 接口，账号风控风险由使用者自行承担。

## 移植来源（Credits）

本项目是以下开源项目的 **Android 原生重写**。接口路径、鉴权方式、数据字段与卡片信息结构来自这些项目；**仓库不包含它们的源代码**，Kotlin 实现为本项目自写。

| 项目 | 协议 | 在本项目中的参考内容 |
| --- | --- | --- |
| [Loping151/dsh-plugin-waves](https://github.com/Loping151/dsh-plugin-waves) | GPL-3.0 | **直接移植源头**：DSH QQ 机器人插件，功能范围与交互流程 |
| [Loping151/XutheringWavesUID](https://github.com/Loping151/XutheringWavesUID) | GPL-3.0 | 上游 bot 核心：角色/挑战/声骸/资源接口与卡片信息结构 |
| [erzaozi/waves-plugin](https://github.com/erzaozi/waves-plugin) | AGPL-3.0 | 声骸评分权重与词条梯度的展示参考 |
| [TomyJan/Yunzai-Kuro-Plugin](https://github.com/TomyJan/Yunzai-Kuro-Plugin) | MPL-2.0 | 抽卡记录、签到等功能的字段结构参考 |
| [xcw520/dsh-dania-theme](https://github.com/xcw520/dsh-dania-theme) | 无标准 LICENSE | `roleBox` 接口只认 `did + b-at` 的协议行为参考 |
| [2-07665/ww-echo-policy-calculator](https://github.com/2-07665/ww-echo-policy-calculator) | MIT（数据部分 GPL-3.0） | 角色专属声骸权重快照（65 个角色） |

因为上游核心项目为 GPL-3.0，本项目同样以 **GPL-3.0** 发布；上游项目名称与协议见 [NOTICE.md](NOTICE.md)。如果你要再分发，请保留本文件与 NOTICE 中的署名。

## 功能

- **登录**：手机号 + 短信验证码（极验 v4 由用户手动完成）；也支持粘贴已有 token。凭证只存 Android Keystore。
- **首页**：结晶波片/结晶单质、今日活跃、深塔/海墟剩余、游戏签到、数据坞、探索度、活动进度；体力按快照时间自动补算，并调用官方 `widget/refresh` 刷新快照。
- **角色**：角色图墙（卡片显示装备武器与精炼等级，按账号缓存、缺失时后台补拉）；详情含属性、伤害乘区指标（暴击期望 / 增伤区 / 综合指数，仅面板估算不含倍率）、武器、声骸（逐词条）、共鸣链、技能，支持分享长图。
- **挑战**：深塔 / 海墟 / 矩阵 / 全息。
- **抽卡**：用「唤取记录」链接或 `record_id` 导入，卡池统计、五星时间线、分池筛选。
- **工具**：公告与资讯、Wiki（分类 / 条目 / 官方图文正文）、资源简报、培养计算、兑换码、声骸评分、排行（当前为锁定态）、诊断原始响应（已脱敏）。
- **设置**：后台签到/体力提醒（WorkManager）、导出打码、ROM 保活引导。

声骸评分支持逐词条档位（×N 档）、词条贡献分、按角色 `valid` 标记的 S/A/B/C 梯度、SSS/SS/S/A/B/C 评级、主词条命中加分，以及 3+2 套装组合方案。

内置 **65 个角色的专属权重**（来自 XWUID 权重快照，按角色自动匹配，词条梯度和推荐主词条也按角色取），权重页可手动覆盖。

新角色不用等发版：导入时按 roleId 直接从 XWUID Resources 拉取 `calc.json`，端上转换后缓存（7 天），缓存过期自动刷新；拉取失败才回退通用画像。权重页也提供「从上游更新角色权重」手动刷新。

## 界面预览

| Wiki 图鉴 | 工具中心 |
| --- | --- |
| ![wiki](docs/screenshots/wiki-categories.png) | ![toolkit](docs/screenshots/toolkit.png) |

以上截图不含账号昵称、UID 或角色数据。

## 隐私与安全

- 不做遥测、埋点或账号上传；所有数据只在本机。
- `token` / `b-at` / 设备标识只进 Android Keystore；不写日志、不进导出。
- 诊断页的原始响应在写入前做脱敏与截断，只保留本机查看。
- 不实现验证码绕过、自动打码、游戏内自动化或任何外挂逻辑。
- 不打包游戏素材；角色立绘、图标、公告封面均运行时从官方 CDN 加载。
- **本仓库不包含**：真实账号数据、UID/角色 ID 截图、设备 ID、本地数据库、签名密钥与构建产物。发布前已按 `.gitignore` 白名单方式清理。

## 构建

要求：

- JDK 21
- Android SDK 37（compileSdk 37 / minor 2，minSdk 26，targetSdk 35）
- Gradle 9.8.2（使用仓库自带 wrapper）

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Release 包需要自备签名：在 `app/build.gradle.kts` 里添加你自己的 `signingConfigs`，不要把 keystore 提交进仓库。

## 目录

```
app/src/main/java/cn/local/waves/
  core/       依赖装配、开关
  data/       库街区 API 客户端、解析、缓存（SQLite）
  engine/     声骸评分与 3+2 优化（纯 Kotlin，可 JVM 单测）
  ui/         Compose 页面与设计系统
  worker/     后台任务
app/src/main/assets/game/   声骸权重种子表 + 角色专属权重（生成）
tools/gen_assets.mjs        重新生成种子表
tools/gen_role_weights.mjs  由 tools/weights/xwuid.json 生成角色专属权重
tools/weights/              XWUID 权重快照与 GPL-3.0 许可证
```

## 免责声明

本项目仅供学习与个人研究使用。接口来自库街区官方 App，可能随时变更；使用第三方客户端存在账号风控风险。请勿用于商业用途或大规模分发。游戏名称、角色与相关素材版权归库洛游戏所有。

## License

[GPL-3.0](LICENSE)。字体 Oswald、JetBrains Mono 使用 SIL Open Font License 1.1，许可证随字体放在 `app/src/main/assets/licenses/`。角色专属权重数据来自 XWUID-Resources（GPL-3.0），许可证与来源说明见 `tools/weights/`。