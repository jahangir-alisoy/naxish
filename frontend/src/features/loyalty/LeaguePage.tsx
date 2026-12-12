import { Link } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { ArrowUp, Coins, Crown, Lock, Ranking, Timer, Trophy, Users } from '../../design-system/icons';
import { accountApi } from '../../shared/api/endpoints';
import type { League, LeagueEntry } from '../../shared/api/types';
import { formatMonth, formatNumber } from '../../shared/format';
import { leftLabel, remaining, useNow } from '../../shared/useCountdown';
import { ErrorState } from '../../design-system/components/States';
import { Initials } from '../../design-system/components/Initials';
import { PageLoader } from '../../app/PageLoader';
import { TierMedal } from './TierPath';

const PODIUM_ORDER = [2, 1, 3];

function Podium({ entries, prizes }: { entries: LeagueEntry[]; prizes: number[] }) {
  const { t } = useTranslation();
  return (
    <ol className="podium">
      {PODIUM_ORDER.map((rank) => {
        const entry = entries.find((item) => item.rank === rank);
        return (
          <li key={rank} className={`podium-spot podium-${rank}${entry?.me ? ' is-me' : ''}`}>
            <div className="podium-person">
              {rank === 1 && <Crown className="podium-crown" size={22} aria-hidden="true" />}
              {entry ? <Initials name={entry.name} initials={entry.initials} size={rank === 1 ? 66 : 54} me={entry.me} /> : <span className="podium-empty" />}
              <span className="podium-name">{entry ? (entry.me ? t('league.you') : entry.name) : '—'}</span>
              <span className="podium-score">{entry ? formatNumber(entry.score) : ''}</span>
            </div>
            <div className="podium-block">
              <span className="podium-rank">{rank}</span>
              {prizes[rank - 1] ? <span className="podium-prize">+{prizes[rank - 1]}</span> : null}
            </div>
          </li>
        );
      })}
    </ol>
  );
}

function YourSpot({ data }: { data: League }) {
  const { t } = useTranslation();
  if (!data.myRank) {
    return null;
  }
  const prize = data.prizes[data.myRank - 1];
  const target = data.podiumGap ? data.myScore + data.podiumGap : data.myScore;
  const progress = target > 0 ? Math.min(100, (data.myScore / target) * 100) : 0;
  return (
    <section className={`league-you${prize ? ' is-prize' : ''}`}>
      <div className="league-you-top">
        <span className="league-you-rank">
          <small>#</small>
          {data.myRank}
        </span>
        <div className="league-you-copy">
          <span className="league-you-label">{t('league.yourSpot')}</span>
          <strong className="league-you-score">
            {formatNumber(data.myScore)} <span>{t('rewards.points')}</span>
          </strong>
        </div>
        {prize ? <span className="league-you-prize">+{prize}</span> : null}
      </div>
      <div className="league-you-bar" aria-hidden="true">
        <span style={{ width: `${prize ? 100 : progress}%` }} />
      </div>
      <div className="league-you-goals">
        {data.myRank === 1 ? (
          <span className="league-goal is-lead">
            <Crown size={15} weight="fill" aria-hidden="true" />
            {t('league.leading')}
          </span>
        ) : (
          data.nextGap != null && (
            <span className="league-goal">
              <ArrowUp size={14} aria-hidden="true" />
              {t('league.toNext', { points: formatNumber(data.nextGap) })}
            </span>
          )
        )}
        {prize && data.myRank > 1 ? (
          <span className="league-goal is-prize">
            <Trophy size={15} weight="fill" aria-hidden="true" />
            {t('league.inPrizes')}
          </span>
        ) : data.podiumGap != null ? (
          <span className="league-goal">
            <Trophy size={15} weight="duotone" aria-hidden="true" />
            {t('league.toPodium', { points: formatNumber(data.podiumGap) })}
          </span>
        ) : null}
      </div>
    </section>
  );
}

