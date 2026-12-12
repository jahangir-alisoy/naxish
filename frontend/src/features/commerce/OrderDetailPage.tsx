import { useEffect, useRef, useState } from 'react';
import { Link, useLocation, useParams, useSearchParams } from 'react-router';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { ArrowLeft, Check, LoaderCircle, Lock } from 'lucide-react';
import { commerceApi } from '../../shared/api/endpoints';
import type { Order } from '../../shared/api/types';
import { formatDate, formatDateTime, formatMoney } from '../../shared/format';
import { ErrorState, errorMessage } from '../../design-system/components/States';
import { ConfirmSheet } from '../../design-system/components/ConfirmSheet';
import { useToast } from '../../design-system/components/Toast';
import { PageLoader } from '../../app/PageLoader';
import { OrderStatusBadge } from './StatusBadge';
import { VoucherCard } from './VoucherCard';

const PAID = new Set(['FULFILLED', 'COMPLETED']);

export default function OrderDetailPage() {
  const { orderId = '' } = useParams();
  const { t } = useTranslation();
  const toast = useToast();
  const queryClient = useQueryClient();
  const location = useLocation();
  const [params, setParams] = useSearchParams();
  const sessionId = params.get('session_id');
  const [celebrate] = useState(() => Boolean((location.state as { placed?: boolean } | null)?.placed || sessionId));
  const startedAt = useRef(Date.now());
  const order = useQuery({
    queryKey: ['order', orderId],
    queryFn: () => commerceApi.order(orderId),
    staleTime: 0,
    refetchInterval: (query) =>
      celebrate && query.state.data?.status === 'PENDING_PAYMENT' && Date.now() - startedAt.current < 30_000 ? 1500 : false,
  });
  const [confirming, setConfirming] = useState<'refund' | 'cancel' | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!sessionId) {
      return;
    }
    commerceApi
      .confirmStripeSession(sessionId)
      .catch(() => undefined)
      .finally(() => {
        setParams({}, { replace: true });
        void queryClient.invalidateQueries({ queryKey: ['order', orderId] });
        void queryClient.invalidateQueries({ queryKey: ['orders'] });
        void queryClient.invalidateQueries({ queryKey: ['loyalty'] });
      });
  }, [sessionId, orderId, queryClient, setParams]);

  if (order.isLoading) {
    return <PageLoader />;
  }
  if (order.isError || !order.data) {
    return (
      <div className="container page">
        <ErrorState error={order.error} onRetry={() => order.refetch()} />
      </div>
    );
  }
  const data = order.data;
  const refundable = data.items.some((item) => item.refundable);
  const paid = PAID.has(data.status);

  const update = (updated: Order) => {
    queryClient.setQueryData(['order', orderId], updated);
    void queryClient.invalidateQueries({ queryKey: ['orders'] });
    void queryClient.invalidateQueries({ queryKey: ['loyalty'] });
    void queryClient.invalidateQueries({ queryKey: ['cart'] });
  };

  const run = async (action: () => Promise<Order>) => {
    setBusy(true);
    try {
      const updated = await action();
      update(updated);
      toast.show(t(`orders.statuses.${updated.status}`, { defaultValue: updated.status }));
    } catch (failure) {
      toast.show(errorMessage(failure, t('errors.generic')), 'error');
    } finally {
      setBusy(false);
      setConfirming(null);
    }
  };

  const pay = async () => {
    setBusy(true);
    try {
      const result = await commerceApi.pay(data.id);
      if (result.redirectUrl) {
        window.location.assign(result.redirectUrl);
        return;
      }
      update(result.order);
    } catch (failure) {
      toast.show(errorMessage(failure, t('errors.generic')), 'error');
    }
    setBusy(false);
  };

  return (
    <div className="container page order-page">
      {celebrate && paid ? (
        <section className="order-success" aria-live="polite">
          <span className="order-success-mark">
            <Check size={34} strokeWidth={3} aria-hidden="true" />
          </span>
          <h1 className="page-title">{t('checkout.successTitle')}</h1>
          <span className="caption muted">{t('orders.orderNumber', { number: data.orderNumber })}</span>
        </section>
      ) : (
        <>
          <Link to="/orders" className="btn btn-ghost btn-sm back-link">
            <ArrowLeft size={16} aria-hidden="true" />
            {t('orders.title')}
          </Link>
          <header className="page-header">
            <div className="row spread wrap">
              <h1 className="page-title">{data.orderNumber}</h1>
              <OrderStatusBadge status={data.status} />
            </div>
            <span className="caption muted">{formatDateTime(data.createdAt)}</span>
          </header>
        </>
      )}
      {celebrate && data.status === 'PENDING_PAYMENT' && sessionId && (
        <p className="row small muted">
          <LoaderCircle size={16} className="spin" aria-hidden="true" />
          {t('checkout.confirmingPayment')}
        </p>
      )}
      {data.awaitingPayment && !sessionId && (
        <div className="card order-pay">
          {celebrate && <p className="small">{t('checkout.paymentFallback')}</p>}
          <div className="row wrap">
            <button type="button" className="btn btn-primary btn-pay" onClick={pay} disabled={busy}>
              {busy ? <LoaderCircle size={17} className="spin" aria-hidden="true" /> : <Lock size={16} aria-hidden="true" />}
              {t('checkout.pay', { amount: formatMoney(data.total) })}
            </button>
            {data.cancellable && (
              <button type="button" className="btn btn-secondary" onClick={() => setConfirming('cancel')} disabled={busy}>
                {t('orders.cancel')}
              </button>
            )}
          </div>
        </div>
      )}
      <div className="two-col">
        <div className="stack">
          {data.items.map((item) => (
            <section key={item.id} className="card stack">
              <div className="row spread">
                <h2 className="offer-title">
                  {item.title}
                  {item.quantity > 1 && <span className="muted"> × {item.quantity}</span>}
                </h2>
                <strong>{formatMoney(item.cashPaid)}</strong>
              </div>
              {(item.refunded || item.pointsEarned > 0) && (
                <div className="row wrap">
                  {item.pointsEarned > 0 && <span className="earn-chip">{t('checkout.pointsToEarn', { points: item.pointsEarned })}</span>}
                  {item.refunded && <span className="badge badge-soft">{t('orders.statuses.REFUNDED')}</span>}
                </div>
              )}
              {item.vouchers.length > 0 && (
                <div className="stack" style={{ gap: 10 }}>
                  {item.vouchers.map((voucher) => (
                    <VoucherCard key={voucher.code} voucher={voucher} />
                  ))}
                </div>
              )}
            </section>
          ))}
        </div>
        <aside className="card stack detail-aside">
          <dl className="kv-list">
            <div className="kv">
              <dt>{t('common.subtotal')}</dt>
              <dd>{formatMoney(data.subtotal)}</dd>
            </div>
            {data.pointsRedeemed > 0 && (
              <div className="kv kv-accent">
                <dt>{t('orders.pointsRedeemed', { points: data.pointsRedeemed })}</dt>
                <dd>−{formatMoney(data.pointsDiscount)}</dd>
              </div>
            )}
            <div className="kv kv-total">
              <dt>{t('common.total')}</dt>
              <dd>{formatMoney(data.total)}</dd>
            </div>
          </dl>
          {data.refunds.length > 0 && (
            <dl className="kv-list">
              {data.refunds.map((refund, index) => (
                <div key={index} className="kv">
                  <dt>
                    {t('orders.refunds')} · {formatDate(refund.createdAt)}
                  </dt>
                  <dd>{formatMoney(refund.amount)}</dd>
                </div>
              ))}
            </dl>
          )}
          {refundable && (
            <button type="button" className="btn btn-ghost btn-sm" onClick={() => setConfirming('refund')}>
              {t('orders.refund')}
            </button>
          )}
          {celebrate && paid && (
            <Link to="/orders" className="btn btn-secondary btn-block">
              {t('orders.title')}
            </Link>
          )}
        </aside>
      </div>
      <ConfirmSheet
        open={confirming !== null}
        title={confirming === 'refund' ? t('orders.refund') : t('orders.cancel')}
        confirmLabel={t('common.confirm')}
        danger
        busy={busy}
        onClose={() => setConfirming(null)}
        onConfirm={() => run(() => (confirming === 'refund' ? commerceApi.refund(data.id) : commerceApi.cancel(data.id)))}
      >
        {confirming === 'refund' ? t('orders.refundConfirm') : t('orders.cancelConfirm')}
      </ConfirmSheet>
    </div>
  );
}
