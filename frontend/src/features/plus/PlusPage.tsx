import { useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { Coins, Crown, Gem, Gift, Sparkles, Ticket, Timer, Trophy, Wallet, X } from '../../design-system/icons';
import { accountApi, catalogApi, commerceApi } from '../../shared/api/endpoints';
import type { Money, PromoPreview } from '../../shared/api/types';
import { formatDate, formatMoney } from '../../shared/format';
import { InfoTip } from '../../design-system/components/InfoTip';
import { Celebration } from '../../design-system/components/Celebration';
import { ShareButton } from '../../design-system/components/ShareButton';
import { errorMessage } from '../../design-system/components/States';
import { useToast } from '../../design-system/components/Toast';
import { useAuth } from '../auth/AuthProvider';
import { useVerifiedAction } from '../auth/useVerifiedAction';
import { OfferCard } from '../catalog/OfferCard';

const PERKS = [
  { key: 'points', icon: Coins },
  { key: 'early', icon: Timer },
  { key: 'exclusive', icon: Gem },
  { key: 'redeem', icon: Wallet },
  { key: 'ai', icon: Sparkles },
  { key: 'league', icon: Trophy },
];

function useStart() {
  const navigate = useNavigate();
  const { user, isActive } = useAuth();
  const verified = useVerifiedAction();
  const start = (returnTo: string, action: () => void) => {
    if (!user) {
      navigate(`/auth?returnTo=${encodeURIComponent(returnTo)}`);
      return;
    }
    if (!isActive) {
      navigate(`/auth/complete-profile?returnTo=${encodeURIComponent(returnTo)}`);
      return;
    }
    verified.run(action);
  };
  return { start, sheet: verified.sheet };
}

function FinePrint({ periodDays }: { periodDays: number }) {
  const { t } = useTranslation();
  const { isActive, isPlus } = useAuth();
  const summary = useQuery({ queryKey: ['loyalty', 'summary'], queryFn: accountApi.loyalty, enabled: isActive && !isPlus });
  const spend = summary.data?.qualifyingSpend;
  return (
    <InfoTip label={t('plus.details')}>
      <span>{t('plus.periodNote', { days: periodDays })}</span>
      {spend && (
        <>
          <span>{t('plus.orEarn', { threshold: formatMoney(spend.threshold), days: spend.windowDays })}</span>
          <span className="info-tip-meter">
            <span style={{ width: `${Math.min(100, (Number(spend.spent.amount) / Math.max(1, Number(spend.threshold.amount))) * 100)}%` }} />
          </span>
          <span>
            {formatMoney(spend.spent)} / {formatMoney(spend.threshold)}
          </span>
          <span>{t('loyalty.spendNote')}</span>
        </>
      )}
    </InfoTip>
  );
}

function PerkGrid() {
  const { t } = useTranslation();
  return (
    <ul className="perk-grid">
      {PERKS.map(({ key, icon: Icon }, index) => (
        <li key={key} className={`perk perk-${key}`} style={{ animationDelay: `${index * 60}ms` }}>
          <span className="perk-icon">
            <Icon size={21} weight="duotone" aria-hidden="true" />
          </span>
          <span className="perk-label">{t(`plus.perks.${key}`)}</span>
        </li>
      ))}
    </ul>
  );
}

function MemberCard({ endsAt, onExtend, canExtend, busy }: { endsAt?: string; onExtend: () => void; canExtend: boolean; busy: boolean }) {
  const { t } = useTranslation();
  const { user } = useAuth();
  return (
    <section className="member-card-wrap">
      <div className="member-card">
        <div className="member-card-top">
          <span className="member-card-brand">
            <Crown size={18} aria-hidden="true" />
            {t('plus.title')}
          </span>
          <span className="member-card-chip" aria-hidden="true" />
        </div>
        <div className="member-card-name">
          {user?.firstName} {user?.lastName}
        </div>
        <div className="member-card-foot">
          <span>{endsAt ? t('plus.until', { date: formatDate(endsAt) }) : t('plus.member')}</span>
          <span className="member-card-id">@{user?.username}</span>
        </div>
      </div>
      {canExtend && (
        <button type="button" className="btn btn-secondary btn-block" onClick={onExtend} disabled={busy}>
          {t('plus.extend')}
        </button>
      )}
    </section>
  );
}

function CodeBox({
  initial,
  price,
  onDiscount,
  onRedeemed,
  start,
}: {
  initial: string;
  price?: Money;
  onDiscount: (code: string) => void;
  onRedeemed: (endsAt?: string) => void;
  start: (returnTo: string, action: () => void) => void;
}) {
  const { t } = useTranslation();
  const { isActive, refresh } = useAuth();
  const queryClient = useQueryClient();
  const [code, setCode] = useState(initial);
  const [preview, setPreview] = useState<PromoPreview | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const check = async (value: string) => {
    setBusy(true);
    setError(null);
    try {
      setPreview(await accountApi.previewCode(value));
    } catch (failure) {
      setPreview(null);
      setError(errorMessage(failure, t('errors.generic')));
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    if (initial && isActive) {
      void check(initial);
    }
  }, [initial, isActive]);

  const submit = (event: FormEvent) => {
    event.preventDefault();
    const value = code.trim();
    if (!value) {
      return;
    }
    if (!isActive) {
      start(`/plus?code=${encodeURIComponent(value)}`, () => undefined);
      return;
    }
    void check(value);
  };

  const redeem = () =>
    start('/plus', async () => {
      if (!preview) {
        return;
      }
      setBusy(true);
      try {
        const plan = await accountApi.redeemCode(preview.code);
        queryClient.setQueryData(['plus-plan'], plan);
        await refresh();
        void queryClient.invalidateQueries();
        setPreview(null);
        setCode('');
        onRedeemed(plan.endsAt);
      } catch (failure) {
        setError(errorMessage(failure, t('errors.generic')));
      } finally {
        setBusy(false);
      }
    });

  return (
    <section className="code-box">
      <form className="code-form" onSubmit={submit}>
        <Ticket size={18} aria-hidden="true" />
        <input
          className="code-input"
          value={code}
          onChange={(event) => {
            setCode(event.target.value.toUpperCase());
            setPreview(null);
            setError(null);
          }}
          placeholder={t('plus.codePlaceholder')}
          aria-label={t('plus.codePlaceholder')}
          autoCapitalize="characters"
          autoComplete="off"
          spellCheck={false}
          maxLength={40}
        />
        {code && (
          <button
            type="button"
            className="code-clear"
            aria-label={t('common.clear')}
            onClick={() => {
              setCode('');
              setPreview(null);
              setError(null);
            }}
          >
            <X size={16} aria-hidden="true" />
          </button>
        )}
        <button type="submit" className="btn btn-secondary btn-sm" disabled={busy || !code.trim()}>
          {t('common.apply')}
        </button>
      </form>
      {error && (
        <p className="field-error code-error" role="alert">
          {error}
        </p>
      )}
      {preview && (
        <div className="code-result">
          {preview.kind === 'DISCOUNT' ? (
            <>
              <span className="code-result-value">−{preview.percentOff}%</span>
              <span className="code-result-price">
                <span className="strike">{formatMoney(preview.price ?? price)}</span>
                <strong>{formatMoney(preview.finalPrice)}</strong>
              </span>
              <button type="button" className="btn btn-gold btn-sm" onClick={() => onDiscount(preview.code)} disabled={busy}>
                {t('plus.get')}
              </button>
            </>
          ) : (
            <>
              <span className="code-result-value">+{t('plus.days', { count: preview.days ?? 0 })}</span>
              {preview.from && <span className="code-result-from">{t('plus.giftFrom', { name: preview.from })}</span>}
              <button type="button" className="btn btn-gold btn-sm" onClick={redeem} disabled={busy}>
                {t('plus.activate')}
              </button>
            </>
          )}
        </div>
      )}
    </section>
  );
}

function GiftSection({ price, start }: { price?: Money; start: (returnTo: string, action: () => void) => void }) {
  const { t } = useTranslation();
  const toast = useToast();
  const queryClient = useQueryClient();
  const { isActive } = useAuth();
  const gifts = useQuery({ queryKey: ['gifts'], queryFn: accountApi.gifts, enabled: isActive });
  const [busy, setBusy] = useState(false);

  const buy = () =>
    start('/plus', async () => {
      setBusy(true);
      try {
        const result = await accountApi.giftCheckout();
        if (result.redirectUrl) {
          window.location.assign(result.redirectUrl);
          return;
        }
        await queryClient.invalidateQueries({ queryKey: ['gifts'] });
        toast.show(t('plus.giftReady'));
      } catch (failure) {
        toast.show(errorMessage(failure, t('errors.generic')), 'error');
      } finally {
        setBusy(false);
      }
    });

  const items = gifts.data ?? [];
  return (
    <section className="gift-card">
      <div className="gift-head">
        <span className="gift-art" aria-hidden="true">
          <Gift size={26} />
        </span>
        <div className="gift-copy">
          <h2 className="section-title">{t('plus.giftTitle')}</h2>
          {price && <span className="gift-price">{formatMoney(price)}</span>}
        </div>
        <button type="button" className="btn btn-primary" onClick={buy} disabled={busy}>
          {t('plus.giftBuy')}
        </button>
      </div>
      {items.length > 0 && (
        <ul className="gift-list">
          {items.map((gift) => (
            <li key={gift.code} className={`gift-item${gift.redeemed ? ' is-used' : ''}`}>
              <span className="gift-code">{gift.code}</span>
              {gift.redeemed ? (
                <span className="badge badge-success">{gift.redeemedBy ?? t('plus.giftUsed')}</span>
              ) : (
                <ShareButton
                  text={t('plus.giftShare', { code: gift.code })}
                  url={`${window.location.origin}/plus?code=${encodeURIComponent(gift.code)}`}
                  className="btn btn-secondary btn-sm"
                />
              )}
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

export default function PlusPage() {
  const { t } = useTranslation();
  const toast = useToast();
  const queryClient = useQueryClient();
  const { user, isActive, isPlus, refresh } = useAuth();
  const [params, setParams] = useSearchParams();
  const config = useQuery({ queryKey: ['config'], queryFn: catalogApi.config, staleTime: Infinity });
  const plan = useQuery({ queryKey: ['plus-plan'], queryFn: accountApi.plusPlan, enabled: isActive });
  const early = useQuery({ queryKey: ['early-access', user?.id ?? 'anonymous', isPlus], queryFn: catalogApi.earlyAccess });
  const { start, sheet } = useStart();
  const [busy, setBusy] = useState(false);
  const [welcome, setWelcome] = useState<{ endsAt?: string } | null>(null);
  const sessionId = params.get('session_id');
  const giftReturn = params.get('gift') === '1';
  const initialCode = params.get('code') ?? '';

  useEffect(() => {
    if (!sessionId) {
      return;
    }
    let cancelled = false;
    commerceApi
      .confirmStripeSession(sessionId)
      .catch(() => undefined)
      .finally(async () => {
        if (cancelled) {
          return;
        }
        const next = await refresh();
        void queryClient.invalidateQueries();
        if (giftReturn) {
          toast.show(t('plus.giftReady'));
        } else if (next?.membership === 'PLUS') {
          const fresh = await accountApi.plusPlan().catch(() => undefined);
          setWelcome({ endsAt: fresh?.endsAt });
        }
        setParams({}, { replace: true });
      });
    return () => {
      cancelled = true;
    };
  }, [sessionId]);

  const price = plan.data?.price ?? config.data?.plus?.price;
  const periodDays = plan.data?.periodDays ?? config.data?.plus?.periodDays ?? 30;
  const forSale = plan.data?.forSale ?? config.data?.plus?.forSale ?? false;

  const checkout = (code?: string) =>
    start(code ? `/plus?code=${encodeURIComponent(code)}` : '/plus', async () => {
      setBusy(true);
      try {
        const result = await accountApi.plusCheckout(code);
        if (result.redirectUrl) {
          window.location.assign(result.redirectUrl);
          return;
        }
        queryClient.setQueryData(['plus-plan'], result.plus);
        await refresh();
        void queryClient.invalidateQueries();
        setWelcome({ endsAt: result.plus.endsAt });
      } catch (failure) {
        toast.show(errorMessage(failure, t('errors.generic')), 'error');
      } finally {
        setBusy(false);
      }
    });

  return (
    <div className="container page plus-page">
      {isPlus ? (
        <MemberCard endsAt={plan.data?.endsAt} canExtend={plan.data?.canPurchase === true} busy={busy} onExtend={() => checkout()} />
      ) : (
        <section className="plus-hero">
          <span className="plus-hero-aurora" aria-hidden="true" />
          <span className="plus-medal" aria-hidden="true">
            <Crown size={30} />
          </span>
          <h1 className="plus-hero-title">{t('plus.title')}</h1>
          {price && (
            <div className="plus-hero-price">
              <strong>{formatMoney(price)}</strong>
              <span>/ {t('plus.month')}</span>
              <FinePrint periodDays={periodDays} />
            </div>
          )}
          {forSale && (
            <button type="button" className="btn btn-gold btn-lg btn-block" onClick={() => checkout()} disabled={busy}>
              <Crown size={18} aria-hidden="true" />
              {t('plus.get')}
            </button>
          )}
        </section>
      )}
      <PerkGrid />
      {early.data && early.data.length > 0 && (
        <section className="section">
          <div className="section-header">
            <h2 className="section-title row" style={{ gap: 8 }}>
              <Timer size={20} aria-hidden="true" />
              {t('plus.earlyTitle')}
            </h2>
            <span className="badge badge-plus">{t('plus.earlyBadge')}</span>
          </div>
          <div className="offer-rail">
            {early.data.map((offer) => (
              <OfferCard key={offer.id} offer={offer} />
            ))}
          </div>
        </section>
      )}
      <section className="section stack">
        <CodeBox
          key={initialCode}
          initial={initialCode}
          price={price}
          start={start}
          onDiscount={(code) => checkout(code)}
          onRedeemed={(endsAt) => setWelcome({ endsAt })}
        />
        {forSale && <GiftSection price={price} start={start} />}
      </section>
      {isPlus && (
        <nav className="plus-links">
          <Link to="/rewards" className="btn btn-secondary">
            {t('nav.loyalty')}
          </Link>
          <Link to="/league" className="btn btn-secondary">
            {t('nav.league')}
          </Link>
        </nav>
      )}
      {sheet}
      {welcome && (
        <Celebration
          icon={<Crown size={40} aria-hidden="true" />}
          title={t('plus.welcome')}
          text={welcome.endsAt ? t('plus.until', { date: formatDate(welcome.endsAt) }) : undefined}
          onClose={() => setWelcome(null)}
        />
      )}
    </div>
  );
}
