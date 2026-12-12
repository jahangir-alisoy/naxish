import { Link } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { Award, ChevronRight, Crown, Timer } from '../../design-system/icons';
import { catalogApi } from '../../shared/api/endpoints';
import { CardGridSkeleton, ErrorState } from '../../design-system/components/States';
import { CategoryIcon } from '../../design-system/components/CategoryIcon';
import { useAuth } from '../auth/AuthProvider';
import { OfferRail, RecommendedOffers } from './OfferCollection';
import { OfferCard } from './OfferCard';
import { LiveSearch } from './LiveSearch';

function Hero() {
  const { t } = useTranslation();
  return (
    <section className="hero">
      <div className="container hero-inner">
        <div className="hero-copy">
          <h1 className="hero-title">{t('home.heroTitle')}</h1>
          <LiveSearch large />
        </div>
      </div>
    </section>
  );
}

function Partners() {
  const { t } = useTranslation();
  const partners = useQuery({ queryKey: ['partners'], queryFn: catalogApi.partners, staleTime: 5 * 60_000 });
  const active = (partners.data ?? []).filter((partner) => partner.offerCount > 0).sort((a, b) => b.offerCount - a.offerCount);
  if (active.length === 0) {
    return null;
  }
  return (
    <section className="section">
      <div className="section-header">
        <h2 className="section-title">{t('home.partnersTitle')}</h2>
      </div>
      <div className="partner-strip">
        {active.map((partner) => (
          <Link key={partner.id} to={`/partners/${partner.slug}`} className="partner-chip">
            {partner.logoPath ? <img src={partner.logoPath} alt="" loading="lazy" /> : <span className="partner-chip-fallback">{partner.name.slice(0, 1)}</span>}
            <span className="partner-chip-name">{partner.name}</span>
          </Link>
        ))}
      </div>
    </section>
  );
}

export default function HomePage() {
  const { t } = useTranslation();
  const { isActive, isPlus } = useAuth();
  const home = useQuery({ queryKey: ['home', isPlus], queryFn: catalogApi.home });
  const recommendations = useQuery({
    queryKey: ['recommendations', 'HOME', isActive, isPlus],
    queryFn: () => catalogApi.recommendations('HOME', 8),
    enabled: isActive,
  });

  return (
    <>
      <Hero />
      <div className="container">
        {home.isLoading && (
          <div className="section">
            <CardGridSkeleton count={4} />
          </div>
        )}
        {home.isError && (
          <div className="section">
            <ErrorState error={home.error} onRetry={() => home.refetch()} />
          </div>
        )}
        {home.data && (
          <>
            {home.data.earlyAccess.length > 0 && (
              <section className="section early-section">
                <div className="section-header">
                  <h2 className="section-title row" style={{ gap: 8 }}>
                    <Timer size={20} aria-hidden="true" />
                    {t('plus.earlyTitle')}
                  </h2>
                  <Link to="/plus" className="early-chip">
                    <Crown size={13} aria-hidden="true" />
                    {t('common.plus')}
                  </Link>
                </div>
                <div className="offer-rail">
                  {home.data.earlyAccess.map((offer) => (
                    <OfferCard key={offer.id} offer={offer} />
                  ))}
                </div>
              </section>
            )}
            {home.data.featuredCampaign && (
              <section className="section">
                <div className="feature-band">
                  <div className="stack">
                    <span className="badge badge-accent" style={{ alignSelf: 'flex-start' }}>
                      {home.data.featuredCampaign.audience === 'PLUS' ? t('common.plus') : t('home.popular')}
                    </span>
                    <h2 className="section-title">{home.data.featuredCampaign.name}</h2>
                    {home.data.featuredCampaign.bonusPoints > 0 && (
                      <p className="reason">
                        <Award size={16} aria-hidden="true" />
                        {t('home.campaignBonus', { points: home.data.featuredCampaign.bonusPoints })}
                      </p>
                    )}
                  </div>
                </div>
                <div className="offer-rail" style={{ marginTop: 16 }}>
                  {home.data.featuredCampaign.offers.map((offer) => (
                    <OfferCard key={offer.id} offer={offer} />
                  ))}
                </div>
              </section>
            )}
            {recommendations.data?.personalized && recommendations.data.items.length > 0 && (
              <section className="section">
                <div className="section-header">
                  <h2 className="section-title row" style={{ gap: 8 }}>
                    {t('home.forYou')}
                    <span className="ai-chip">AI</span>
                  </h2>
                  <Link to="/ai" className="section-link row" style={{ gap: 2 }}>
                    {t('common.seeAll')}
                    <ChevronRight size={16} aria-hidden="true" />
                  </Link>
                </div>
                <RecommendedOffers data={recommendations.data} layout="rail" />
              </section>
            )}
            <OfferRail title={t('home.popular')} offers={home.data.popular} link="/explore" />
            {!isPlus && (
              <section className="section">
                <Link to="/plus" className="plus-banner plus-banner-wide">
                  <span className="plus-banner-icon">
                    <Crown size={22} aria-hidden="true" />
                  </span>
                  <span className="plus-banner-title">{t('plus.title')}</span>
                  <span className="plus-banner-cta">{t('plus.get')}</span>
                </Link>
              </section>
            )}
            <OfferRail title={t('home.bestValueBundles')} offers={home.data.bestValueBundles} link="/bundles" />
            <OfferRail title={t('home.thisWeek')} offers={home.data.thisWeek} link="/events" />
            <OfferRail title={t('home.endingSoon')} offers={home.data.endingSoon} link="/explore?sort=ENDING_SOON" />
            <section className="section">
              <div className="section-header">
                <h2 className="section-title">{t('home.categories')}</h2>
              </div>
              <div className="category-grid">
                {home.data.categories.map((category) => (
                  <Link key={category.id} to={`/categories/${category.slug}`} className="category-tile">
                    <span className="category-icon">
                      <CategoryIcon iconKey={category.iconKey} />
                    </span>
                    <strong>{category.name}</strong>
                    <span className="caption tertiary">{t('partners.offers', { count: category.offerCount })}</span>
                  </Link>
                ))}
              </div>
            </section>
          </>
        )}
        <Partners />
      </div>
    </>
  );
}
