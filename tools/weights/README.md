# 角色专属声骸权重快照

`xwuid.json` 来自 [2-07665/ww-echo-policy-calculator](https://github.com/2-07665/ww-echo-policy-calculator)
的 `scripts/convert_weights/sources/xwuid.json`，对应上游
[XutheringWavesUID-Resources](https://cnb.cool/loping151/XutheringWavesUID-Resources)
commit `ce8fcc11c1c94e9360e1072e2e5594b55b4ceb56`（2026-11-12）。

- 数据部分按 **GPL-3.0** 提供，许可证见 `LICENSE-XWUID`
- 快照包含 65 个角色模板：`sub_props`、`skill_weight`、S/A/B 词条梯度、主词条推荐
- 本项目用 `tools/gen_role_weights.mjs` 转成 `app/src/main/assets/game/echo_role_weights.json`

更新方式：替换 `xwuid.json` 后执行 `node tools/gen_role_weights.mjs`。
