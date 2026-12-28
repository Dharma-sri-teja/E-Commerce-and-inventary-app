import { Ban, Package } from 'lucide-react';
import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { extractErrorMessage } from '../api/client';
import { orderApi } from '../api/services';
import { Modal } from '../components/Modal';
import { Pagination } from '../components/Pagination';
import { useToast } from '../context/ToastContext';
import type { Order, PageResponse } from '../types/api';
import {
  formatCurrency,
  formatDateTime,
  humanizeEnum,
  orderStatusTone,
  paymentStatusTone,
} from '../utils/format';

export function OrdersPage() {
  const { notify } = useToast();
  const [ordersPage, setOrdersPage] = useState<PageResponse<Order> | null>(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [cancelTarget, setCancelTarget] = useState<Order | null>(null);
  const [cancelReason, setCancelReason] = useState('');
  const [cancelling, setCancelling] = useState(false);

  const loadOrders = useCallback(() => {
    setLoading(true);
    orderApi
      .listMyOrders(page, 8)
      .then(setOrdersPage)
      .catch((err) => notify('error', extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [page, notify]);

  useEffect(() => {
    loadOrders();
  }, [loadOrders]);

  const confirmCancel = async () => {
    if (!cancelTarget) return;
    setCancelling(true);
    try {
      await orderApi.cancelOrder(cancelTarget.id, cancelReason || undefined);
      notify('success', `Order ${cancelTarget.orderNumber} cancelled and stock restored.`);
      setCancelTarget(null);
      setCancelReason('');
      loadOrders();
    } catch (err) {
      notify('error', extractErrorMessage(err));
    } finally {
      setCancelling(false);
    }
  };

  if (loading && !ordersPage) {
    return <div className="card h-64 animate-pulse bg-slate-100/80" />;
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-ink">Order history</h1>
        <p className="text-sm text-slate-500">Track fulfillment status or cancel orders prior to shipment.</p>
      </div>

      {!ordersPage || ordersPage.content.length === 0 ? (
        <div className="card py-16 text-center">
          <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-slate-100 text-slate-500">
            <Package className="h-6 w-6" />
          </div>
          <p className="mt-4 text-base font-semibold text-ink">No orders placed yet</p>
          <p className="mt-1 text-sm text-slate-500">Your completed orders will appear here.</p>
          <Link to="/" className="btn-primary mt-6">
            Start shopping
          </Link>
        </div>
      ) : (
        <>
          <div className="space-y-4">
            {ordersPage.content.map((order) => (
              <article key={order.id} className="card overflow-hidden">
                <div className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-100 bg-slate-50/70 px-6 py-4">
                  <div className="flex flex-wrap items-center gap-x-6 gap-y-2 text-xs">
                    <div>
                      <span className="block text-slate-500">Order</span>
                      <span className="font-mono font-semibold text-ink">{order.orderNumber}</span>
                    </div>
                    <div>
                      <span className="block text-slate-500">Placed</span>
                      <span className="font-medium text-ink">{formatDateTime(order.createdAt)}</span>
                    </div>
                    <div>
                      <span className="block text-slate-500">Total</span>
                      <span className="font-bold text-ink tabular-nums">
                        {formatCurrency(order.totalAmount, order.currency)}
                      </span>
                    </div>
                  </div>
                  <div className="flex flex-wrap items-center gap-2">
                    <span className={`rounded-full border px-2.5 py-0.5 text-xs font-semibold ${orderStatusTone(order.status)}`}>
                      {humanizeEnum(order.status)}
                    </span>
                    {order.payment && (
                      <span className={`rounded-full border px-2.5 py-0.5 text-xs font-semibold ${paymentStatusTone(order.payment.status)}`}>
                        Payment: {humanizeEnum(order.payment.status)}
                      </span>
                    )}
                    {order.cancellable && (
                      <button
                        type="button"
                        onClick={() => setCancelTarget(order)}
                        className="inline-flex items-center gap-1 rounded-lg border border-rose-200 bg-white px-2.5 py-1 text-xs font-semibold text-rose-700 hover:bg-rose-50"
                      >
                        <Ban className="h-3.5 w-3.5" />
                        Cancel
                      </button>
                    )}
                  </div>
                </div>

                <div className="grid gap-6 p-6 md:grid-cols-3">
                  <ul className="space-y-2 md:col-span-2">
                    {order.items.map((item) => (
                      <li key={item.id} className="flex items-center justify-between text-sm">
                        <span>
                          <span className="font-medium text-ink">{item.productName}</span>
                          <span className="ml-2 font-mono text-[11px] text-slate-500">{item.productSku}</span>
                          <span className="ml-2 text-xs text-slate-500">× {item.quantity}</span>
                        </span>
                        <span className="font-medium text-ink tabular-nums">
                          {formatCurrency(item.lineTotal, order.currency)}
                        </span>
                      </li>
                    ))}
                  </ul>
                  <div className="border-t border-slate-100 pt-4 text-xs text-slate-600 md:border-l md:border-t-0 md:pl-6 md:pt-0">
                    <p className="font-semibold uppercase tracking-wide text-slate-500">Shipping to</p>
                    <p className="mt-1 font-medium text-ink">{order.shippingAddress.recipient}</p>
                    <p>{order.shippingAddress.line1}</p>
                    {order.shippingAddress.line2 && <p>{order.shippingAddress.line2}</p>}
                    <p>
                      {order.shippingAddress.city}
                      {order.shippingAddress.state ? `, ${order.shippingAddress.state}` : ''}{' '}
                      {order.shippingAddress.postalCode}, {order.shippingAddress.country}
                    </p>
                    {order.cancelledReason && (
                      <p className="mt-3 rounded bg-rose-50 px-2.5 py-1.5 text-rose-800">
                        Cancelled: {order.cancelledReason}
                      </p>
                    )}
                  </div>
                </div>
              </article>
            ))}
          </div>

          <Pagination
            page={ordersPage.page}
            totalPages={ordersPage.totalPages}
            totalElements={ordersPage.totalElements}
            onPageChange={setPage}
          />
        </>
      )}

      <Modal
        open={Boolean(cancelTarget)}
        onClose={() => setCancelTarget(null)}
        title={`Cancel order ${cancelTarget?.orderNumber || ''}`}
        subtitle="Reserved stock will be restored automatically to inventory."
      >
        <div className="space-y-4">
          <div>
            <label className="label-text">Reason (optional)</label>
            <textarea
              rows={3}
              className="input-field"
              placeholder="Tell us why you are cancelling..."
              value={cancelReason}
              onChange={(e) => setCancelReason(e.target.value)}
            />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setCancelTarget(null)} className="btn-secondary">
              Keep order
            </button>
            <button type="button" disabled={cancelling} onClick={confirmCancel} className="btn-danger">
              {cancelling ? 'Cancelling...' : 'Confirm cancellation'}
            </button>
          </div>
        </div>
      </Modal>
    </div>
  );
}
