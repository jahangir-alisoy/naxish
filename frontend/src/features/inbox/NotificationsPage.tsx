import { Link, useNavigate } from 'react-router';
import { useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import type { TFunction } from 'i18next';
import { Bell, CheckCheck, Flame, Gem, Gift, Settings, Timer, Trophy, type IconComponent } from '../../design-system/icons';
import { accountApi } from '../../shared/api/endpoints';
import type { Inbox, InboxItem } from '../../shared/api/types';
import { formatMoney, formatMonth, relativeTime } from '../../shared/format';
import { EmptyState, ErrorState, Skeleton } from '../../design-system/components/States';
import { useInbox } from './useInbox';

const ICONS: Record<InboxItem['kind'], IconComponent> = {
  EARLY_ACCESS: Timer,
  EXCLUSIVE: Gem,
  SUPER_DEAL: Flame,
  LEAGUE_PRIZE: Trophy,
  GIFT_REDEEMED: Gift,
};

function title(t: TFunction, item: InboxItem): string {
  const params = item.params;
  switch (item.kind) {
    case 'SUPER_DEAL':
      return t('inbox.SUPER_DEAL', { percent: params.percent, price: formatMoney(params.price) });
    case 'LEAGUE_PRIZE':
      return t('inbox.LEAGUE_PRIZE', { rank: params.rank, points: params.points });
    case 'GIFT_REDEEMED':
      return t('inbox.GIFT_REDEEMED', { name: params.name || t('referral.friend') });
    default:
      return t(`inbox.${item.kind}`);
  }
}

function body(t: TFunction, item: InboxItem): string | undefined {
  if (item.offer) {
    return item.offer.title;
  }
  if (item.kind === 'LEAGUE_PRIZE') {
    return `${t(`tiers.${item.params.tier}`, { defaultValue: item.params.tier })} · ${formatMonth(item.params.season ?? '')}`;
  }
  return undefined;
}

export default function NotificationsPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const inbox = useInbox();

  const markRead = (ids: string[] | 'all') =>
    queryClient.setQueryData<Inbox>(['inbox'], (current) => {
      if (!current) {
        return current;
      }
      const items = current.items.map((item) => (ids === 'all' || ids.includes(item.id) ? { ...item, read: true } : item));
      return { unread: items.filter((item) => !item.read).length, items };
    });

  const open = (item: InboxItem) => {
    if (!item.read) {
      markRead([item.id]);
      void accountApi.read(item.id).catch(() => undefined);
    }
    if (item.offer) {
      navigate(`/offers/${item.offer.slug}`);
    } else if (item.kind === 'LEAGUE_PRIZE') {
      navigate('/league');
    } else if (item.kind === 'GIFT_REDEEMED') {
      navigate('/plus');
    }
  };

  const readAll = () => {
    markRead('all');
    void accountApi.readAll().catch(() => undefined);
  };

  const unread = inbox.data?.unread ?? 0;
  return (
    <div className="container page inbox-page">
      <header className="page-header inbox-header">
        <h1 className="page-title">{t('inbox.title')}</h1>
        <div className="row" style={{ gap: 4 }}>
          {unread > 0 && (
            <button type="button" className="icon-btn" onClick={readAll} aria-label={t('inbox.readAll')} title={t('inbox.readAll')}>
              <CheckCheck size={20} aria-hidden="true" />
            </button>
          )}
          <Link to="/account/settings" className="icon-btn" aria-label={t('nav.settings')}>
            <Settings size={20} aria-hidden="true" />
          </Link>
        </div>
      </header>
      {inbox.isLoading && <Skeleton height={220} radius={20} />}
      {inbox.isError && <ErrorState error={inbox.error} onRetry={() => inbox.refetch()} />}
      {inbox.data && inbox.data.items.length === 0 && <EmptyState icon={<Bell size={24} />} title={t('inbox.empty')} />}
      {inbox.data && inbox.data.items.length > 0 && (
        <ul className="inbox-list">
          {inbox.data.items.map((item, index) => {
            const Icon = ICONS[item.kind] ?? Bell;
            const text = body(t, item);
            return (
              <li key={item.id} style={{ animationDelay: `${Math.min(index, 8) * 40}ms` }}>
                <button type="button" className={`inbox-item kind-${item.kind.toLowerCase()}${item.read ? '' : ' is-unread'}`} onClick={() => open(item)}>
                  <span className="inbox-icon">
                    <Icon size={21} weight="duotone" aria-hidden="true" />
                  </span>
                  <span className="inbox-copy">
                    <strong>{title(t, item)}</strong>
                    {text && <span className="inbox-body">{text}</span>}
                    <span className="inbox-time">{relativeTime(item.createdAt)}</span>
                  </span>
                  {item.offer?.imagePath && <img className="inbox-thumb" src={item.offer.imagePath} alt="" loading="lazy" />}
                </button>
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}
