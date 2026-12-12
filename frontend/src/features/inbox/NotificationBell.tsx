import { Link } from 'react-router';
import { useTranslation } from 'react-i18next';
import { Bell } from '../../design-system/icons';
import { useAuth } from '../auth/AuthProvider';
import { useInbox } from './useInbox';

export function NotificationBell() {
  const { t } = useTranslation();
  const { isActive } = useAuth();
  const inbox = useInbox();
  if (!isActive) {
    return null;
  }
  const unread = inbox.data?.unread ?? 0;
  return (
    <Link to="/notifications" className={`icon-btn bell${unread > 0 ? ' has-unread' : ''}`} aria-label={t('inbox.title')}>
      <Bell size={20} aria-hidden="true" />
      {unread > 0 && <span className="bell-count">{unread > 9 ? '9+' : unread}</span>}
    </Link>
  );
}
