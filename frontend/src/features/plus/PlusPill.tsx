import { Link } from 'react-router';
import { useTranslation } from 'react-i18next';
import { Crown } from 'lucide-react';
import { useAuth } from '../auth/AuthProvider';

export function PlusPill() {
  const { t } = useTranslation();
  const { isPlus } = useAuth();
  if (isPlus) {
    return null;
  }
  return (
    <Link to="/plus" className="plus-pill">
      <Crown size={15} strokeWidth={2.4} aria-hidden="true" />
      <span>{t('plus.get')}</span>
    </Link>
  );
}
