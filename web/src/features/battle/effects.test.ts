import { describe, expect, it } from "vitest";

import { effectOf } from "./effects";

describe("effectOf", () => {
  it("自分の攻撃は敵の絵だけを揺らし、攻撃の音", () => {
    expect(
      effectOf({
        type: "playerAction",
        command: "attack",
        isParalyzed: false,
        damage: 100,
        playerHp: 1000,
        enemyHp: 900
      })
    ).toMatchObject({ effect: { kind: "shake", target: "enemy" }, se: "attack" });
  });

  it("しびれて動けなかったら、自分のビリビリ", () => {
    expect(
      effectOf({ type: "playerAction", command: "attack", isParalyzed: true, damage: 0, playerHp: 1000, enemyHp: 1000 })
    ).toMatchObject({ effect: { kind: "sprite", sprite: "numbnessSelf" }, se: "numbness-self" });
  });

  it("敵の強攻撃と必殺技は画面を強く揺らす", () => {
    const strong = effectOf({ type: "enemyAction", action: "strongAttack", damage: 850, playerHp: 150, enemyHp: 1000 });
    const deathblow = effectOf({ type: "enemyAction", action: "deathblow", damage: 150, playerHp: 0, enemyHp: 1000 });

    expect(strong).toMatchObject({
      effect: { kind: "shake", target: "screen", strength: "strong" },
      se: "strong-attack"
    });
    expect(deathblow).toMatchObject({ effect: { kind: "shake", strength: "strong" }, se: "special" });
  });

  it("バフは上向き、デバフは下向きの矢印。自分へのものは画面全体、敵のものは敵の絵に出し、攻撃か防御かで色を分ける", () => {
    expect(
      effectOf({ type: "playerAction", command: "attackBuff", isParalyzed: false, damage: 0, playerHp: 1, enemyHp: 1 })
    ).toMatchObject({
      effect: { kind: "arrow", target: "player", direction: "up", stat: "attack" },
      se: "attack-buff"
    });
    expect(effectOf({ type: "enemyAction", action: "defenceBuff", damage: 0, playerHp: 1, enemyHp: 1 })).toMatchObject({
      effect: { kind: "arrow", target: "enemy", direction: "up", stat: "defence" }
    });
    expect(effectOf({ type: "enemyAction", action: "attackDebuff", damage: 0, playerHp: 1, enemyHp: 1 })).toMatchObject(
      {
        effect: { kind: "arrow", target: "player", direction: "down", stat: "attack" },
        se: "debuff"
      }
    );
  });

  it("属性変化は暗転、リターンは時計、必殺技は目のカットイン", () => {
    expect(
      effectOf({ type: "enemyAction", action: "changeAttribute", damage: 0, playerHp: 1, enemyHp: 1 })
    ).toMatchObject({
      effect: { kind: "darken" },
      se: "change-attribute"
    });
    expect(effectOf({ type: "rewound", to: 2 })).toMatchObject({ effect: { sprite: "rewindClock" }, se: "rewind" });
    expect(effectOf({ type: "specialApplied", turn: 5, action: "provocation" })).toMatchObject({
      effect: { sprite: "specialEye" },
      se: "special"
    });
  });

  it("カットインは、ほかの演出より長く待つ", () => {
    const attack = effectOf({ type: "enemyAction", action: "attack", damage: 1, playerHp: 1, enemyHp: 1 });
    const special = effectOf({ type: "specialApplied", turn: 5, action: "attack" });

    expect(special.durationMs).toBeGreaterThan(attack.durationMs);
  });
});
