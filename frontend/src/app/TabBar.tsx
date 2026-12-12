import { NavLink, useLocation, useNavigate } from 'react-router';
import { useTranslation } from 'react-i18next';
import { Compass, House, ShoppingBag, Sparkle, User, type IconComponent } from '../design-system/icons';
import { useAuth } from '../features/auth/AuthProvider';
import { useGlassLens } from '../design-system/components/useGlassLens';

interface Tab {
  to: string;
  label: string;
  icon: IconComponent;
  ai?: boolean;
}

function isCurrent(pathname: string, to: string): boolean {
  return to === '/' ? pathname === '/' : pathname === to || pathname.startsWith(`${to}/`);
}

export function TabBar({ cartCount }: { cartCount: number }) {
  const { t } = useTranslation();
  const { user } = useAuth();
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const tabs: Tab[] = [
    { to: '/', label: t('nav.home'), icon: House },
    { to: '/explore', label: t('nav.explore'), icon: Compass },
    { to: '/ai', label: t('nav.ai'), icon: Sparkle, ai: true },
    { to: '/cart', label: t('nav.cart'), icon: ShoppingBag },
    { to: user ? '/account' : '/auth', label: t('nav.account'), icon: User },
  ];
  const selected = tabs.findIndex((tab) => isCurrent(pathname, tab.to));
  const lens = useGlassLens<HTMLElement>(selected, (index) => navigate(tabs[index].to));

  return (
    <nav ref={lens.trackRef} className={`tab-bar ${lens.trackClassName}`} aria-label={t('common.menu')} {...lens.handlers}>
      <span ref={lens.lensRef} className="glass-lens" aria-hidden="true" />
      {tabs.map((tab, index) => {
        const Icon = tab.icon;
        const under = index === lens.hovered;
        return (
          <NavLink
            key={tab.to}
            to={tab.to}
            end={tab.to === '/'}
            draggable={false}
            onClick={lens.guard}
            className={({ isActive }) => [tab.ai && 'tab-ai', isActive && 'active', under && 'is-under-lens'].filter(Boolean).join(' ')}
          >
            {({ isActive }) => (
              <>
                <span className="tab-icon">
                  <Icon size={25} weight={under || (isActive && !lens.dragging) ? 'fill' : 'regular'} />
                  {tab.to === '/cart' && cartCount > 0 && <span className="cart-count">{cartCount}</span>}
                </span>
                <span className="tab-label">{tab.label}</span>
              </>
            )}
          </NavLink>
        );
      })}
    </nav>
  );
}
