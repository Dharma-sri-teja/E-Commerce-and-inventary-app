import type { OrderStatus, PaymentMethod, PaymentStatus } from '../types/api';

export function formatCurrency(amount: number, currency = 'USD'): string {
  return new Intl.NumberFormat('en-US', {
    style: 'currency',
    currency,
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(amount ?? 0);
}

export function formatDateTime(iso: string): string {
  return new Intl.DateTimeFormat('en-US', {
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(iso));
}

export function formatShortDate(isoOrDate: string): string {
  const date = isoOrDate.length === 10 ? new Date(`${isoOrDate}T00:00:00Z`) : new Date(isoOrDate);
  return new Intl.DateTimeFormat('en-US', {
    month: 'short',
    day: 'numeric',
    timeZone: isoOrDate.length === 10 ? 'UTC' : undefined,
  }).format(date);
}

export function humanizeEnum(value: string): string {
  return value
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ');
}

export function orderStatusTone(status: OrderStatus): string {
  switch (status) {
    case 'CONFIRMED':
      return 'bg-teal-50 text-teal-800 border-teal-200';
    case 'PROCESSING':
      return 'bg-sky-50 text-sky-800 border-sky-200';
    case 'SHIPPED':
      return 'bg-indigo-50 text-indigo-800 border-indigo-200';
    case 'DELIVERED':
      return 'bg-emerald-50 text-emerald-800 border-emerald-200';
    case 'PENDING_PAYMENT':
      return 'bg-amber-50 text-amber-800 border-amber-200';
    case 'CANCELLED':
      return 'bg-rose-50 text-rose-800 border-rose-200';
  }
}

export function paymentStatusTone(status: PaymentStatus): string {
  switch (status) {
    case 'CAPTURED':
      return 'bg-emerald-50 text-emerald-800 border-emerald-200';
    case 'AUTHORIZED':
    case 'PENDING':
      return 'bg-amber-50 text-amber-800 border-amber-200';
    case 'REFUNDED':
    case 'VOIDED':
      return 'bg-slate-100 text-slate-700 border-slate-200';
    case 'FAILED':
      return 'bg-rose-50 text-rose-800 border-rose-200';
  }
}

export function paymentMethodLabel(method: PaymentMethod): string {
  switch (method) {
    case 'SIMULATED_CARD':
      return 'Demo Card (Simulated)';
    case 'CARD':
      return 'Credit / Debit Card';
    case 'WALLET':
      return 'Digital Wallet';
    case 'BANK_TRANSFER':
      return 'Bank Transfer';
  }
}

export function nextOrderTransitions(status: OrderStatus): OrderStatus[] {
  switch (status) {
    case 'PENDING_PAYMENT':
      return ['CONFIRMED', 'CANCELLED'];
    case 'CONFIRMED':
      return ['PROCESSING', 'SHIPPED', 'CANCELLED'];
    case 'PROCESSING':
      return ['SHIPPED', 'CANCELLED'];
    case 'SHIPPED':
      return ['DELIVERED'];
    case 'DELIVERED':
    case 'CANCELLED':
      return [];
  }
}
