const PALETTE = [
  ['#5b6b8c', '#3f4c68'],
  ['#8c5b6e', '#6a3f51'],
  ['#5b8c7e', '#3f6a5e'],
  ['#8c7a5b', '#6a5a3f'],
  ['#6e5b8c', '#523f6a'],
  ['#5b7f8c', '#3f606a'],
  ['#8c665b', '#6a4a3f'],
  ['#6b8c5b', '#4f6a3f'],
];

export function Initials({ name, initials, size = 40, me = false }: { name: string; initials: string; size?: number; me?: boolean }) {
  const hash = Array.from(name).reduce((sum, char) => (sum * 31 + char.charCodeAt(0)) >>> 0, 7);
  const [light, dark] = PALETTE[hash % PALETTE.length];
  return (
    <span
      className={`initials${me ? ' is-me' : ''}`}
      style={{ width: size, height: size, fontSize: Math.round(size * 0.38), background: me ? undefined : `linear-gradient(150deg, ${light}, ${dark})` }}
      aria-hidden="true"
    >
      {initials}
    </span>
  );
}
