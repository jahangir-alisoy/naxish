import i18n from './i18n';
import type { Money } from './api/types';

const TIME_ZONE = 'Asia/Baku';

const AZ_MONTHS = ['yanvar', 'fevral', 'mart', 'aprel', 'may', 'iyun', 'iyul', 'avqust', 'sentyabr', 'oktyabr', 'noyabr', 'dekabr'];

function locale(): string {
  return i18n.language === 'en' ? 'en-GB' : 'az-AZ';
}

function isAz(): boolean {
  return i18n.language !== 'en';
}

function bakuParts(date: Date): { year: string; month: number; day: number; time: string } {
  const parts: Partial<Record<Intl.DateTimeFormatPartTypes, string>> = {};
  for (const part of new Intl.DateTimeFormat('en-GB', {
    year: 'numeric',
    month: 'numeric',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
    hourCycle: 'h23',
    timeZone: TIME_ZONE,
  }).formatToParts(date)) {
    parts[part.type] = part.value;
  }
  return { year: parts.year ?? '', month: Number(parts.month), day: Number(parts.day), time: `${parts.hour}:${parts.minute}` };
}

export function formatMoney(money: Money | string | number | undefined | null): string {
  if (money === undefined || money === null) {
    return '';
  }
  const amount = typeof money === 'object' ? Number(money.amount) : Number(money);
  return new Intl.NumberFormat(locale(), {
    style: 'currency',
    currency: 'AZN',
    currencyDisplay: 'narrowSymbol',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(amount);
}

export function formatNumber(value: number): string {
  return new Intl.NumberFormat(locale()).format(value);
}

export function formatDate(value: string | undefined | null): string {
  if (!value) {
    return '';
  }
  const date = new Date(value);
  if (isAz()) {
    const parts = bakuParts(date);
    return `${parts.day} ${AZ_MONTHS[parts.month - 1]} ${parts.year}`;
  }
  return new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'long', year: 'numeric', timeZone: TIME_ZONE }).format(date);
}

export function formatDateTime(value: string | undefined | null): string {
  if (!value) {
    return '';
  }
  const date = new Date(value);
  if (isAz()) {
    const parts = bakuParts(date);
    return `${parts.day} ${AZ_MONTHS[parts.month - 1]}, ${parts.time}`;
  }
  return new Intl.DateTimeFormat('en-GB', {
    weekday: 'short',
    day: 'numeric',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit',
    timeZone: TIME_ZONE,
  }).format(date);
}

export function formatPercent(value: string | number): string {
  const number = Number(value);
  return Number.isInteger(number) ? String(number) : number.toFixed(1).replace(/\.0$/, '');
}

export function formatMonth(season: string): string {
  const [year, month] = season.split('-').map(Number);
  if (!year || !month) {
    return season;
  }
  if (isAz()) {
    const name = AZ_MONTHS[month - 1];
    return `${name.charAt(0).toUpperCase()}${name.slice(1)} ${year}`;
  }
  return new Intl.DateTimeFormat('en-GB', { month: 'long', year: 'numeric', timeZone: 'UTC' }).format(new Date(Date.UTC(year, month - 1, 1)));
}

export function relativeTime(value: string): string {
  const minutes = Math.max(0, Math.floor((Date.now() - new Date(value).getTime()) / 60000));
  if (minutes < 1) {
    return i18n.t('time.now');
  }
  if (minutes < 60) {
    return i18n.t('time.minutesAgo', { count: minutes });
  }
  const hours = Math.floor(minutes / 60);
  if (hours < 24) {
    return i18n.t('time.hoursAgo', { count: hours });
  }
  const days = Math.floor(hours / 24);
  if (days < 7) {
    return i18n.t('time.daysAgo', { count: days });
  }
  const parts = bakuParts(new Date(value));
  if (isAz()) {
    return `${parts.day} ${AZ_MONTHS[parts.month - 1]}`;
  }
  return new Intl.DateTimeFormat('en-GB', { day: 'numeric', month: 'short', timeZone: TIME_ZONE }).format(new Date(value));
}
