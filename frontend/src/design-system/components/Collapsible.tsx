import { useId, useState, type ReactNode } from 'react';
import { useTranslation } from 'react-i18next';
import { ChevronDown } from '../icons';

export function useDisclosure(initial = false) {
  const [open, setOpen] = useState(initial);
  const id = useId();
  return { open, id, toggle: () => setOpen((value) => !value) };
}

export function Collapsible({ open, id, children }: { open: boolean; id: string; children: ReactNode }) {
  return (
    <div id={id} className={`collapsible${open ? ' is-open' : ''}`} inert={!open}>
      <div className="collapsible-inner">{children}</div>
    </div>
  );
}

export function DisclosureButton({ open, id, onToggle, label, meta, icon, variant = 'link' }: {
  open: boolean;
  id: string;
  onToggle: () => void;
  label?: string;
  meta?: ReactNode;
  icon?: ReactNode;
  variant?: 'link' | 'row';
}) {
  const { t } = useTranslation();
  return (
    <button type="button" className={`disclosure disclosure-${variant}${open ? ' is-open' : ''}`} aria-expanded={open} aria-controls={id} onClick={onToggle}>
      {icon}
      <span className="disclosure-label">{label ?? (open ? t('common.showLess') : t('common.showAll'))}</span>
      {meta !== undefined && <span className="disclosure-meta">{meta}</span>}
      <ChevronDown size={14} className="disclosure-chevron" aria-hidden="true" />
    </button>
  );
}
