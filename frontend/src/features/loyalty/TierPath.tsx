import { useId } from 'react';
import { useTranslation } from 'react-i18next';
import type { Tier } from '../../shared/api/types';
import { formatNumber } from '../../shared/format';

function fillPercent(points: number, ordered: Tier[]): number {
  if (ordered.length < 2) {
    return 100;
  }
  const segments = ordered.length - 1;
  for (let index = 0; index < segments; index++) {
    const start = ordered[index].threshold;
    const end = ordered[index + 1].threshold;
    if (points < end) {
      const within = Math.max(0, Math.min(1, (points - start) / Math.max(1, end - start)));
      return ((index + within) / segments) * 100;
    }
  }
  return 100;
}

const METALS: Record<string, { light: string; mid: string; dark: string; face: string; deep: string; pips: number }> = {
  BRONZE: { light: '#f8d2ad', mid: '#c9834a', dark: '#7a431d', face: '#b46a33', deep: '#6a3714', pips: 1 },
  SILVER: { light: '#ffffff', mid: '#c5ccd8', dark: '#788293', face: '#a0a9b8', deep: '#5a6373', pips: 2 },
  GOLD: { light: '#fff4c2', mid: '#efbd48', dark: '#a06c0e', face: '#dba12b', deep: '#8a5906', pips: 3 },
};

const OUTER = '32,5 55.4,18.5 55.4,45.5 32,59 8.6,45.5 8.6,18.5';
const INNER = '32,12 49.3,22 49.3,42 32,52 14.7,42 14.7,22';
const STAR = 'M24 21h16v16H24z M32 18.7 43.3 30 32 41.3 20.7 30z';

export function TierMedal({ code, size = 44 }: { code: string; size?: number }) {
  const id = useId().replace(/[^a-zA-Z0-9_-]/g, '');
  const metal = METALS[code] ?? METALS.BRONZE;
  const pips = Array.from({ length: metal.pips }, (_, index) => 32 + (index - (metal.pips - 1) / 2) * 5);
  return (
    <svg className={`tier-emblem tier-${code.toLowerCase()}`} width={size} height={size} viewBox="0 0 64 64" aria-hidden="true">
      <defs>
        <linearGradient id={`${id}o`} x1="0.15" y1="0" x2="0.85" y2="1">
          <stop offset="0" stopColor={metal.light} />
          <stop offset="0.48" stopColor={metal.mid} />
          <stop offset="1" stopColor={metal.dark} />
        </linearGradient>
        <linearGradient id={`${id}i`} x1="0.2" y1="0" x2="0.8" y2="1">
          <stop offset="0" stopColor={metal.face} />
          <stop offset="1" stopColor={metal.deep} />
        </linearGradient>
        <linearGradient id={`${id}s`} x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stopColor="#fff" />
          <stop offset="1" stopColor="#fff" stopOpacity="0.78" />
        </linearGradient>
      </defs>
      <polygon points={OUTER} fill={`url(#${id}o)`} stroke={`url(#${id}o)`} strokeWidth="5" strokeLinejoin="round" />
      <polygon points={INNER} fill={`url(#${id}i)`} stroke={metal.dark} strokeOpacity="0.35" strokeWidth="1" strokeLinejoin="round" />
      <path d="M14.7 22 32 12l17.3 10v6.5C40 24 24 24 14.7 28.5z" fill="#fff" opacity="0.16" />
      <path d={STAR} fill={`url(#${id}s)`} />
      <circle cx="32" cy="30" r="3.4" fill={`url(#${id}i)`} />
      {pips.map((x) => (
        <circle key={x} cx={x} cy="46.4" r="1.7" fill="#fff" opacity="0.9" />
      ))}
    </svg>
  );
}

export function TierPath({ tiers, currentCode, points }: { tiers: Tier[]; currentCode: string; points: number }) {
  const { t } = useTranslation();
  const ordered = [...tiers].sort((first, second) => first.threshold - second.threshold);
  const fill = fillPercent(points, ordered);
  return (
    <div className="tier-path" role="list" aria-label={t('loyalty.tiers')}>
      <div className="tier-path-line" aria-hidden="true">
        <span style={{ width: `${fill}%` }} />
      </div>
      {ordered.map((tier) => {
        const reached = points >= tier.threshold;
        const current = tier.code === currentCode;
        return (
          <div key={tier.code} role="listitem" className={`tier-stop${reached ? ' is-reached' : ''}${current ? ' is-current' : ''}`}>
            <span className="tier-stop-medal">
              <TierMedal code={tier.code} size={current ? 52 : 40} />
            </span>
            <strong className={`tier-stop-name tier-${tier.code.toLowerCase()}`}>{tier.name}</strong>
            <span className="tier-stop-meta">
              {formatNumber(tier.threshold)} · ×{Number(tier.multiplier).toFixed(2).replace(/0$/, '')}
            </span>
          </div>
        );
      })}
    </div>
  );
}
