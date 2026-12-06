import { useEffect } from "react";

import { useBattleStore } from "../store";

/** 最初のイベントを出すまでの間（ボタンを押してから少し置く） */
const FIRST_EVENT_DELAY_MS = 300;

/** 演出中（`playing`）なら、イベントを 1 つずつ再生する。次のイベントまでは、今のイベントの演出の長さだけ待つ */
export const useEventPlayer = () => {
  const uiPhase = useBattleStore(state => state.uiPhase);
  const queueLength = useBattleStore(state => state.queue.length);
  const effect = useBattleStore(state => state.effect);
  const playNext = useBattleStore(state => state.playNext);
  const delayMs = effect === null ? FIRST_EVENT_DELAY_MS : effect.plan.durationMs;

  useEffect(() => {
    if (uiPhase !== "playing") return undefined;
    const timer = window.setTimeout(playNext, delayMs);
    return () => {
      window.clearTimeout(timer);
    };
  }, [uiPhase, queueLength, delayMs, effect?.id, playNext]);
};
