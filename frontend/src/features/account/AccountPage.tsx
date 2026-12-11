import { Link } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { BadgeCheck, ChevronRight, Crown, Gift, Heart, LogOut, MessageCircleQuestion, Receipt, Settings, Shield, Star, Trophy, Users, type LucideIcon } from 'lucide-react';
import { accountApi } from '../../shared/api/endpoints';
import { formatDate } from '../../shared/format';
import { useAuth } from '../auth/AuthProvider';
import { TierMedal } from '../loyalty/TierPath';
import { UserAvatar } from './UserAvatar';

interface Tile {
  to: string;
  label: string;
  icon: LucideIcon;
  tone: string;
}

export function VerifiedBadge({ size = 20 }: { size?: number }) {
  const { t } = useTranslation();
  return (
    <span className="verified" title={t('account.verified')} aria-label={t('account.verified')} role="img">
      <BadgeCheck size={size} aria-hidden="true" />
    </span>
  );
}

export default function AccountPage() {
  const { t } = useTranslation();
  const { user, isPlus, logout } = useAuth();
  const summary = useQuery({ queryKey: ['loyalty', 'summary'], queryFn: accountApi.loyalty, enabled: isPlus });
  if (!user) {
    return null;
  }
  const tiles: Tile[] = [
    { to: '/orders', label: t('nav.orders'), icon: Receipt, tone: 'blue' },
    { to: '/favorites', label: t('nav.favorites'), icon: Heart, tone: 'pink' },
    { to: '/rewards', label: t('nav.loyalty'), icon: Star, tone: 'amber' },
    { to: '/league', label: t('nav.league'), icon: Trophy, tone: 'orange' },
    { to: '/referral', label: t('referral.short'), icon: Users, tone: 'violet' },
    { to: '/plus', label: isPlus ? t('plus.gift') : t('common.plus'), icon: isPlus ? Gift : Crown, tone: 'gold' },
    { to: '/ai/chat', label: t('nav.help'), icon: MessageCircleQuestion, tone: 'teal' },
    { to: '/account/settings', label: t('nav.settingsShort'), icon: Settings, tone: 'slate' },
  ];
  const data = summary.data;
  return (
    <div className="container page account-page">
      <section className="profile">
        <UserAvatar large />
        <h1 className="profile-name">
          <span>
            {user.firstName} {user.lastName}
          </span>
          {user.emailVerified && <VerifiedBadge size={22} />}
        </h1>
        <span className="profile-handle">@{user.username}</span>
        <div className="profile-chips">
          <span className={`badge ${isPlus ? 'badge-plus' : 'badge-soft'}`}>
            {isPlus && <Crown size={12} aria-hidden="true" />}
            {isPlus ? t('common.plus') : t('common.free')}
          </span>
          {data && (
            <>
              <span className={`badge tier-badge tier-${data.tier.code.toLowerCase()}`}>
                <TierMedal code={data.tier.code} size={16} />
                {data.tier.name}
              </span>
              <span className="badge badge-soft">{t('common.points', { count: data.availablePoints })}</span>
            </>
          )}
        </div>
      </section>
      {isPlus ? (
        <Link to="/plus" className="plus-strip">
          <Crown size={18} aria-hidden="true" />
          <span>{data?.membershipEndsAt ? t('plus.until', { date: formatDate(data.membershipEndsAt) }) : t('plus.title')}</span>
          <ChevronRight size={18} aria-hidden="true" />
        </Link>
      ) : (
        <Link to="/plus" className="plus-banner">
          <span className="plus-banner-icon">
            <Crown size={22} aria-hidden="true" />
          </span>
          <span className="plus-banner-title">{t('plus.title')}</span>
          <span className="plus-banner-cta">{t('plus.get')}</span>
        </Link>
      )}
      <nav className="hub-grid" aria-label={t('nav.account')}>
        {tiles.map(({ to, label, icon: Icon, tone }, index) => (
          <Link key={to} to={to} className={`hub-tile tone-${tone}`} style={{ animationDelay: `${index * 35}ms` }}>
            <span className="hub-icon">
              <Icon size={22} aria-hidden="true" />
            </span>
            <span className="hub-label">{label}</span>
          </Link>
        ))}
      </nav>
      <div className="card menu-list account-menu">
        <Link to="/account/privacy">
          <Shield size={20} aria-hidden="true" />
          {t('nav.privacy')}
          <ChevronRight size={18} className="chevron" aria-hidden="true" />
        </Link>
        <button type="button" onClick={() => logout()}>
          <LogOut size={20} aria-hidden="true" />
          {t('common.signOut')}
        </button>
      </div>
    </div>
  );
}
