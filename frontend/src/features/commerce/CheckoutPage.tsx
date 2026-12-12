import { useEffect, useMemo, useRef, useState } from 'react';
import { Link, Navigate, useNavigate } from 'react-router';
import { keepPreviousData, useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { Coins, Crown, Lock, LoaderCircle } from '../../design-system/icons';
import { commerceApi } from '../../shared/api/endpoints';
import type { Quote } from '../../shared/api/types';
import { formatMoney, formatNumber } from '../../shared/format';
import { ErrorState, errorMessage } from '../../design-system/components/States';
import { GlassSlider } from '../../design-system/components/GlassSlider';
import { PageLoader } from '../../app/PageLoader';
import { useAuth } from '../auth/AuthProvider';
import { EmailVerification } from '../auth/EmailVerification';

function useDebounced<T>(value: T, delay: number): T {
  const [debounced, setDebounced] = useState(value);
  useEffect(() => {
    const timer = window.setTimeout(() => setDebounced(value), delay);
    return () => window.clearTimeout(timer);
  }, [value, delay]);
  return debounced;
}

function snapper(quote: Quote | undefined) {
  return (value: number) => {
    if (!quote) {
      return 0;
    }
    const { maxPartial, maxRedeemable } = quote.points;
    const clamped = Math.min(Math.max(0, value), maxRedeemable);
    if (clamped <= maxPartial) {
      return clamped;
    }
    return clamped - maxPartial < maxRedeemable - clamped ? maxPartial : maxRedeemable;
  };
}

function PointsCard({ quote, points, onChange }: { quote: Quote; points: number; onChange: (value: number) => void }) {
  const { t } = useTranslation();
  const { isPlus } = useAuth();
  const snap = useMemo(() => snapper(quote), [quote]);
  if (!isPlus) {
    return (
      <Link to="/plus" className="points-card points-card-locked">
        <span className="points-card-icon">
          <Coins size={20} aria-hidden="true" />
        </span>
        <span className="points-card-title">{t('checkout.plusPoints')}</span>
        <span className="badge badge-plus">
          <Crown size={12} aria-hidden="true" />
          Plus
        </span>
      </Link>
    );
  }
  if (!quote.points.allowed || quote.points.maxRedeemable <= 0) {
    return null;
  }
  const discount = Math.min(points * Number(quote.points.pointValue), Number(quote.subtotal.amount));
  const atMax = points === quote.points.maxRedeemable;
  return (
    <section className="points-card">
      <div className="points-card-head">
        <span className="points-card-icon">
          <Coins size={20} aria-hidden="true" />
        </span>
        <div className="points-card-copy">
          <span className="points-card-title">{t('checkout.points')}</span>
          <span className="caption muted">{t('checkout.pointsAvailable', { points: formatNumber(quote.points.available) })}</span>
        </div>
        <strong className={`points-card-discount${points > 0 ? ' is-active' : ''}`}>−{formatMoney(discount)}</strong>
      </div>
      <GlassSlider
        value={points}
        max={quote.points.maxRedeemable}
        label={t('checkout.usePoints')}
        valueText={t('checkout.pointsAvailable', { points: formatNumber(points) })}
        snap={snap}
        onChange={onChange}
      />
      <div className="points-card-foot">
        <span className="points-card-value">{t('checkout.pointsAvailable', { points: formatNumber(points) })}</span>
        <button type="button" className="chip" onClick={() => onChange(atMax ? 0 : quote.points.maxRedeemable)}>
          {atMax ? t('checkout.none') : t('checkout.all')}
        </button>
      </div>
    </section>
  );
}

export default function CheckoutPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { user } = useAuth();
  const [points, setPoints] = useState(0);
  const requested = useDebounced(points, 220);
  const attempt = useRef<{ points: number; key: string } | null>(null);
  const [placing, setPlacing] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const quote = useQuery({
    queryKey: ['quote', requested],
    queryFn: () => commerceApi.quote(requested),
    placeholderData: keepPreviousData,
    staleTime: 0,
  });

  useEffect(() => {
    if (quote.data && points > quote.data.points.maxRedeemable) {
      setPoints(snapper(quote.data)(points));
    }
  }, [quote.data, points]);

  if (quote.isLoading) {
    return <PageLoader />;
  }
  if (quote.isError && !quote.data) {
    return (
      <div className="container page stack">
        <ErrorState error={quote.error} onRetry={() => quote.refetch()} />
        <Link to="/cart" className="btn btn-secondary" style={{ alignSelf: 'center' }}>
          {t('cart.title')}
        </Link>
      </div>
    );
  }
  if (!quote.data || quote.data.lines.length === 0) {
    return <Navigate to="/cart" replace />;
  }

  const data = quote.data;
  const subtotal = Number(data.subtotal.amount);
  const discount = Math.min(points * Number(data.points.pointValue), subtotal);
  const total = Math.max(0, subtotal - discount);
  const settled = requested === points && !quote.isFetching;

  const place = async () => {
    setError(null);
    setPlacing(true);
    try {
      if (attempt.current?.points !== points) {
        attempt.current = { points, key: crypto.randomUUID() };
      }
      const result = await commerceApi.checkout(points, attempt.current.key);
      void queryClient.invalidateQueries({ queryKey: ['cart'] });
      void queryClient.invalidateQueries({ queryKey: ['loyalty'] });
      if (result.redirectUrl) {
        window.location.assign(result.redirectUrl);
        return;
      }
      queryClient.setQueryData(['order', result.order.id], result.order);
      void queryClient.invalidateQueries({ queryKey: ['orders'] });
      navigate(`/orders/${result.order.id}`, { replace: true, state: { placed: true } });
    } catch (failure) {
      setError(errorMessage(failure, t('errors.generic')));
      attempt.current = null;
      void quote.refetch();
      void queryClient.invalidateQueries({ queryKey: ['cart'] });
      setPlacing(false);
    }
  };

  const payLabel = total === 0 ? t('checkout.payWithPoints') : t('checkout.pay', { amount: formatMoney(total) });

  return (
    <div className="container page checkout-page">
      <header className="page-header">
        <h1 className="page-title">{t('checkout.title')}</h1>
      </header>
      <div className="two-col">
        <div className="stack">
          <ul className="checkout-lines card">
            {data.lines.map((line) => (
              <li key={line.offerId} className="checkout-line">
                {line.imagePath ? <img className="thumb" src={line.imagePath} alt="" /> : <span className="thumb" />}
                <span className="checkout-line-title">
                  {line.title}
                  {line.quantity > 1 && <span className="muted"> × {line.quantity}</span>}
                </span>
                <strong className="checkout-line-price">{formatMoney(line.lineTotal)}</strong>
              </li>
            ))}
          </ul>
          <PointsCard quote={data} points={points} onChange={setPoints} />
        </div>
        <aside className="card stack detail-aside checkout-summary">
          <dl className="kv-list">
            <div className="kv">
              <dt>{t('common.subtotal')}</dt>
              <dd>{formatMoney(subtotal)}</dd>
            </div>
            {points > 0 && (
              <div className="kv kv-accent">
                <dt>{t('checkout.discount')}</dt>
                <dd>−{formatMoney(discount)}</dd>
              </div>
            )}
            <div className="kv kv-total">
              <dt>{t('checkout.toPay')}</dt>
              <dd>{formatMoney(total)}</dd>
            </div>
          </dl>
          {data.pointsToEarn && settled ? <span className="earn-chip">{t('checkout.pointsToEarn', { points: data.pointsToEarn })}</span> : null}
          {error && (
            <p className="alert alert-danger" role="alert">
              {error}
            </p>
          )}
          {user && !user.emailVerified ? (
            <EmailVerification />
          ) : (
            <div className="pay-bar">
              <button type="button" className="btn btn-primary btn-lg btn-block btn-pay" onClick={place} disabled={placing || !settled}>
                {placing ? <LoaderCircle size={18} className="spin" aria-hidden="true" /> : <Lock size={17} aria-hidden="true" />}
                {payLabel}
              </button>
            </div>
          )}
        </aside>
      </div>
    </div>
  );
}
