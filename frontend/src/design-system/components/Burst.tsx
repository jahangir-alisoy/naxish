import type { CSSProperties } from 'react';

const COLORS = ['#ff5c74', '#f2b55a', '#a78bfa', '#5b8cff', '#4cd391', '#ffe39a'];

export function Burst({ count = 18 }: { count?: number }) {
  return (
    <span className="burst" aria-hidden="true">
      {Array.from({ length: count }, (_, index) => {
        const angle = (360 / count) * index + (index % 2) * 9;
        const distance = 46 + ((index * 37) % 40);
        const style = {
          '--a': `${angle}deg`,
          '--d': `${distance}px`,
          '--c': COLORS[index % COLORS.length],
          '--s': `${0.7 + ((index * 13) % 7) / 10}`,
        } as CSSProperties;
        return <span key={index} style={style} />;
      })}
    </span>
  );
}
