import type { ReactNode } from 'react';
import { useTranslation } from 'react-i18next';
import { Burst } from './Burst';

interface CelebrationProps {
  icon: ReactNode;
  title: string;
  text?: string;
  onClose: () => void;
}

export function Celebration({ icon, title, text, onClose }: CelebrationProps) {
  const { t } = useTranslation();
  return (
    <div className="celebrate" role="dialog" aria-modal="true" aria-label={title} onClick={onClose}>
      <div className="celebrate-card" onClick={(event) => event.stopPropagation()}>
        <div className="celebrate-medal">
          <Burst count={22} />
          {icon}
        </div>
        <h2 className="celebrate-title">{title}</h2>
        {text && <p className="celebrate-text">{text}</p>}
        <button type="button" className="btn btn-primary btn-lg btn-block" onClick={onClose} autoFocus>
          {t('common.continue')}
        </button>
      </div>
    </div>
  );
}
