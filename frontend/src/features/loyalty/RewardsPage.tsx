import { Link } from 'react-router';
import { useInfiniteQuery, useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import type { TFunction } from 'i18next';
import { Check, CheckCheck, ChevronRight, Crown, Gift, Trophy, Users } from '../../design-system/icons';
import { accountApi } from '../../shared/api/endpoints';
import type { LedgerEntry, LoyaltySummary, LoyaltyTask } from '../../shared/api/types';
import { formatDate, formatNumber } from '../../shared/format';
import { useCountUp } from '../../shared/useCountUp';
import { ErrorState, Skeleton } from '../../design-system/components/States';
import { InfoTip } from '../../design-system/components/InfoTip';
import { Collapsible, DisclosureButton, useDisclosure } from '../../design-system/components/Collapsible';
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
          <Trophy size={21} weight="duotone" aria-hidden="true" />
        </span>
        <span className="quick-value">{league.data?.myRank ? `#${league.data.myRank}` : '—'}</span>
        <span className="quick-label">{league.data ? t('league.name', { tier: league.data.tierName }) : t('nav.league')}</span>
        {league.data?.myRank && (
          <span className="quick-sub">
            {league.data.podiumGap != null
              ? t('league.podiumShort', { points: formatNumber(league.data.podiumGap) })
              : `+${league.data.prizes[league.data.myRank - 1] ?? 0}`}
          </span>
        )}
        <ChevronRight size={16} className="quick-chevron" aria-hidden="true" />
      </Link>
      <Link to="/referral" className="quick-card quick-referral">
        <span className="quick-icon">
          <Users size={21} weight="duotone" aria-hidden="true" />
        </span>
        <span className="quick-value">+{referral.data?.rewardPoints ?? 50}</span>
        <span className="quick-label">{t('referral.short')}</span>
        <span className="quick-sub">{t('referral.perFriend')}</span>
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
      <span className="task-icon">{done ? <Check size={18} aria-hidden="true" /> : <Gift size={18} aria-hidden="true" />}</span>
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

function isDone(task: LoyaltyTask): boolean {
  return task.status === 'COMPLETED' || task.awarded;
}

function Tasks() {
  const { t } = useTranslation();
  const tasks = useQuery({ queryKey: ['loyalty', 'tasks'], queryFn: accountApi.tasks });
  const done = useDisclosure();
  if (tasks.isLoading) {
    return <Skeleton height={140} radius={20} />;
  }
  if (!tasks.data || tasks.data.length === 0) {
    return null;
  }
  const active = tasks.data.filter((task) => !isDone(task));
  const completed = tasks.data.filter(isDone);
  return (
    <section className="section">
      <div className="section-header">
        <h2 className="section-title">{t('loyalty.tasks')}</h2>
        {active.length > 0 && <span className="badge badge-soft">{active.length}</span>}
      </div>
      {active.length > 0 && (
        <ul className="task-list">
          {active.map((task) => (
            <TaskRow key={task.id} task={task} />
          ))}
        </ul>
      )}
      {completed.length > 0 && (
        <div className="task-done">
          <DisclosureButton
            variant="row"
            open={done.open}
            id={done.id}
            onToggle={done.toggle}
            icon={<CheckCheck size={18} aria-hidden="true" />}
            label={t('loyalty.completed')}
            meta={completed.length}
          />
          <Collapsible open={done.open} id={done.id}>
            <ul className="task-list task-list-done">
              {completed.map((task) => (
                <TaskRow key={task.id} task={task} />
              ))}
            </ul>
          </Collapsible>
        </div>
      )}
    </section>
  );
}

const TIER_NAMES = ['BRONZE', 'SILVER', 'GOLD'];
const LEDGER_PREVIEW = 4;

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
  const more = useDisclosure();
  const entries = ledger.data?.pages.flatMap((page) => page.items) ?? [];
  if (entries.length === 0) {
    return null;
  }
  const row = (entry: LedgerEntry) => (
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
  );
  const rest = entries.slice(LEDGER_PREVIEW);
  return (
    <section className="section">
      <div className="section-header">
        <h2 className="section-title">{t('loyalty.history')}</h2>
        {rest.length > 0 && <DisclosureButton open={more.open} id={more.id} onToggle={more.toggle} />}
      </div>
      <div className="ledger">
        <ul className="ledger-list">{entries.slice(0, LEDGER_PREVIEW).map(row)}</ul>
        {rest.length > 0 && (
          <Collapsible open={more.open} id={more.id}>
            <ul className="ledger-list ledger-rest">{rest.map(row)}</ul>
            {ledger.hasNextPage && (
              <button type="button" className="ledger-more" onClick={() => ledger.fetchNextPage()} disabled={ledger.isFetchingNextPage}>
                {t('common.loadMore')}
              </button>
            )}
          </Collapsible>
        )}
      </div>
    </section>
  );
}

function Locked() {
  const { t } = useTranslation();
  return (
    <section className="points-hero points-hero-locked tier-gold">
      <span className="plus-medal" aria-hidden="true">
        <Crown size={28} />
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
      {plus && <Tasks />}
      <Achievements />
      {plus && <Ledger />}
    </div>
  );
}
