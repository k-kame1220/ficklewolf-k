import { useEffect } from "react";

import { playBgm, playSe, preloadSes } from "@/shared/sound/sound";

import { useBattleStore } from "../store";

/** バトルの音。演出しているイベントの効果音を鳴らし、BGM は画面に出している敵の属性の曲にする（画面を出たら止める） */
export const useBattleSound = () => {
  const effect = useBattleStore(state => state.effect);
  const enemyAttribute = useBattleStore(state => state.enemyAttribute);

  useEffect(() => {
    preloadSes();
  }, []);

  useEffect(() => {
    const se = effect?.plan.se ?? null;
    if (se === null) return;
    playSe(se);
  }, [effect?.id, effect?.plan.se]);

  useEffect(() => {
    playBgm(`bgm/battle/${enemyAttribute}`);
  }, [enemyAttribute]);

  useEffect(
    () => () => {
      playBgm(null);
    },
    []
  );
};
