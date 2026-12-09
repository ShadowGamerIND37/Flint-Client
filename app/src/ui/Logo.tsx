import crest from "../assets/brand/tggclient-logo.png";

export function TGGMark({ size = 28, className }: { size?: number; className?: string }) {
  return (
    <img
      className={className}
      src={crest}
      width={size}
      height={size}
      alt="TGGClient"
      draggable={false}
    />
  );
}

export function Wordmark({ size = 22 }: { size?: number }) {
  return (
    <span className="wordmark" style={{ fontSize: size }}>
      <TGGMark size={size * 1.25} />
      <span>
        TGG<span className="wordmark-dim">Client</span>
      </span>
    </span>
  );
}