function HowItWorks({ tierName, prizes }: { tierName: string; prizes: number[] }) {
  const { t } = useTranslation();
  const steps = [
    { Icon: Coins, title: t('league.step1Title'), text: t('league.step1Text') },
    { Icon: Ranking, title: t('league.step2Title'), text: t('league.step2Text', { tier: tierName }) },
    { Icon: Trophy, title: t('league.step3Title'), text: t('league.step3Text', { prizes: prizes.map((prize) => `+${prize}`).join(' · ') }) },
  ];
  return (
    <section className="section league-how">
      <h2 className="section-title section-gap">{t('league.how')}</h2>
      <ol className="how-steps">
        {steps.map(({ Icon, title, text }, index) => (
          <li key={title} className="how-step">
            <span className="how-step-icon">
              <Icon size={22} weight="duotone" aria-hidden="true" />
              <span className="how-step-num">{index + 1}</span>
            </span>
            <span className="how-step-copy">
              <strong>{title}</strong>
              <span>{text}</span>
            </span>
          </li>
        ))}
      </ol>
      <p className="league-reset">{t('league.reset')}</p>
    </section>
  );
}

function Standing({ entry, gap }: { entry: LeagueEntry; gap: boolean }) {
  const { t } = useTranslation();
  return (
    <li className={`standing${entry.me ? ' is-me' : ''}${gap ? ' has-gap' : ''}`}>
      <span className="standing-rank">{entry.rank}</span>
      <Initials name={entry.name} initials={entry.initials} size={38} me={entry.me} />
      <span className="standing-name">{entry.me ? t('league.you') : entry.name}</span>
      <span className="standing-score">{formatNumber(entry.score)}</span>
    </li>
  );
}

export default function LeaguePage() {
  const { t } = useTranslation();
  const league = useQuery({ queryKey: ['league'], queryFn: accountApi.league, staleTime: 0 });
  const now = useNow(30_000);
  if (league.isLoading) {
    return <PageLoader />;
  }
  if (league.isError || !league.data) {
    return (
      <div className="container page">
        <ErrorState error={league.error} onRetry={() => league.refetch()} />
      </div>
    );
  }
  const data = league.data;
  const left = remaining(data.endsAt, now);
  const rest = data.entries.filter((entry) => entry.rank > 3);
  const code = data.tier.toLowerCase();
  return (
    <div className="container page league-page">
      <section className={`league-hero tier-${code}`}>
        <TierMedal code={data.tier} size={64} />
        <h1 className="league-title">{t('league.name', { tier: data.tierName })}</h1>
        <div className="league-meta">
          <span>{formatMonth(data.season)}</span>
          {left && (
            <span className="league-chip">
              <Timer size={14} aria-hidden="true" />
              {leftLabel(t, left)}
            </span>
          )}
          <span className="league-chip">
            <Users size={14} aria-hidden="true" />
            {formatNumber(data.players)}
          </span>
        </div>
      </section>
      {!data.available ? (
        <section className="league-locked">
          <Lock size={22} aria-hidden="true" />
          <Link to="/plus" className="btn btn-gold btn-lg btn-block">
            {t('plus.get')}
          </Link>
        </section>
      ) : data.entries.length === 0 ? (
        <section className="league-empty">
          <span className="league-empty-score">0</span>
          <Link to="/explore" className="btn btn-primary">
            {t('cart.browse')}
          </Link>
        </section>
      ) : (
        <>
          <YourSpot data={data} />
          <Podium entries={data.entries} prizes={data.prizes} />
          {rest.length > 0 && (
            <ol className="standings">
              {rest.map((entry, index) => (
                <Standing key={`${entry.rank}-${entry.name}`} entry={entry} gap={index > 0 && entry.rank - rest[index - 1].rank > 1} />
              ))}
            </ol>
          )}
        </>
      )}
      <HowItWorks tierName={data.tierName} prizes={data.prizes} />
    </div>
  );
}
