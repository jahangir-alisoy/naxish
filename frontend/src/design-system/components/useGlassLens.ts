import { useCallback, useLayoutEffect, useRef, useState, type MouseEvent, type PointerEvent } from 'react';

const DRAG_THRESHOLD = 6;

interface Segment {
  left: number;
  width: number;
  clientLeft: number;
  clientRight: number;
}

interface Gesture {
  pointerId: number;
  startX: number;
  dragging: boolean;
  segments: Segment[];
  origin: number;
  hovered: number;
  frame: number;
  x: number;
}

function segmentsOf(track: HTMLElement | null): HTMLElement[] {
  return track
    ? Array.from(track.children).filter((child): child is HTMLElement => child instanceof HTMLButtonElement || child instanceof HTMLAnchorElement)
    : [];
}

function nearest(segments: Segment[], clientX: number): number {
  let best = 0;
  let bestDistance = Number.POSITIVE_INFINITY;
  segments.forEach((segment, index) => {
    const distance = clientX < segment.clientLeft ? segment.clientLeft - clientX : clientX > segment.clientRight ? clientX - segment.clientRight : 0;
    if (distance < bestDistance) {
      best = index;
      bestDistance = distance;
    }
  });
  return best;
}

function measure(track: HTMLElement): { segments: Segment[]; origin: number } {
  const box = track.getBoundingClientRect();
  const origin = box.left + track.clientLeft - track.scrollLeft;
  const segments = segmentsOf(track).map((element) => {
    const rect = element.getBoundingClientRect();
    return { left: element.offsetLeft, width: element.offsetWidth, clientLeft: rect.left, clientRight: rect.right };
  });
  return { segments, origin };
}

function tick() {
  if (typeof navigator !== 'undefined' && 'vibrate' in navigator) {
    try {
      navigator.vibrate(6);
    } catch {
      return;
    }
  }
}

export function useGlassLens<T extends HTMLElement>(selectedIndex: number, onSelect: (index: number) => void) {
  const trackRef = useRef<T>(null);
  const lensRef = useRef<HTMLSpanElement>(null);
  const gesture = useRef<Gesture | null>(null);
  const suppressClick = useRef(false);
  const [hovered, setHovered] = useState<number | null>(null);
  const [dragging, setDragging] = useState(false);
  const [ready, setReady] = useState(false);

  const place = useCallback((left: number, width: number) => {
    const lens = lensRef.current;
    if (lens) {
      lens.style.setProperty('--lens-x', `${left}px`);
      lens.style.setProperty('--lens-w', `${width}px`);
    }
  }, []);

  const placeOn = useCallback(
    (index: number) => {
      const segment = segmentsOf(trackRef.current)[index];
      if (segment) {
        place(segment.offsetLeft, segment.offsetWidth);
      }
    },
    [place],
  );

  useLayoutEffect(() => {
    placeOn(selectedIndex);
    const track = trackRef.current;
    if (!track || typeof ResizeObserver === 'undefined') {
      return;
    }
    const observer = new ResizeObserver(() => {
      if (!gesture.current?.dragging) {
        placeOn(selectedIndex);
      }
    });
    observer.observe(track);
    segmentsOf(track).forEach((segment) => observer.observe(segment));
    return () => observer.disconnect();
  }, [selectedIndex, placeOn]);

  useLayoutEffect(() => {
    const frame = requestAnimationFrame(() => setReady(true));
    return () => cancelAnimationFrame(frame);
  }, []);

  const apply = () => {
    const current = gesture.current;
    if (!current) {
      return;
    }
    current.frame = 0;
    const { segments, origin, x } = current;
    if (segments.length === 0) {
      return;
    }
    const index = nearest(segments, x);
    const width = segments[index].width;
    const first = segments[0].left;
    const last = segments[segments.length - 1];
    const left = Math.min(Math.max(x - origin - width / 2, first), last.left + last.width - width);
    place(left, width);
    if (index !== current.hovered) {
      current.hovered = index;
      setHovered(index);
      tick();
      const track = trackRef.current;
      if (track && track.scrollWidth > track.clientWidth) {
        segmentsOf(track)[index]?.scrollIntoView({ block: 'nearest', inline: 'nearest' });
      }
    }
  };

  const end = (event: PointerEvent<T>, commit: boolean) => {
    const current = gesture.current;
    if (!current || current.pointerId !== event.pointerId) {
      return;
    }
    gesture.current = null;
    if (current.frame) {
      cancelAnimationFrame(current.frame);
    }
    if (!current.dragging) {
      return;
    }
    const track = trackRef.current;
    if (track?.hasPointerCapture(event.pointerId)) {
      track.releasePointerCapture(event.pointerId);
    }
    setDragging(false);
    setHovered(null);
    if (!commit) {
      placeOn(selectedIndex);
      return;
    }
    const index = nearest(current.segments, event.clientX);
    suppressClick.current = true;
    placeOn(index);
    if (index !== selectedIndex) {
      onSelect(index);
    }
  };

  const handlers = {
    onPointerDown: (event: PointerEvent<T>) => {
      suppressClick.current = false;
      if (event.button !== 0 || !event.isPrimary) {
        return;
      }
      gesture.current = { pointerId: event.pointerId, startX: event.clientX, dragging: false, segments: [], origin: 0, hovered: -1, frame: 0, x: event.clientX };
    },
    onPointerMove: (event: PointerEvent<T>) => {
      const current = gesture.current;
      if (!current || current.pointerId !== event.pointerId) {
        return;
      }
      if (!current.dragging) {
        if (Math.abs(event.clientX - current.startX) < DRAG_THRESHOLD) {
          return;
        }
        const track = trackRef.current;
        if (!track) {
          return;
        }
        Object.assign(current, measure(track), { dragging: true });
        track.setPointerCapture(event.pointerId);
        setDragging(true);
      }
      current.x = event.clientX;
      if (!current.frame) {
        current.frame = requestAnimationFrame(apply);
      }
    },
    onPointerUp: (event: PointerEvent<T>) => end(event, true),
    onPointerCancel: (event: PointerEvent<T>) => end(event, false),
    onLostPointerCapture: (event: PointerEvent<T>) => {
      if (event.target === event.currentTarget) {
        end(event, false);
      }
    },
  };

  const guard = (event: MouseEvent) => {
    if (suppressClick.current && event.detail > 0) {
      suppressClick.current = false;
      event.preventDefault();
      return true;
    }
    return false;
  };

  const select = (index: number, event: MouseEvent) => {
    if (!guard(event)) {
      onSelect(index);
    }
  };

  const trackClassName = ['lens-track', selectedIndex >= 0 && 'has-selection', dragging && 'is-dragging', ready && 'is-ready'].filter(Boolean).join(' ');

  return { trackRef, lensRef, hovered, dragging, trackClassName, handlers, select, guard };
}
