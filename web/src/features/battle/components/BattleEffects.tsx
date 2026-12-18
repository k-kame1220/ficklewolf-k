import { AnimatePresence, motion } from "motion/react";

import { useBattleStore } from "../store";

import styles from "./Battle.module.css";
import BattleBuffArrows from "./BattleBuffArrows";

import type { BattleSprite } from "../effects";

const MS_PER_SECOND = 1000;
/** 暗転: 暗くなりきる時点と、明るくなり始める時点（演出の長さに対する割合） */
const DARKEN_FULL_AT = 0.3;
const DARKEN_FADE_AT = 0.7;
const DARKEN_TIMES = [0, DARKEN_FULL_AT, DARKEN_FADE_AT, 1];

const SPRITE_CLASSES = {
  rewindClock: styles.fxRewindClock,
  specialEye: styles.fxSpecialEye,
  numbnessEnemy: styles.fxNumbnessEnemy,
  numbnessSelf: styles.fxNumbnessSelf
} as const satisfies Record<BattleSprite, string | undefined>;

/** 画面の上に重ねる演出（暗転・自分へのバフとデバフの矢印・コマ送り）。演出の長さだけ出す。敵のバフの矢印は `BattleEnemy` が敵の絵に重ねる */
const BattleEffects = () => {
  const effect = useBattleStore(state => state.effect);

  const layer = (() => {
    if (effect === null) return null;
    const seconds = effect.plan.durationMs / MS_PER_SECOND;
    const shown = effect.plan.effect;
    if (shown.kind === "darken") {
      return (
        <motion.div
          key={effect.id}
          className={styles.fxDarken}
          initial={{ opacity: 0 }}
          animate={{ opacity: [0, 1, 1, 0] }}
          transition={{ duration: seconds, times: DARKEN_TIMES }}
        />
      );
    }
    if (shown.kind === "arrow" && shown.target === "player") {
      return (
        <div key={effect.id} className={styles.fxLayer}>
          <BattleBuffArrows
            effectId={effect.id}
            area="player"
            direction={shown.direction}
            stat={shown.stat}
            durationMs={effect.plan.durationMs}
          />
        </div>
      );
    }
    if (shown.kind === "sprite" && shown.sprite === "specialEye") {
      return (
        <div key={effect.id} className={styles.fxSpecialBackdrop}>
          <div
            className={[styles.fxSprite, styles.fxSpecialEye].join(" ")}
            style={{ animationDuration: `${String(effect.plan.durationMs)}ms` }}
          />
        </div>
      );
    }
    if (shown.kind === "sprite") {
      return (
        <div
          key={effect.id}
          className={[styles.fxSprite, SPRITE_CLASSES[shown.sprite]].join(" ")}
          style={{ animationDuration: `${String(effect.plan.durationMs)}ms` }}
        />
      );
    }
    return null;
  })();

  return (
    <div className={styles.fxLayer} aria-hidden="true">
      <AnimatePresence>{layer}</AnimatePresence>
    </div>
  );
};

export default BattleEffects;
