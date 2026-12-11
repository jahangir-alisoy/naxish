import { Link } from 'react-router';
import { useInfiniteQuery, useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import type { TFunction } from 'i18next';
import { Check, ChevronRight, Crown, Gift, Trophy, Users } from 'lucide-react';
import { accountApi } from '../../shared/api/endpoints';
import type { LedgerEntry, LoyaltySummary, LoyaltyTask } from '../../shared/api/types';
import { formatDate, formatNumber } from '../../shared/format';
import { useCountUp } from '../../shared/useCountUp';
import { ErrorState, Skeleton } from '../../design-system/components/States';
import { InfoTip } from '../../design-system/components/InfoTip';
import { PageLoader } from '../../app/PageLoader';
import { Achievements } from './Achievements';
import { CheckInCard } from './CheckInCard';
import { TierMedal, TierPath } from './TierPath';

function PointsHero({ summary }: { summary: LoyaltySummary }) {
  const { t } = useTranslation();
  const points = useCountUp(summary.availablePoints);
  const code = summary.tier.code.toLowerCase();
  return (
    <section className={`points-hero tier-${code}`}>
      <div className="points-hero-top">
        <span className="points-hero-tier">
          <TierMedal code={summary.tier.code} size={30} />
          {summary.tier.name}
        </span>
        <span className="points-hero-mult">×{summary.tier.multiplier}</span>
      </div>
      <div className="points-hero-value">{formatNumber(points)}</div>
      <div className="points-hero-label">{t('rewards.points')}</div>
      <TierPath tiers={summary.tiers} currentCode={summary.tier.code} points={summary.tierQualifyingPoints} />
      {summary.nextTier && (
        <span className="points-hero-next">{t('loyalty.nextTier', { points: formatNumber(summary.nextTier.pointsNeeded), tier: summary.nextTier.name })}</span>
      )}
    </section>
  );
}

function QuickCards() {
  const { t } = useTranslation();
  const league = useQuery({ queryKey: ['league'], queryFn: accountApi.league });
  const referral = useQuery({ queryKey: ['referral'], queryFn: accountApi.referral });
  return (
    <div className="quick-cards">
      <Link to="/league" className="quick-card quick-league">
        <span className="quick-icon">
          <Trophy size={20} aria-hidden="true" />
        </span>
        <span className="quick-value">{league.data?.myRank ? `#${league.data.myRank}` : '—'}</span>
        <span className="quick-label">{league.data ? t('league.name', { tier: league.data.tierName }) : t('nav.league')}</span>
        <ChevronRight size={16} className="quick-chevron" aria-hidden="true" />
      </Link>
      <Link to="/referral" className="quick-card quick-referral">
        <span className="quick-icon">
          <Users size={20} aria-hidden="true" />
        </span>
        <span className="quick-value">+{referral.data?.rewardPoints ?? 50}</span>
        <span className="quick-label">{t('referral.short')}</span>
        <ChevronRight size={16} className="quick-chevron" aria-hidden="true" />
      </Link>
    </div>
  );
}

function TaskRow({ task }: { task: LoyaltyTask }) {
  const { t } = useTranslation();
  const done = task.status === 'COMPLETED' || task.awarded;
  const percent = Math.min(100, (task.progress / Math.max(1, task.target)) * 100);
  return (
    <li className={`task${done ? ' is-done' : ''}`}>
      <span className="task-icon">{done ? <Check size={18} strokeWidth={3} aria-hidden="true" /> : <Gift size={18} aria-hidden="true" />}</span>
      <div className="task-body">
        <div className="task-top">
          <strong className="task-title">{task.title}</strong>
          <InfoTip label={t('loyalty.termsLabel')}>
            <span>{task.description}</span>
            <span>{task.terms}</span>
            {task.endsAt && <span>{t('offer.endsOn', { date: formatDate(task.endsAt) })}</span>}
          </InfoTip>
        </div>
        <div className="task-meter" role="progressbar" aria-valuemin={0} aria-valuemax={task.target} aria-valuenow={Math.min(task.progress, task.target)} aria-label={task.title}>
          <span style={{ width: `${percent}%` }} />
        </div>
      </div>
      <div className="task-side">
        <span className="task-reward">+{task.rewardPoints}</span>
        <span className="task-count">
          {Math.min(task.progress, task.target)}/{task.target}
        </span>
      </div>
    </li>
  );
}

function Tasks() {
  const { t } = useTranslation();
  const tasks = useQuery({ queryKey: ['loyalty', 'tasks'], queryFn: accountApi.tasks });
  if (tasks.isLoading) {
    return <Skeleton height={140} radius={20} />;
  }
  if (!tasks.data || tasks.data.length === 0) {
    return null;
  }
  return (
    <section className="section">
      <h2 className="section-title section-gap">{t('loyalty.tasks')}</h2>
      <ul className="task-list">
        {tasks.data.map((task) => (
          <TaskRow key={task.id} task={task} />
        ))}
      </ul>
    </section>
  );
}

const TIER_NAMES = ['BRONZE', 'SILVER', 'GOLD'];

function entryText(t: TFunction, entry: LedgerEntry, taskTitles: Map<string, string>): string {
  const params: Record<string, unknown> = { ...entry.params };
  if (typeof entry.params.tier === 'string' && TIER_NAMES.includes(entry.params.tier)) {
    params.tier = t(`tiers.${entry.params.tier}`);
  }
  const task = entry.descriptionKey === 'ledger.earnTask' ? taskTitles.get(entry.params.taskCode) : undefined;
  if (task) {
    return t('loyalty.ledger.earnTaskNamed', { task });
  }
  return t(`loyalty.${entry.descriptionKey}`, { ...params, defaultValue: entry.type });
}

function Ledger() {
  const { t } = useTranslation();
  const ledger = useInfiniteQuery({
    queryKey: ['loyalty', 'ledger'],
    queryFn: ({ pageParam }) => accountApi.ledger(pageParam),
    initialPageParam: 0,
    getNextPageParam: (last) => (last.page + 1 < last.totalPages ? last.page + 1 : undefined),
  });
  const tasks = useQuery({ queryKey: ['loyalty', 'tasks'], queryFn: accountApi.tasks });
  const taskTitles = new Map((tasks.data ?? []).map((task) => [task.code, task.title]));
  const entries = ledger.data?.pages.flatMap((page) => page.items) ?? [];
  if (entries.length === 0) {
    return null;
  }
  return (
    <section className="section">
      <h2 className="section-title section-gap">{t('loyalty.history')}</h2>
      <ul className="ledger">
        {entries.map((entry) => (
          <li key={entry.id} className="ledger-row">
            <div className="ledger-copy">
              <span>{entryText(t, entry, taskTitles)}</span>
              <span className="caption tertiary">{formatDate(entry.createdAt)}</span>
            </div>
            <strong className={entry.points >= 0 ? 'ledger-plus' : 'ledger-minus'}>
              {entry.points > 0 ? '+' : ''}
              {formatNumber(entry.points)}
            </strong>
          </li>
        ))}
      </ul>
      {ledger.hasNextPage && (
        <button type="button" className="btn btn-secondary btn-block section-gap-top" onClick={() => ledger.fetchNextPage()} disabled={ledger.isFetchingNextPage}>
          {t('common.loadMore')}
        </button>
      )}
    </section>
  );
}

function Locked() {
  const { t } = useTranslation();
  return (
    <section className="points-hero points-hero-locked tier-gold">
      <span className="plus-medal" aria-hidden="true">
        <Crown size={28} strokeWidth={2.2} />
      </span>
      <div className="points-hero-value">0</div>
      <div className="points-hero-label">{t('rewards.points')}</div>
      <Link to="/plus" className="btn btn-gold btn-lg btn-block">
        {t('plus.get')}
      </Link>
    </section>
  );
}

export default function RewardsPage() {
  const { t } = useTranslation();
  const summary = useQuery({ queryKey: ['loyalty', 'summary'], queryFn: accountApi.loyalty, staleTime: 0 });
  if (summary.isLoading) {
    return <PageLoader />;
  }
  if (summary.isError || !summary.data) {
    return (
      <div className="container page">
        <ErrorState error={summary.error} onRetry={() => summary.refetch()} />
      </div>
    );
  }
  const plus = summary.data.plan === 'PLUS';
  return (
    <div className="container page rewards-page">
      <header className="page-header">
        <h1 className="page-title">{t('loyalty.title')}</h1>
      </header>
      {summary.data.redemptionBlocked && <p className="alert alert-warning">{t('loyalty.redemptionBlocked')}</p>}
      {plus ? <PointsHero summary={summary.data} /> : <Locked />}
      <CheckInCard />
      <QuickCards />
      <Achievements />
      {plus && <Tasks />}
      {plus && <Ledger />}
    </div>
  );
}
