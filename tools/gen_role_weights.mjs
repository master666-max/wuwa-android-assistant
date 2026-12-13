// 把 XWUID 权重快照转成 App 使用的「每角色权重」资产。
//
// 输入：tools/weights/xwuid.json —— 来自 2-07665/ww-echo-policy-calculator 对
// XutheringWavesUID-Resources（commit ce8fcc1）的快照，数据部分为 GPL-3.0。
// 输出：app/src/main/assets/game/echo_role_weights.json
//
// 用法：node tools/gen_role_weights.mjs
import { readFileSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const snapshot = JSON.parse(readFileSync(join(here, "weights", "xwuid.json"), "utf8"));
const outFile = join(here, "..", "app", "src", "main", "assets", "game", "echo_role_weights.json");

const STAT = {
  攻击: "atkFlat",
  "攻击%": "atkPct",
  生命: "hpFlat",
  "生命%": "hpPct",
  防御: "defFlat",
  "防御%": "defPct",
  暴击: "critRate",
  暴击伤害: "critDmg",
  共鸣效率: "energyRegen",
};

const SKILL = {
  普攻伤害加成: ["basicDmg", 0],
  重击伤害加成: ["heavyDmg", 1],
  共鸣技能伤害加成: ["resoSkiDmg", 2],
  共鸣解放伤害加成: ["liberDmg", 3],
};

const ELEM = new Set([
  "属性伤害加成",
  "气动伤害加成",
  "热熔伤害加成",
  "导电伤害加成",
  "衍射伤害加成",
  "湮灭伤害加成",
  "冷凝伤害加成",
]);

const num = (v) => (typeof v === "number" && Number.isFinite(v) ? v : 0);
const round = (v) => Math.round(v * 10000) / 10000;

function gradeKey(name) {
  if (STAT[name]) return STAT[name];
  if (SKILL[name]) return SKILL[name][0];
  if (ELEM.has(name)) return "elemDmg";
  return null;
}

function mainKey(name) {
  if (STAT[name]) return STAT[name];
  if (ELEM.has(name)) return "elemDmg";
  return null; // 治疗效果加成等没有对应 SubStat
}

const roles = {};
for (const [roleId, modes] of Object.entries(snapshot.templates || {})) {
  if (!/^\d+$/.test(roleId)) continue;
  const mode = modes.default || modes[Object.keys(modes)[0]];
  if (!mode) continue;

  const sub = mode.sub_props || {};
  const base = num(sub["技能伤害加成"]);
  const skillWeight = mode.skill_weight || [];
  const weights = {};
  for (const [cn, key] of Object.entries(STAT)) weights[key] = round(num(sub[cn]));
  for (const [, [key, index]] of Object.entries(SKILL)) {
    // 与快照项目一致：技能伤害权重 = 技能伤害加成 × skill_weight[index]。
    weights[key] = round(base * num(skillWeight[index]));
  }
  weights.introDmg = 0; // 快照无变奏权重
  weights.fixedDmg = 0;
  weights.elemDmg = 0; // 元素伤害只作主词条

  const preferredMain = new Set();
  for (const list of Object.values(mode.max_main_props || {})) {
    for (const name of list || []) {
      const key = mainKey(name);
      if (key) preferredMain.add(key);
    }
  }

  const tiers = {};
  for (const [list, tier] of [
    [mode.grade?.valid_b, "B"],
    [mode.grade?.valid_a, "A"],
    [mode.grade?.valid_s, "S"],
  ]) {
    for (const name of list || []) {
      const key = gradeKey(name);
      if (key) tiers[key] = tier;
    }
  }

  const fullName = (mode.name || `角色 ${roleId}`).trim();
  const [roleName, ...rest] = fullName.split("-");
  roles[roleId] = {
    name: fullName,
    roleName,
    label: rest.join("-"),
    weights,
    preferredMain: [...preferredMain],
    tiers,
  };
}

const out = {
  _comment: "角色专属声骸权重：由 XWUID 权重快照转换，数据 GPL-3.0；见 tools/weights/LICENSE-XWUID。",
  version: 1,
  source: snapshot.source || {},
  roles,
};
writeFileSync(outFile, JSON.stringify(out, null, 2) + "\n", "utf8");
console.log(`wrote ${Object.keys(roles).length} roles -> ${outFile}`);
