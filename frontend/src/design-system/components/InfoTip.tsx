import { useEffect, useRef, useState, type ReactNode } from 'react';
import { Info } from 'lucide-react';

export function InfoTip({ label, children }: { label: string; children: ReactNode }) {
  const ref = useRef<HTMLSpanElement>(null);
  const [open, setOpen] = useState(false);
  const [end, setEnd] = useState(false);

  useEffect(() => {
    if (!open) {
      return;
    }
    const close = (event: PointerEvent) => {
      if (!ref.current?.contains(event.target as Node)) {
        setOpen(false);
      }
    };
    const escape = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        setOpen(false);
      }
    };
    document.addEventListener('pointerdown', close);
    document.addEventListener('keydown', escape);
    return () => {
      document.removeEventListener('pointerdown', close);
      document.removeEventListener('keydown', escape);
    };
  }, [open]);

  const toggle = () => {
    const rect = ref.current?.getBoundingClientRect();
    setEnd(rect ? rect.left > window.innerWidth / 2 : false);
    setOpen((current) => !current);
  };

  return (
    <span ref={ref} className="info-tip">
      <button type="button" className="info-tip-btn" aria-label={label} aria-expanded={open} onClick={toggle}>
        <Info size={15} aria-hidden="true" />
      </button>
      {open && (
        <span role="tooltip" className={`info-tip-bubble${end ? ' is-end' : ''}`}>
          {children}
        </span>
      )}
    </span>
  );
}
