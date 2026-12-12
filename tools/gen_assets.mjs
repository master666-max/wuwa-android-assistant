// 重新生成 app/src/main/assets/game/*.json —— 声骸评分器的种子表。
//
// 用法（开发机跑一次，产物提交进仓库）：
//   node tools/gen_assets.mjs
//
// 这里的数字是「可调口径的种子值」，不是官方权威数值。若要贴近真实游戏，改下面这张
// 表再重跑即可；运行时用户也能在应用内覆盖，覆盖不进仓库。
import { writeFileSync, mkdirSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const outDir = join(here, "..", "app", "src", "main", "assets", "game");
mkdirSync(outDir, { recursive: true });

const VERSION = 1;
const TODAY = new Date().toISOString().slice(0, 10);

// key -> { name, perRoll, percent, aliases }
const subProps = {
  atkPct: { name: "攻击加成", perRoll: 9.0, percent: true, aliases: ["攻击加成", "攻击百分比"] },
  hpPct: { name: "生命加成", perRoll: 9.0, percent: true, aliases: ["生命加成", "生命百分比"] },
  defPct: { name: "防御加成", perRoll: 11.4, percent: true, aliases: ["防御加成", "防御百分比"] },
  atkFlat: { name: "攻击", perRoll: 40, percent: false, aliases: ["小攻击", "攻击"] },
  hpFlat: { name: "生命", perRoll: 395, percent: false, aliases: ["小生命", "生命"] },
  defFlat: { name: "防御", perRoll: 40, percent: false, aliases: ["小防御", "防御"] },
  critRate: { name: "暴击率", perRoll: 8.4, percent: true, aliases: ["暴击率", "暴击"] },
  critDmg: { name: "暴击伤害", perRoll: 16.8, percent: true, aliases: ["暴击伤害", "爆伤"] },
  energyRegen: { name: "共鸣效率", perRoll: 9.6, percent: true, aliases: ["共鸣效率", "充能效率"] },
  basicDmg: { name: "普攻伤害", perRoll: 9.0, percent: true, aliases: ["普攻伤害", "普通攻击伤害"] },
  heavyDmg: { name: "重击伤害", perRoll: 9.0, percent: true, aliases: ["重击伤害"] },
  introDmg: { name: "谐度伤害", perRoll: 9.0, percent: true, aliases: ["谐度伤害", "谐奏伤害"] },
  resoSkiDmg: { name: "共鸣技能伤害", perRoll: 9.0, percent: true, aliases: ["共鸣技能伤害"] },
  liberDmg: { name: "共鸣解放伤害", perRoll: 9.0, percent: true, aliases: ["共鸣解放伤害"] },
  fixedDmg: { name: "固定伤害", perRoll: 9.0, percent: true, aliases: ["固定伤害"] },
  elemDmg: { name: "属性伤害加成", perRoll: 9.0, percent: true, aliases: ["属性伤害加成", "气动伤害加成", "热熔伤害加成", "导电伤害加成", "衍射伤害加成", "湮灭伤害加成", "冷凝伤害加成"] },
};

const mainProps = {
  1: ["hpFlat", "defFlat", "atkFlat"],
  3: ["hpPct", "defPct", "atkPct", "critRate", "energyRegen", "basicDmg", "heavyDmg", "resoSkiDmg", "liberDmg", "elemDmg"],
  4: ["hpPct", "defPct", "atkPct", "critRate", "critDmg", "basicDmg", "heavyDmg", "introDmg", "fixedDmg"],
};

const profiles = [
  {
    id: "general_crit",
    name: "通用·双爆输出",
    preferredMain: ["atkPct", "critRate", "critDmg", "basicDmg", "heavyDmg", "introDmg", "fixedDmg", "elemDmg"],
    weights: {
      critRate: 2.0, critDmg: 1.4, atkPct: 1.0, energyRegen: 0.9,
      basicDmg: 0.8, heavyDmg: 0.8, introDmg: 0.8, resoSkiDmg: 0.8, liberDmg: 0.8,
      fixedDmg: 0.9, elemDmg: 0.9, atkFlat: 0.4, hpPct: 0.3, defPct: 0.2, hpFlat: 0.0, defFlat: 0.0,
    },
  },
  {
    id: "general_flat",
    name: "通用·泛用过渡",
    preferredMain: ["atkPct", "critRate", "critDmg", "energyRegen", "fixedDmg", "elemDmg"],
    weights: {
      critRate: 1.5, critDmg: 1.2, atkPct: 1.0, energyRegen: 1.0, atkFlat: 0.6,
      hpPct: 0.6, defPct: 0.4, basicDmg: 0.6, heavyDmg: 0.6, introDmg: 0.6,
      resoSkiDmg: 0.6, liberDmg: 0.6, fixedDmg: 0.6, elemDmg: 0.6, hpFlat: 0.1, defFlat: 0.1,
    },
  },
];

const ascension = { maxLevel: 25, expToMaxByCost: { 1: 12800, 3: 32000, 4: 62000 } };

const write = (file, obj) => {
  writeFileSync(join(outDir, file), JSON.stringify(obj, null, 2) + "\n", "utf8");
  console.log("wrote", file);
};

write("echo_sub_props.json", { _comment: "声骸副词条标定表（种子值，可覆盖）。", version: VERSION, stats: subProps });
write("echo_main_props.json", { _comment: "每个 cost 可选主词条集合。", version: VERSION, byCost: mainProps });
write("echo_suit_weights.json", { _comment: "评分画像（权重表）种子。", version: VERSION, mainBonus: 10, profiles });
write("echo_ascension.json", { _comment: "声骸强化曲线种子（回本参考）。", version: VERSION, ...ascension });
write("manifest.json", {
  version: VERSION,
  generatedAt: TODAY,
  files: ["echo_sub_props.json", "echo_main_props.json", "echo_suit_weights.json", "echo_ascension.json"],
  provenance: "node tools/gen_assets.mjs 生成；数值为可调种子口径，非官方权威。",
});
