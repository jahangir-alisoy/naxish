import type { ComponentType } from 'react';
import { Navigate, createBrowserRouter } from 'react-router';
import { RootLayout } from './RootLayout';
import { RequireActive } from './guards';
import { PageLoader } from './PageLoader';
import NotFoundPage from '../features/info/NotFoundPage';

const RELOAD_KEY = 'naxish.chunkReload';

async function loadPage(loader: () => Promise<{ default: ComponentType }>) {
  try {
    const module = await loader();
    sessionStorage.removeItem(RELOAD_KEY);
    return module;
  } catch (error) {
    if (!sessionStorage.getItem(RELOAD_KEY)) {
      sessionStorage.setItem(RELOAD_KEY, '1');
      window.location.reload();
      return new Promise<never>(() => undefined);
    }
    throw error;
  }
}

function page(loader: () => Promise<{ default: ComponentType }>) {
  return async () => ({ Component: (await loadPage(loader)).default });
}

export const router = createBrowserRouter([
  {
    element: <RootLayout />,
    HydrateFallback: PageLoader,
    children: [
      { index: true, lazy: page(() => import('../features/catalog/HomePage')) },
      { path: 'explore', lazy: page(() => import('../features/catalog/ExplorePage')) },
      { path: 'bundles', lazy: page(() => import('../features/catalog/BundlesPage')) },
      { path: 'events', lazy: page(() => import('../features/catalog/EventsPage')) },
      { path: 'categories/:slug', lazy: page(() => import('../features/catalog/CategoryPage')) },
      { path: 'offers/:slug', lazy: page(() => import('../features/catalog/OfferDetailPage')) },
      { path: 'partners/:slug', lazy: page(() => import('../features/catalog/PartnerPage')) },
      { path: 'ai', lazy: page(() => import('../features/recommendations/ForYouPage')) },
      { path: 'ai/chat', lazy: page(() => import('../features/assistant/AssistantPage')) },
      { path: 'for-you', element: <Navigate to="/ai" replace /> },
      { path: 'plus', lazy: page(() => import('../features/plus/PlusPage')) },
      { path: 'auth', lazy: page(() => import('../features/auth/SignInPage')) },
      { path: 'auth/complete-profile', lazy: page(() => import('../features/auth/CompleteProfilePage')) },
      { path: 'about', lazy: page(() => import('../features/info/AboutPage')) },
      { path: 'how-it-works', lazy: page(() => import('../features/info/HowItWorksPage')) },
      { path: 'terms', lazy: page(() => import('../features/info/TermsPage')) },
      { path: 'privacy-policy', lazy: page(() => import('../features/info/PrivacyPolicyPage')) },
      {
        element: <RequireActive />,
        children: [
          { path: 'cart', lazy: page(() => import('../features/commerce/CartPage')) },
          { path: 'checkout', lazy: page(() => import('../features/commerce/CheckoutPage')) },
          { path: 'orders', lazy: page(() => import('../features/commerce/OrdersPage')) },
          { path: 'orders/:orderId', lazy: page(() => import('../features/commerce/OrderDetailPage')) },
          { path: 'account', lazy: page(() => import('../features/account/AccountPage')) },
          { path: 'account/settings', lazy: page(() => import('../features/account/SettingsPage')) },
          { path: 'account/privacy', lazy: page(() => import('../features/account/PrivacyPage')) },
          { path: 'favorites', lazy: page(() => import('../features/account/FavoritesPage')) },
          { path: 'rewards', lazy: page(() => import('../features/loyalty/RewardsPage')) },
          { path: 'league', lazy: page(() => import('../features/loyalty/LeaguePage')) },
          { path: 'referral', lazy: page(() => import('../features/loyalty/ReferralPage')) },
          { path: 'notifications', lazy: page(() => import('../features/inbox/NotificationsPage')) },
        ],
      },
      { path: '*', Component: NotFoundPage },
    ],
  },
]);
