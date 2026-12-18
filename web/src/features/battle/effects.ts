import type { BattleEventModel, EnemyAction } from "@/domain/battle/battle";
import type { SeKey } from "@/shared/sound/sound";

/** 絵のコマ送り（同梱の `fx-*.webp`） */
export type BattleSprite = "rewindClock" | "specialEye" | "numbnessEnemy" | "numbnessSelf";

/**
 * イベント 1 つの見せ方。`shake`: 揺れ（`enemy` は敵の絵だけ、`screen` は画面全体）/
 * `arrow`: バフ・デバフの矢印（`player` は画面全体、`enemy` は敵の絵の範囲に散らす。攻撃は赤、防御は青。バフは上へ、デバフは下へ）/
 * `sprite`: コマ送り / `darken`: 暗転（属性変化）/ `none`: 文言だけ
 */
export type BattleEffect =
  | { readonly kind: "shake"; readonly target: "enemy" | "screen"; readonly strength: "weak" | "strong" }
  | {
      readonly kind: "arrow";
      readonly target: "player" | "enemy";
      readonly direction: "up" | "down";
      readonly stat: "attack" | "defence";
    }
  | { readonly kind: "sprite"; readonly sprite: BattleSprite }
  | { readonly kind: "darken" }
  | { readonly kind: "none" };

/** イベント 1 つの演出。`se` は鳴らす効果音（無ければ null）、`durationMs` は次のイベントまで待つ時間 */
export type BattleEffectPlan = {
  readonly effect: BattleEffect;
  readonly se: SeKey | null;
  readonly durationMs: number;
};

const SHORT_MS = 700;
const NORMAL_MS = 900;
const LONG_MS = 1200;
const DARKEN_MS = 1400;
const REWIND_MS = 1800;
const SPECIAL_MS = 2000;

const NONE: BattleEffect = { kind: "none" };

const plan = (effect: BattleEffect, se: SeKey | null, durationMs: number): BattleEffectPlan => ({
  effect,
  se,
  durationMs
});

const ENEMY_ACTION_PLANS = {
  attack: plan({ kind: "shake", target: "screen", strength: "weak" }, "attack", NORMAL_MS),
  strongAttack: plan({ kind: "shake", target: "screen", strength: "strong" }, "strong-attack", NORMAL_MS),
  fixedAttack: plan({ kind: "shake", target: "screen", strength: "weak" }, "fixed-attack", NORMAL_MS),
  deathblow: plan({ kind: "shake", target: "screen", strength: "strong" }, "special", LONG_MS),
  defend: plan(NONE, "defend", SHORT_MS),
  attackBuff: plan({ kind: "arrow", target: "enemy", direction: "up", stat: "attack" }, "attack-buff", LONG_MS),
  defenceBuff: plan({ kind: "arrow", target: "enemy", direction: "up", stat: "defence" }, "defence-buff", LONG_MS),
  concentration: plan(NONE, "concentration", NORMAL_MS),
  provocation: plan(NONE, "provocation", NORMAL_MS),
  fullRecovery: plan(NONE, "full-recovery", LONG_MS),
  rateRecovery: plan(NONE, "rate-recovery", LONG_MS),
  changeAttribute: plan({ kind: "darken" }, "change-attribute", DARKEN_MS),
  numbness: plan({ kind: "sprite", sprite: "numbnessEnemy" }, "numbness-enemy", LONG_MS),
  attackDebuff: plan({ kind: "arrow", target: "player", direction: "down", stat: "attack" }, "debuff", LONG_MS),
  defenceDebuff: plan({ kind: "arrow", target: "player", direction: "down", stat: "defence" }, "debuff", LONG_MS)
} as const satisfies Record<EnemyAction, BattleEffectPlan>;

/** イベントの演出を決める（揺れ・矢印・コマ送り・暗転と効果音、次のイベントまでの時間） */
export const effectOf = (event: BattleEventModel): BattleEffectPlan => {
  if (event.type === "playerAction") {
    if (event.isParalyzed) return plan({ kind: "sprite", sprite: "numbnessSelf" }, "numbness-self", LONG_MS);
    if (event.command === "attack")
      return plan({ kind: "shake", target: "enemy", strength: "weak" }, "attack", SHORT_MS);
    if (event.command === "defend") return plan(NONE, "defend", SHORT_MS);
    if (event.command === "attackBuff") {
      return plan({ kind: "arrow", target: "player", direction: "up", stat: "attack" }, "attack-buff", LONG_MS);
    }
    return plan({ kind: "arrow", target: "player", direction: "up", stat: "defence" }, "defence-buff", LONG_MS);
  }
  if (event.type === "enemyAction") return ENEMY_ACTION_PLANS[event.action];
  if (event.type === "checked") return plan(NONE, "check", SHORT_MS);
  if (event.type === "rewound") return plan({ kind: "sprite", sprite: "rewindClock" }, "rewind", REWIND_MS);
  if (event.type === "specialApplied") return plan({ kind: "sprite", sprite: "specialEye" }, "special", SPECIAL_MS);
  if (event.type === "stageCleared") return plan(NONE, null, LONG_MS);
  return plan(NONE, null, NORMAL_MS);
};
