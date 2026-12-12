import type { CSSProperties } from 'react';
import { Sparkles } from 'lucide-react';

export function AiOrb({ size = 56, thinking = false }: { size?: number; thinking?: boolean }) {
  return (
    <span className={`orb${thinking ? ' is-thinking' : ''}`} style={{ '--orb': `${size}px` } as CSSProperties} aria-hidden="true">
      <span className="orb-glow" />
      <span className="orb-core">
        <Sparkles size={Math.round(size * 0.46)} strokeWidth={2.1} />
      </span>
    </span>
  );
}
