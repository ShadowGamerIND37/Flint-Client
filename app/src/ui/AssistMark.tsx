/**
 * TGGClient AI's emblem: the supplied TGGClient crest with a small spark. While TGGClient AI works the
 * spark glints and the crest breathes (CSS only, transform/opacity, paused when the window is in the
 * background or motion is reduced).
 */
import crest from "../assets/brand/tggclient-logo.png";

export function AssistMark({ working = false, size = 28 }: { working?: boolean; size?: number }) {
  return (
    <span className={`assist-mark ${working ? "is-working" : ""}`} style={{ width: size, height: size }} aria-hidden>
      <img className="assist-crest" src={crest} alt="" draggable={false} />
      <svg viewBox="0 0 32 32" width={size} height={size} aria-hidden="true">
        <path className="assist-spark" d="M25.5 3.2 26.4 5.8 29 6.7 26.4 7.6 25.5 10.2 24.6 7.6 22 6.7 24.6 5.8Z" />
      </svg>
    </span>
  );
}
