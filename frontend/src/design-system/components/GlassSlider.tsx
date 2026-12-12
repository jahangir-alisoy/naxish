import { useRef, useState, type KeyboardEvent, type PointerEvent } from 'react';

interface GlassSliderProps {
  value: number;
  max: number;
  label: string;
  valueText?: string;
  snap?: (value: number) => number;
  onChange: (value: number) => void;
}

export function GlassSlider({ value, max, label, valueText, snap = (next) => next, onChange }: GlassSliderProps) {
  const trackRef = useRef<HTMLDivElement>(null);
  const [dragging, setDragging] = useState(false);
  const percent = max > 0 ? Math.min(100, Math.max(0, (value / max) * 100)) : 0;

  const commit = (next: number) => {
    const clamped = Math.round(Math.min(max, Math.max(0, next)));
    const snapped = snap(clamped);
    if (snapped !== value) {
      onChange(snapped);
    }
  };

  const fromPointer = (clientX: number) => {
    const rect = trackRef.current?.getBoundingClientRect();
    if (!rect || rect.width === 0) {
      return;
    }
    commit(((clientX - rect.left) / rect.width) * max);
  };

  const onPointerDown = (event: PointerEvent<HTMLDivElement>) => {
    if (event.button !== 0 || max <= 0) {
      return;
    }
    event.currentTarget.setPointerCapture(event.pointerId);
    setDragging(true);
    fromPointer(event.clientX);
  };

  const onPointerMove = (event: PointerEvent<HTMLDivElement>) => {
    if (dragging) {
      fromPointer(event.clientX);
    }
  };

  const stop = (event: PointerEvent<HTMLDivElement>) => {
    if (event.currentTarget.hasPointerCapture(event.pointerId)) {
      event.currentTarget.releasePointerCapture(event.pointerId);
    }
    setDragging(false);
  };

  const onKeyDown = (event: KeyboardEvent<HTMLDivElement>) => {
    const coarse = Math.max(1, Math.round(max / 10));
    const moves: Record<string, number> = {
      ArrowLeft: value - 1,
      ArrowDown: value - 1,
      ArrowRight: value + 1,
      ArrowUp: value + 1,
      PageDown: value - coarse,
      PageUp: value + coarse,
      Home: 0,
      End: max,
    };
    if (event.key in moves) {
      event.preventDefault();
      let target = Math.min(max, Math.max(0, moves[event.key]));
      const direction = Math.sign(target - value);
      while (direction !== 0 && snap(target) === value && target > 0 && target < max) {
        target += direction;
      }
      commit(target);
    }
  };

  return (
    <div
      ref={trackRef}
      className={`glass-slider${dragging ? ' is-dragging' : ''}${value <= 0 ? ' is-empty' : ''}`}
      style={{ ['--slider-p' as string]: `${percent}%` }}
      role="slider"
      tabIndex={max > 0 ? 0 : -1}
      aria-label={label}
      aria-valuemin={0}
      aria-valuemax={max}
      aria-valuenow={value}
      aria-valuetext={valueText}
      aria-disabled={max <= 0}
      onPointerDown={onPointerDown}
      onPointerMove={onPointerMove}
      onPointerUp={stop}
      onPointerCancel={stop}
      onKeyDown={onKeyDown}
    >
      <span className="glass-slider-track" aria-hidden="true">
        <span className="glass-slider-fill" />
      </span>
      <span className="glass-slider-thumb" aria-hidden="true" />
    </div>
  );
}
