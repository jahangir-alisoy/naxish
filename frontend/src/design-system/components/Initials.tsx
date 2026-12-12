const HUES = [350, 18, 38, 160, 200, 230, 262, 300];

export function Initials({ name, initials, size = 40, me = false }: { name: string; initials: string; size?: number; me?: boolean }) {
  const hash = Array.from(name).reduce((sum, char) => (sum * 31 + char.charCodeAt(0)) >>> 0, 7);
  const hue = HUES[hash % HUES.length];
  return (
    <span
      className={`initials${me ? ' is-me' : ''}`}
      style={{ width: size, height: size, fontSize: Math.round(size * 0.38), background: `linear-gradient(135deg, hsl(${hue} 80% 62%), hsl(${(hue + 40) % 360} 75% 48%))` }}
      aria-hidden="true"
    >
      {initials}
    </span>
  );
}
