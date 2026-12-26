import type { MaterialUnit } from '../types/api';

const inrFormatter = new Intl.NumberFormat('en-IN', {
  style: 'currency',
  currency: 'INR',
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
});

const numberFormatter = new Intl.NumberFormat('en-IN', {
  maximumFractionDigits: 3,
});

export function formatInr(value: string | number): string {
  const numeric = typeof value === 'string' ? Number(value) : value;
  if (!Number.isFinite(numeric)) return '₹0.00';
  return inrFormatter.format(numeric);
}

export function formatQuantity(value: string | number, unit: MaterialUnit): string {
  const numeric = typeof value === 'string' ? Number(value) : value;
  const formatted = Number.isFinite(numeric) ? numberFormatter.format(numeric) : String(value);
  return `${formatted} ${unit}`;
}

export function formatDateTime(iso: string): string {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return iso;
  return new Intl.DateTimeFormat('en-IN', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(date);
}
