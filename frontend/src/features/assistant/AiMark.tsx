import { useId, type CSSProperties } from 'react';
import sparkleFill from '@phosphor-icons/core/fill/sparkle-fill.svg?raw';

const PATHS = Array.from(sparkleFill.matchAll(/ d="([^"]+)"/g), (match) => match[1]);

interface AiMarkProps {
  size?: number;
  thinking?: boolean;
  variant?: 'tile' | 'glyph';
}

export function AiMark({ size = 28, thinking = false, variant = 'tile' }: AiMarkProps) {
  const id = `ai${useId().replace(/[^a-zA-Z0-9_-]/g, '')}`;
  const style = { '--ai': `${size}px` } as CSSProperties;
  if (variant === 'glyph') {
    return (
      <span className={`ai-glyph${thinking ? ' is-thinking' : ''}`} style={style} aria-hidden="true">
        <svg viewBox="0 0 256 256" width={size} height={size}>
          <defs>
            <linearGradient id={id} x1="0.1" y1="0" x2="0.9" y2="1">
              <stop offset="0" stopColor="#f0435f" />
              <stop offset="0.52" stopColor="#a23cc9" />
              <stop offset="1" stopColor="#4f5bd5" />
            </linearGradient>
          </defs>
          {PATHS.map((d) => (
            <path key={d} d={d} fill={`url(#${id})`} />
          ))}
        </svg>
      </span>
    );
  }
  return (
    <span className={`ai-tile${thinking ? ' is-thinking' : ''}`} style={style} aria-hidden="true">
      <svg viewBox="0 0 256 256" width={Math.round(size * 0.56)} height={Math.round(size * 0.56)} fill="#fff">
        {PATHS.map((d) => (
          <path key={d} d={d} />
        ))}
      </svg>
    </span>
  );
}
