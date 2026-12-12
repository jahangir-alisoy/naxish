import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { ArrowUp, Crown, Sparkles } from '../../design-system/icons';
import { accountApi, assistantApi, catalogApi } from '../../shared/api/endpoints';
import { CardGridSkeleton, EmptyState, ErrorState, errorMessage } from '../../design-system/components/States';
import { useToast } from '../../design-system/components/Toast';
import { useAuth } from '../auth/AuthProvider';
import { preferencesUpdate } from '../account/preferencesUpdate';
import { RecommendedOffers } from '../catalog/OfferCollection';
import { AiMark } from '../assistant/AiMark';

function ConsentPrompt() {
  const { t } = useTranslation();
  const toast = useToast();
  const queryClient = useQueryClient();
  const { refresh } = useAuth();
  const [busy, setBusy] = useState(false);

  const decide = async (enabled: boolean) => {
    setBusy(true);
    try {
      const current = await accountApi.preferences();
      await accountApi.updatePreferences(preferencesUpdate(current, { personalizationEnabled: enabled }));
      await refresh();
      void queryClient.invalidateQueries({ queryKey: ['recommendations'] });
    } catch (failure) {
      toast.show(errorMessage(failure, t('errors.generic')), 'error');
    } finally {
      setBusy(false);
    }
  };

  return (
    <section className="ai-consent">
      <Sparkles size={20} aria-hidden="true" />
      <strong>{t('forYou.consentTitle')}</strong>
      <div className="row">
        <button type="button" className="btn btn-primary btn-sm" onClick={() => decide(true)} disabled={busy}>
          {t('forYou.enable')}
        </button>
        <button type="button" className="btn btn-ghost btn-sm" onClick={() => decide(false)} disabled={busy}>
          {t('forYou.notNow')}
        </button>
      </div>
    </section>
  );
}

function AskBar() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const suggestions = useQuery({ queryKey: ['assistant', 'suggestions'], queryFn: assistantApi.suggestions, staleTime: 5 * 60_000 });
  return (
    <div className="ask">
      <Link to="/ai/chat" className="ask-bar">
        <span>{t('assistant.placeholder')}</span>
        <span className="ask-send" aria-hidden="true">
          <ArrowUp size={18} />
        </span>
      </Link>
      {suggestions.data && suggestions.data.length > 0 && (
        <div className="chip-scroller ask-chips">
          {suggestions.data.slice(0, 4).map((question) => (
            <button key={question} type="button" className="chip" onClick={() => navigate(`/ai/chat?q=${encodeURIComponent(question)}`)}>
              {question}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}

export default function ForYouPage() {
  const { t } = useTranslation();
  const { user, isActive, isPlus } = useAuth();
  const recommendations = useQuery({
    queryKey: ['recommendations', 'FOR_YOU', user?.id ?? 'anonymous', isPlus],
    queryFn: () => catalogApi.recommendations('FOR_YOU', 24),
  });
  const personalized = recommendations.data?.personalized === true;

  return (
    <div className="container page ai-page">
      <section className="ai-hero">
        <span className="ai-hero-aurora" aria-hidden="true" />
        <AiMark size={76} variant="glyph" />
        <h1 className="ai-title">{t('assistant.name')}</h1>
        <AskBar />
      </section>
      {isActive && isPlus && user && !user.personalizationDecided && <ConsentPrompt />}
      <section className="section">
        <div className="section-header">
          <h2 className="section-title row" style={{ gap: 8 }}>
            {personalized ? t('forYou.title') : t('forYou.popularFallback')}
            {personalized && <span className="ai-chip">AI</span>}
          </h2>
          {!isPlus && (
            <Link to={user ? '/plus' : '/auth?returnTo=%2Fai'} className="ai-unlock">
              <Crown size={14} aria-hidden="true" />
              {user ? t('forYou.unlock') : t('common.signIn')}
            </Link>
          )}
        </div>
        {recommendations.isLoading && <CardGridSkeleton count={4} />}
        {recommendations.isError && <ErrorState error={recommendations.error} onRetry={() => recommendations.refetch()} />}
        {recommendations.data && recommendations.data.items.length === 0 && <EmptyState title={t('explore.empty')} />}
        {recommendations.data && recommendations.data.items.length > 0 && <RecommendedOffers data={recommendations.data} layout="grid" />}
      </section>
    </div>
  );
}
