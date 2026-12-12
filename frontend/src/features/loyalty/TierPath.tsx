import { useTranslation } from 'react-i18next';
import { Medal } from 'lucide-react';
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

export function TierMedal({ code, size = 44 }: { code: string; size?: number }) {
  return (
    <span className={`medal tier-${code.toLowerCase()}`} style={{ width: size, height: size }} aria-hidden="true">
      <Medal size={Math.round(size * 0.5)} strokeWidth={2.2} />
    </span>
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
