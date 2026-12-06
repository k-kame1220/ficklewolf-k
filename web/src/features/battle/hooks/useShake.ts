import { useAnimate, useReducedMotion } from "motion/react";
import { useEffect } from "react";

import { useBattleStore } from "../store";

const WEAK_SHAKE_PX = 6;
const STRONG_SHAKE_PX = 14;
const SHAKE_SECONDS = 0.4;
/** 揺れの 1 往復ごとに小さくする（2 往復目は半分） */
const SHAKE_DECAY = 0.5;

/**
 * 揺れの演出。`target` が今の演出の揺れの対象（`enemy`・`screen`）と同じなら、返した `ref` の要素を左右に揺らす。
 * 端末の「動きを減らす」設定のときは揺らさない
 */
export const useShake = <T extends Element>(target: "enemy" | "screen") => {
  const [scope, animate] = useAnimate<T>();
  const effect = useBattleStore(state => state.effect);
  const isReduced = useReducedMotion() === true;

  useEffect(() => {
    if (effect === null || isReduced) return;
    const shake = effect.plan.effect;
    if (shake.kind !== "shake" || shake.target !== target) return;
    const px = shake.strength === "strong" ? STRONG_SHAKE_PX : WEAK_SHAKE_PX;
    const half = px * SHAKE_DECAY;
    void animate(scope.current, { x: [0, -px, px, -half, half, 0] }, { duration: SHAKE_SECONDS });
  }, [effect, isReduced, target, animate, scope]);

  return scope;
};
