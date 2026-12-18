import styles from "./Battle.module.css";

/** 画面全体（自分へのバフ・デバフ）と、敵の絵の範囲（敵のバフ）に散らす矢印の数 */
const ARROW_COUNTS = { player: 32, enemy: 12 } as const;
/** 矢印 1 本が出て消えるまでの長さ（演出全体に対する割合）。残りの時間に出始めをずらす */
const ARROW_LIFE_RATIO = 0.75;
const PERCENT = 100;
/** 決まった値から 0〜1 の値を作る（描画のたびに位置が変わらないように、乱数ではなく演出の番号から作る） */
const HASH_SCALE = 12.9898;
const HASH_SPREAD = 43_758.5453;
/** 1 本の矢印に使う値（横・縦・出始め）の数 */
const SEED_OFFSETS = { left: 0, top: 1, delay: 2 } as const;
const VALUES_PER_ARROW = Object.keys(SEED_OFFSETS).length;
const SEED_PER_EFFECT = 1000;

const scatter = (seed: number): number => {
  const value = Math.sin(seed * HASH_SCALE) * HASH_SPREAD;
  return value - Math.floor(value);
};

type Props = {
  /** 演出の番号（矢印の散らばり方を決める） */
  readonly effectId: number;
  readonly area: "player" | "enemy";
  readonly direction: "up" | "down";
  readonly stat: "attack" | "defence";
  readonly durationMs: number;
};

/** バフ・デバフの矢印を、範囲の中のばらばらの位置から少しずつずらして昇らせる（デバフは下へ） */
const BattleBuffArrows = ({ effectId, area, direction, stat, durationMs }: Props) => {
  const lifeMs = durationMs * ARROW_LIFE_RATIO;
  const className = [
    styles.fxBuffArrow,
    stat === "attack" ? styles.fxBuffAttack : styles.fxBuffDefence,
    direction === "down" ? styles.fxBuffDown : ""
  ].join(" ");

  return Array.from({ length: ARROW_COUNTS[area] }, (_, index) => {
    const seed = effectId * SEED_PER_EFFECT + index * VALUES_PER_ARROW;
    return (
      <span
        key={index}
        className={className}
        style={{
          left: `${String(scatter(seed + SEED_OFFSETS.left) * PERCENT)}%`,
          top: `${String(scatter(seed + SEED_OFFSETS.top) * PERCENT)}%`,
          animationDelay: `${String(scatter(seed + SEED_OFFSETS.delay) * (durationMs - lifeMs))}ms`,
          animationDuration: `${String(lifeMs)}ms`
        }}
      />
    );
  });
};

export default BattleBuffArrows;
