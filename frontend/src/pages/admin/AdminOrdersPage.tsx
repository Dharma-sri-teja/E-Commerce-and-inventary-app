import { Search } from 'lucide-react';
import { useCallback, useEffect, useState } from 'react';
import { extractErrorMessage } from '../../api/client';
import { adminApi } from '../../api/services';
import { Pagination } from '../../components/Pagination';
import { useToast } from '../../context/ToastContext';
import type { Order, OrderStatus, PageResponse } from '../../types/api';
import {
  formatCurrency,
  formatDateTime,
  humanizeEnum,
  nextOrderTransitions,
  orderStatusTone,
  paymentStatusTone,
} from '../../utils/format';

export function AdminOrdersPage() {
  const { notify } = useToast();
  const [ordersPage, setOrdersPage] = useState<PageResponse<Order> | null>(null);
  const [statusFilter, setStatusFilter] = useState<OrderStatus | ''>('');
  const [query, setQuery] = useState('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<string | null>(null);

  const loadOrders = useCallback(() => {
    setLoading(true);
    adminApi
      .listOrders({
        status: statusFilter || undefined,
        q: query.trim() || undefined,
        page,
        size: 15,
      })
      .then(setOrdersPage)
      .catch((err) => notify('error', extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [statusFilter, query, page, notify]);

  useEffect(() => {
    loadOrders();
  }, [loadOrders]);

  const handleTransition = async (order: Order, nextStatus: OrderStatus) => {
    if (nextStatus === 'CANCELLED') {
      if (!window.confirm(`Cancel order ${order.orderNumber} and restore inventory?`)) return;
    }
    setBusyId(order.id);
    try {
      await adminApi.updateOrderStatus(
        order.id,
        nextStatus,
        nextStatus === 'CANCELLED' ? 'Cancelled by administrator' : undefined
      );
      notify('success', `Order ${order.orderNumber} moved to ${humanizeEnum(nextStatus)}.`);
      loadOrders();
    } catch (err) {
      notify('error', extractErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-ink">Order management</h1>
        <p className="text-sm text-slate-500">
          Progress fulfillment statuses safely. Cancelling automatically restores stock and refunds/voids payment.
        </p>
      </div>

      <div className="flex flex-wrap gap-3">
        <div className="relative flex-1 min-w-[220px]">
          <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="search"
            value={query}
            onChange={(e) => {
              setQuery(e.target.value);
              setPage(0);
            }}
            placeholder="Search order #, customer name, or email..."
            className="input-field pl-9"
          />
        </div>
        <select
          value={statusFilter}
          onChange={(e) => {
            setStatusFilter(e.target.value as OrderStatus | '');
            setPage(0);
          }}
          className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm font-medium text-slate-700"
        >
          <option value="">All statuses</option>
          {(['PENDING_PAYMENT', 'CONFIRMED', 'PROCESSING', 'SHIPPED', 'DELIVERED', 'CANCELLED'] as OrderStatus[]).map(
            (s) => (
              <option key={s} value={s}>
                {humanizeEnum(s)}
              </option>
            )
          )}
        </select>
      </div>

      <div className="card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-[11px] font-semibold uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-5 py-3">Order</th>
                <th className="px-5 py-3">Customer</th>
                <th className="px-5 py-3">Items</th>
                <th className="px-5 py-3">Total / Payment</th>
                <th className="px-5 py-3">Status</th>
                <th className="px-5 py-3 text-right">Transition</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr>
                  <td colSpan={6} className="px-5 py-8 text-center text-slate-500">
                    Loading orders...
                  </td>
                </tr>
              ) : !ordersPage || ordersPage.content.length === 0 ? (
                <tr>
                  <td colSpan={6} className="px-5 py-8 text-center text-slate-500">
                    No matching orders.
                  </td>
                </tr>
              ) : (
                ordersPage.content.map((order) => {
                  const options = nextOrderTransitions(order.status);
                  return (
                    <tr key={order.id} className="hover:bg-slate-50/70">
                      <td className="px-5 py-3">
                        <p className="font-mono text-xs font-semibold text-ink">{order.orderNumber}</p>
                        <p className="text-[11px] text-slate-500">{formatDateTime(order.createdAt)}</p>
                      </td>
                      <td className="px-5 py-3">
                        <p className="font-medium text-ink">{order.customerName}</p>
                        <p className="text-xs text-slate-500">{order.customerEmail}</p>
                      </td>
                      <td className="px-5 py-3 text-xs text-slate-600 tabular-nums">
                        {order.items.reduce((sum, i) => sum + i.quantity, 0)} unit(s)
                      </td>
                      <td className="px-5 py-3">
                        <p className="font-bold text-ink tabular-nums">
                          {formatCurrency(order.totalAmount, order.currency)}
                        </p>
                        {order.payment && (
                          <span
                            className={`mt-1 inline-block rounded border px-1.5 py-0.5 text-[10px] font-semibold ${paymentStatusTone(
                              order.payment.status
                            )}`}
                          >
                            {humanizeEnum(order.payment.status)}
                          </span>
                        )}
                      </td>
                      <td className="px-5 py-3">
                        <span className={`rounded-full border px-2.5 py-0.5 text-xs font-semibold ${orderStatusTone(order.status)}`}>
                          {humanizeEnum(order.status)}
                        </span>
                      </td>
                      <td className="px-5 py-3 text-right">
                        {options.length === 0 ? (
                          <span className="text-xs text-slate-400">Final</span>
                        ) : (
                          <div className="inline-flex flex-wrap justify-end gap-1.5">
                            {options.map((target) => (
                              <button
                                key={target}
                                type="button"
                                disabled={busyId === order.id}
                                onClick={() => handleTransition(order, target)}
                                className={`rounded-lg border px-2.5 py-1 text-xs font-semibold transition disabled:opacity-50 ${
                                  target === 'CANCELLED'
                                    ? 'border-rose-200 text-rose-700 hover:bg-rose-50'
                                    : 'border-slate-200 text-slate-700 hover:border-brand-700 hover:text-brand-800'
                                }`}
                              >
                                {humanizeEnum(target)}
                              </button>
                            ))}
                          </div>
                        )}
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>

      {ordersPage && (
        <Pagination
          page={ordersPage.page}
          totalPages={ordersPage.totalPages}
          totalElements={ordersPage.totalElements}
          onPageChange={setPage}
        />
      )}
    </div>
  );
}
