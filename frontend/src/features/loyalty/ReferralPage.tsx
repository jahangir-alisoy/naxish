import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { Gift } from '../../design-system/icons';
import { accountApi } from '../../shared/api/endpoints';
import { formatDate, formatNumber } from '../../shared/format';
import { CopyButton } from '../../design-system/components/CopyButton';
import { ShareButton } from '../../design-system/components/ShareButton';
import { InfoTip } from '../../design-system/components/InfoTip';
import { ErrorState } from '../../design-system/components/States';
import { Initials } from '../../design-system/components/Initials';
import { PageLoader } from '../../app/PageLoader';

const STATUS_CLASS: Record<string, string> = {
  QUALIFIED: 'badge-success',
  PENDING: 'badge-soft',
  UNDER_REVIEW: 'badge-warning',
  REJECTED: 'badge-danger',
  REVERSED: 'badge-danger',
};

export default function ReferralPage() {
  const { t } = useTranslation();
  const referral = useQuery({ queryKey: ['referral'], queryFn: accountApi.referral, staleTime: 0 });
  if (referral.isLoading) {
    return <PageLoader />;
  }
  if (referral.isError || !referral.data) {
    return (
      <div className="container page">
        <ErrorState error={referral.error} onRetry={() => referral.refetch()} />
      </div>
    );
  }
  const data = referral.data;
  const link = data.shareUrl ?? `${window.location.origin}/auth?ref=${data.code}`;
  return (
    <div className="container page referral-page">
      <section className="referral-hero">
        <span className="referral-art" aria-hidden="true">
          <span className="referral-orbit" />
          <Gift size={36} weight="duotone" />
        </span>
        <h1 className="referral-title">{t('referral.title')}</h1>
        <div className="referral-reward">
          <strong>+{data.rewardPoints}</strong>
          <span>{t('referral.perFriend')}</span>
          <InfoTip label={t('referral.terms')}>
            <span>{t('referral.termsText')}</span>
          </InfoTip>
        </div>
        <div className="referral-code">
          <span className="referral-code-value">{data.code}</span>
          <CopyButton value={link} label={data.code} />
        </div>
        <ShareButton text={t('referral.shareText', { points: data.rewardPoints })} url={link} className="btn btn-primary btn-lg btn-block" />
      </section>
      <div className="referral-stats">
        <div className="referral-stat">
          <span className="referral-stat-value">{formatNumber(data.joined)}</span>
          <span className="referral-stat-label">{t('referral.joined')}</span>
        </div>
        <div className="referral-stat">
          <span className="referral-stat-value">{formatNumber(data.qualified)}</span>
          <span className="referral-stat-label">{t('referral.qualified')}</span>
        </div>
        <div className="referral-stat is-points">
          <span className="referral-stat-value">+{formatNumber(data.earnedPoints)}</span>
          <span className="referral-stat-label">{t('referral.earned')}</span>
        </div>
      </div>
      {data.referrals.length > 0 && (
        <ul className="referral-list">
          {data.referrals.map((item, index) => (
            <li key={`${item.createdAt}-${index}`} className="referral-row">
              <Initials name={item.name ?? '?'} initials={(item.name ?? '?').slice(0, 1).toUpperCase()} size={38} />
              <div className="referral-row-copy">
                <strong>{item.name ?? t('referral.friend')}</strong>
                <span className="caption tertiary">{formatDate(item.qualifiedAt ?? item.createdAt)}</span>
              </div>
              <span className={`badge ${STATUS_CLASS[item.status] ?? 'badge-soft'}`}>
                {t(`loyalty.referralStatuses.${item.status}`, { defaultValue: item.status })}
              </span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
