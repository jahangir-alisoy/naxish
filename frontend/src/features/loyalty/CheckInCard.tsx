import { useState } from 'react';
import { Link } from 'react-router';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { Check, Flame, Gift, Lock } from 'lucide-react';
import { accountApi } from '../../shared/api/endpoints';
import { Burst } from '../../design-system/components/Burst';
import { Skeleton, errorMessage } from '../../design-system/components/States';
import { useToast } from '../../design-system/components/Toast';

export function CheckInCard() {
  const { t } = useTranslation();
  const toast = useToast();
  const queryClient = useQueryClient();
  const state = useQuery({ queryKey: ['check-in'], queryFn: accountApi.checkIn });
  const [busy, setBusy] = useState(false);
  const [celebrate, setCelebrate] = useState(0);

  if (!state.data) {
    return <Skeleton height={168} radius={24} />;
  }
  const data = state.data;
  const next = data.schedule[data.position] ?? 0;
  const tomorrow = data.schedule[(data.position + 1) % data.schedule.length] ?? 0;

  const claim = async () => {
    setBusy(true);
    try {
      const result = await accountApi.doCheckIn();
      queryClient.setQueryData(['check-in'], result);
      setCelebrate((count) => count + 1);
      toast.show(t('rewards.checkedIn', { points: result.awarded ?? next }));
      void queryClient.invalidateQueries({ queryKey: ['loyalty'] });
      void queryClient.invalidateQueries({ queryKey: ['achievements'] });
    } catch (failure) {
      toast.show(errorMessage(failure, t('errors.generic')), 'error');
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className={`checkin${data.available ? '' : ' is-locked'}`}>
      <div className="checkin-head">
        <h2 className="section-title">{t('rewards.checkIn')}</h2>
        <span className={`streak${data.streak > 0 ? ' is-hot' : ''}`}>
          <Flame size={16} aria-hidden="true" />
          {data.streak}
        </span>
      </div>
      <ol className="checkin-days">
        {data.schedule.map((points, index) => {
          const done = index < data.position || (index === data.position && data.checkedInToday);
          const today = index === data.position;
          const bonus = index === data.schedule.length - 1;
          return (
            <li
              key={index}
              className={['day', done && 'is-done', today && 'is-today', bonus && 'is-bonus'].filter(Boolean).join(' ')}
              aria-label={t('rewards.dayPoints', { day: index + 1, points })}
            >
              <span className="day-dot">
                {done ? <Check size={18} strokeWidth={3} aria-hidden="true" /> : bonus ? <Gift size={18} aria-hidden="true" /> : `+${points}`}
              </span>
              {today && celebrate > 0 && <Burst key={celebrate} />}
            </li>
          );
        })}
      </ol>
      {!data.available ? (
        <Link to="/plus" className="btn btn-gold btn-block">
          <Lock size={16} aria-hidden="true" />
          {t('plus.get')}
        </Link>
      ) : data.checkedInToday ? (
        <button type="button" className="btn btn-secondary btn-block" disabled>
          <Check size={16} aria-hidden="true" />
          {t('rewards.tomorrow', { points: tomorrow })}
        </button>
      ) : (
        <button type="button" className="btn btn-primary btn-lg btn-block checkin-cta" onClick={claim} disabled={busy}>
          {t('rewards.claim', { points: next })}
        </button>
      )}
    </section>
  );
}
