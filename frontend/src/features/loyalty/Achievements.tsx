import type { CSSProperties } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { Compass, Crown, Flame, Layers, ShoppingBag, Store, Ticket, Trophy, Users, type LucideIcon } from 'lucide-react';
import { accountApi } from '../../shared/api/endpoints';

const ICONS: Record<string, LucideIcon> = {
  FIRST_ORDER: ShoppingBag,
  EXPLORER: Compass,
  BUNDLE_FAN: Layers,
  CULTURE_REGULAR: Ticket,
  PARTNER_HOPPER: Store,
  STREAK_7: Flame,
  AMBASSADOR: Users,
  PODIUM: Trophy,
  GOLD: Crown,
};

export function Achievements() {
  const { t } = useTranslation();
  const achievements = useQuery({ queryKey: ['achievements'], queryFn: accountApi.achievements });
  const items = achievements.data ?? [];
  if (items.length === 0) {
    return null;
  }
  const unlocked = items.filter((item) => item.unlocked).length;
  return (
    <section className="section">
      <div className="section-header">
        <h2 className="section-title">{t('rewards.achievements')}</h2>
        <span className="badge badge-soft">
          {unlocked}/{items.length}
        </span>
      </div>
      <ul className="ach-grid">
        {items.map((item, index) => {
          const Icon = ICONS[item.code] ?? Trophy;
          const percent = Math.round((Math.min(item.progress, item.target) / Math.max(1, item.target)) * 100);
          return (
            <li
              key={item.code}
              className={`ach ach-${item.code.toLowerCase()}${item.unlocked ? ' is-unlocked' : ''}`}
              style={{ '--p': percent, animationDelay: `${index * 50}ms` } as CSSProperties}
            >
              <span className="ach-medal">
                <span className="ach-core">
                  <Icon size={22} aria-hidden="true" />
                </span>
              </span>
              <span className="ach-name">{t(`achievements.${item.code}`, { defaultValue: item.code })}</span>
              {!item.unlocked && (
                <span className="ach-progress">
                  {Math.min(item.progress, item.target)}/{item.target}
                </span>
              )}
            </li>
          );
        })}
      </ul>
    </section>
  );
}
