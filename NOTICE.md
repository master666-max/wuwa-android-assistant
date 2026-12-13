# NOTICE

本项目的功能设计、接口协议与卡片信息结构参考了以下项目。仓库不包含这些项目的源代码；如与上游有任何冲突，以上游协议为准。

## 移植与参考项目

1. **Loping151/dsh-plugin-waves**
   - 协议：GPL-3.0
   - 角色：本项目直接移植的 bot 插件源头（功能范围、交互流程）
   - https://github.com/Loping151/dsh-plugin-waves

2. **Loping151/XutheringWavesUID**
   - 协议：GPL-3.0
   - 角色：上游 bot 核心；角色面板、深塔/海墟/矩阵/全息、资源简报、声骸评分等接口与信息结构
   - https://github.com/Loping151/XutheringWavesUID

3. **erzaozi/waves-plugin**
   - 协议：AGPL-3.0
   - 角色：声骸词条权重、词条频谱与评分展示的参考
   - https://github.com/erzaozi/waves-plugin

4. **TomyJan/Yunzai-Kuro-Plugin**
   - 协议：MPL-2.0
   - 角色：抽卡记录、签到等功能的字段结构参考
   - https://github.com/TomyJan/Yunzai-Kuro-Plugin

5. **xcw520/dsh-dania-theme**
   - 协议：仓库未提供标准 LICENSE
   - 角色：`/aki/roleBox/akiBox/*` 只认 `did + b-at` 的协议行为参考（仅行为事实，未复制代码）
   - https://github.com/xcw520/dsh-dania-theme

6. **2-07665/ww-echo-policy-calculator**
   - 协议：MIT（封装代码）；其中权重快照数据部分为 GPL-3.0
   - 角色：提供 XWUID 角色专属权重快照（65 个角色，上游 XWUID-Resources commit `ce8fcc1`）；本项目的 `tools/weights/xwuid.json` 与生成的 `echo_role_weights.json` 由此而来
   - https://github.com/2-07665/ww-echo-policy-calculator
   - 上游资源：https://cnb.cool/loping151/XutheringWavesUID-Resources
   - 许可证：`tools/weights/LICENSE-XWUID`
   - 运行时：App 会对未内置的角色按 roleId 请求该资源库的 `calc.json`（只发角色 ID，不带账号数据），端上转换后缓存 7 天；权重页可手动刷新

## 第三方库与资源

- AndroidX / Jetpack Compose / Material 3 — Apache-2.0
- OkHttp — Apache-2.0
- Coil — Apache-2.0
- kotlinx.coroutines — Apache-2.0
- Kotlin — Apache-2.0
- **Oswald** 字体 — SIL Open Font License 1.1（`app/src/main/assets/licenses/Oswald-OFL.txt`）
- **JetBrains Mono** 字体 — SIL Open Font License 1.1（`app/src/main/assets/licenses/JetBrainsMono-OFL.txt`）

## 游戏素材

本仓库不包含《鸣潮》游戏素材。界面中的角色立绘、图标与公告封面由官方 CDN 在运行时加载，版权归库洛游戏所有。本项目为非官方工具，与库洛游戏无关联。