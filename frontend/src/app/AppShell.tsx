import type { ReactNode } from 'react';
import { Link, useLocation, useNavigation } from 'react-router';
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { Moon, Search, ShoppingBag, Sun } from '../design-system/icons';
import { NotificationBell } from '../features/inbox/NotificationBell';
import { PlusPill } from '../features/plus/PlusPill';
import { BrandMark } from '../design-system/components/BrandMark';
import { commerceApi } from '../shared/api/endpoints';
import { useAuth } from '../features/auth/AuthProvider';
import { useAppearance } from '../features/account/useAppearance';
import { UserAvatar } from '../features/account/UserAvatar';
import { LiveSearch } from '../features/catalog/LiveSearch';
import { MainNav } from './MainNav';
import { TabBar } from './TabBar';

const SEARCH_PAGES = ['/explore', '/bundles', '/events', '/categories'];

export function useCartCount(): number {
  const { isActive } = useAuth();
  const cart = useQuery({ queryKey: ['cart'], queryFn: commerceApi.cart, enabled: isActive, staleTime: 30_000 });
  return isActive ? (cart.data?.itemCount ?? 0) : 0;
}

function FooterPreferences() {
  const { t } = useTranslation();
  const { theme, language, changeTheme, changeLanguage } = useAppearance();
  const dark = theme === 'DARK' || (theme === 'SYSTEM' && window.matchMedia('(prefers-color-scheme: dark)').matches);
  return (
    <div className="footer-prefs">
      <button type="button" className="footer-pref" onClick={() => changeLanguage(language === 'az' ? 'en' : 'az')} aria-label={t('common.language')}>
        <span className={language === 'az' ? 'is-on' : undefined}>AZ</span>
        <span className={language === 'en' ? 'is-on' : undefined}>EN</span>
      </button>
      <button
        type="button"
        className="footer-pref"
        onClick={() => changeTheme(dark ? 'LIGHT' : 'DARK')}
        aria-label={`${t('common.theme')}: ${dark ? t('common.themeLight') : t('common.themeDark')}`}
      >
        <span className={dark ? undefined : 'is-on'}>
          <Sun size={15} aria-hidden="true" />
        </span>
        <span className={dark ? 'is-on' : undefined}>
          <Moon size={15} aria-hidden="true" />
        </span>
      </button>
    </div>
  );
}

function NavigationProgress() {
  const navigation = useNavigation();
  return navigation.state === 'loading' ? <div className="nav-progress" role="progressbar" aria-label="…" /> : null;
}

export function AppShell({ children }: { children: ReactNode }) {
  const { t } = useTranslation();
  const { user, isActive } = useAuth();
  const location = useLocation();
  const cartCount = useCartCount();

  return (
    <div className="app-shell">
      <a className="skip-link" href="#main">
        {t('common.skipToContent')}
      </a>
      <NavigationProgress />
      <header className="app-header glass">
        <div className="container app-header-inner">
          <Link to="/" className="brand" aria-label={t('common.appName')}>
            <BrandMark />
            <span>{t('common.appName')}</span>
          </Link>
          <MainNav />
          {!SEARCH_PAGES.some((prefix) => location.pathname.startsWith(prefix)) && <LiveSearch className="header-search" />}
          <div className="header-actions">
            <PlusPill />
            <NotificationBell />
            <Link to="/explore" className="icon-btn mobile-only" aria-label={t('common.search')}>
              <Search size={20} />
            </Link>
            <Link to="/cart" className="icon-btn desktop-only" aria-label={`${t('nav.cart')} (${cartCount})`} style={{ position: 'relative' }}>
              <ShoppingBag size={20} />
              {cartCount > 0 && <span className="cart-count">{cartCount}</span>}
            </Link>
            {user ? (
              <Link to={isActive ? '/account' : '/auth/complete-profile'} className="icon-btn desktop-only" aria-label={t('nav.account')}>
                <UserAvatar />
              </Link>
            ) : (
              <Link to="/auth" className="btn btn-primary btn-sm desktop-only">
                {t('common.signIn')}
              </Link>
            )}
          </div>
        </div>
      </header>
      <main id="main" className="app-main" tabIndex={-1}>
        {children}
      </main>
      {!location.pathname.startsWith('/ai/chat') && (
        <footer className="app-footer">
          <div className="container stack">
            <nav className="footer-links" aria-label={t('nav.about')}>
              <Link to="/about">{t('nav.about')}</Link>
              <Link to="/how-it-works">{t('nav.howItWorks')}</Link>
              <Link to="/terms">{t('nav.terms')}</Link>
              <Link to="/privacy-policy">{t('nav.privacyPolicy')}</Link>
            </nav>
            <FooterPreferences />
            <p className="caption tertiary">
              © {new Date().getFullYear()} {t('common.appName')} · {t('common.tagline')}
            </p>
          </div>
        </footer>
      )}
      <TabBar cartCount={cartCount} />
    </div>
  );
}
