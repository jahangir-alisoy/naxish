import type { CSSProperties } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { Compass, Crown, Flame, Layers, ShoppingBag, Store, Ticket, Trophy, Users, type IconComponent } from '../../design-system/icons';
import { accountApi } from '../../shared/api/endpoints';
import type { Achievement } from '../../shared/api/types';
import { Collapsible, DisclosureButton, useDisclosure } from '../../design-system/components/Collapsible';

const ICONS: Record<string, IconComponent> = {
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

const PREVIEW = 3;

function percentOf(item: Achievement): number {
  return Math.round((Math.min(item.progress, item.target) / Math.max(1, item.target)) * 100);
}

export function Achievements() {
  const { t } = useTranslation();
  const achievements = useQuery({ queryKey: ['achievements'], queryFn: accountApi.achievements });
  const more = useDisclosure();
  const items = achievements.data ?? [];
  if (items.length === 0) {
    return null;
  }
  const unlocked = items.filter((item) => item.unlocked).length;
  const ordered = [...items].sort((first, second) => Number(second.unlocked) - Number(first.unlocked) || percentOf(second) - percentOf(first));
  const render = (item: Achievement, index: number) => {
    const Icon = ICONS[item.code] ?? Trophy;
    return (
      <li
        key={item.code}
        className={`ach ach-${item.code.toLowerCase()}${item.unlocked ? ' is-unlocked' : ''}`}
        style={{ '--p': percentOf(item), animationDelay: `${index * 50}ms` } as CSSProperties}
      >
        <span className="ach-medal">
          <span className="ach-core">
            <Icon size={22} weight={item.unlocked ? 'fill' : 'regular'} aria-hidden="true" />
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
  };
  const rest = ordered.slice(PREVIEW);
  return (
    <section className="section">
      <div className="section-header">
        <h2 className="section-title">
          {t('rewards.achievements')}
          <span className="badge badge-soft section-count">
            {unlocked}/{items.length}
          </span>
        </h2>
        {rest.length > 0 && <DisclosureButton open={more.open} id={more.id} onToggle={more.toggle} />}
      </div>
      <ul className="ach-grid">{ordered.slice(0, PREVIEW).map(render)}</ul>
      {rest.length > 0 && (
        <Collapsible open={more.open} id={more.id}>
          <ul className="ach-grid ach-grid-rest">{rest.map(render)}</ul>
        </Collapsible>
      )}
    </section>
  );
}
