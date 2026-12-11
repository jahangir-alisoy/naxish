import type { TFunction } from 'i18next';
import { useEffect, useState } from 'react';

export function useNow(intervalMs = 30_000): number {
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    const id = window.setInterval(() => setNow(Date.now()), intervalMs);
    return () => window.clearInterval(id);
  }, [intervalMs]);
  return now;
}

export function remaining(until: string | undefined, now: number): { days: number; hours: number; minutes: number } | null {
  if (!until) {
    return null;
  }
  const ms = new Date(until).getTime() - now;
  if (ms <= 0) {
    return null;
  }
  const minutes = Math.floor(ms / 60_000);
  return { days: Math.floor(minutes / 1440), hours: Math.floor((minutes % 1440) / 60), minutes: minutes % 60 };
}

export function leftLabel(t: TFunction, left: { days: number; hours: number; minutes: number }): string {
  if (left.days > 0) {
    return t('time.daysHours', { d: left.days, h: left.hours });
  }
  if (left.hours > 0) {
    return t('time.hoursMinutes', { h: left.hours, m: left.minutes });
  }
  return t('time.minutes', { m: Math.max(1, left.minutes) });
}
