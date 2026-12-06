import { Howl } from "howler";

import { remoteAssetUrl } from "@/shared/assets/remoteAsset";
import remoteAssets from "@/shared/assets/remoteAssets.json";

/** 効果音（同梱。`shared/assets/sounds/<名前>.mp3`） */
export const SE_KEYS = [
  "attack",
  "strong-attack",
  "fixed-attack",
  "special",
  "defend",
  "attack-buff",
  "defence-buff",
  "debuff",
  "concentration",
  "provocation",
  "full-recovery",
  "rate-recovery",
  "numbness-enemy",
  "numbness-self",
  "check",
  "rewind",
  "change-attribute",
  "fail",
  "tap",
  "notify"
] as const;

/** 効果音の名前 */
export type SeKey = (typeof SE_KEYS)[number];

const SE_VOLUME = 0.8;
const BGM_VOLUME = 0.5;
const BGM_FADE_MS = 600;
const BGM_KEY_PREFIX = "bgm/";

const SE_URLS = import.meta.glob<string>("../assets/sounds/*.mp3", { eager: true, query: "?url", import: "default" });

const ses = new Map(
  SE_KEYS.map(key => [
    key,
    new Howl({ src: [SE_URLS[`../assets/sounds/${key}.mp3`] ?? ""], volume: SE_VOLUME, preload: false })
  ])
);

const bgms = new Map(
  Object.keys(remoteAssets)
    .filter(key => key.startsWith(BGM_KEY_PREFIX))
    .map(key => [key, new Howl({ src: [remoteAssetUrl(key) ?? ""], volume: 0, loop: true, preload: false })])
);

/** 効果音を先に読み込んでおく（バトルを開いたときに呼ぶ）。音は作っただけでは通信せず（preload: false）、ここか最初に鳴らすときに読み込む */
export const preloadSes = () => {
  ses.forEach(sound => {
    if (sound.state() === "unloaded") sound.load();
  });
};

/** 効果音を鳴らす */
export const playSe = (key: SeKey) => {
  ses.get(key)?.play();
};

/**
 * BGM を切り替える。`key` は取得素材のキー（例: `bgm/battle/moon`）。null なら止める。
 * 同じ曲が鳴っていればそのまま。ほかの曲はフェードアウトして止める（iOS の自動再生の制限は Howler が最初のタップで解く）
 */
export const playBgm = (key: string | null) => {
  bgms.forEach((sound, soundKey) => {
    if (soundKey === key) {
      if (sound.playing()) return;
      sound.play();
      sound.fade(0, BGM_VOLUME, BGM_FADE_MS);
      return;
    }
    if (!sound.playing()) return;
    sound.fade(sound.volume(), 0, BGM_FADE_MS);
    sound.once("fade", () => {
      sound.stop();
    });
  });
};
