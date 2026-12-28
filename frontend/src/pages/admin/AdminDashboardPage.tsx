import { AlertTriangle, ArrowRight, DollarSign, Package, ShoppingCart, Users } from 'lucide-react';
import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { extractErrorMessage } from '../../api/client';
import { adminApi } from '../../api/services';
import { useToast } from '../../context/ToastContext';
import type { DashboardAnalytics } from '../../types/api';
import { formatCurrency, formatDateTime, formatShortDate, humanizeEnum, orderStatusTone } from '../../utils/format';

export function AdminDashboardPage() {
  const { notify } = useToast();
  const [days, setDays] = useState(14);
  const [data, setData] = useState<DashboardAnalytics | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    setLoading(true);
    adminApi
      .getAnalytics(days)
      .then(setData)
      .catch((err) => notify('error', extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [days, notify]);

  if (loading && !data) {
    return (
      <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
        {Array.from({ length: 4 }).map((_, i) => (
          <div key={i} className="card h-28 animate-pulse bg-slate-100/80" />
        ))}
      </div>
    );
  }

  if (!data) return null;

  const maxRevenue = Math.max(100, ...data.revenueTrend.map((p) => p.revenue));
  const maxStatusCount = Math.max(1, ...data.ordersByStatus.map((s) => s.count));

  const chartWidth = 640;
  const chartHeight = 200;
  const padX = 28;
  const padY = 20;
  const stepX = data.revenueTrend.length > 1 ? (chartWidth - padX * 2) / (data.revenueTrend.length - 1) : 0;

  const linePoints = data.revenueTrend
    .map((pt, idx) => {
      const x = padX + idx * stepX;
      const y = chartHeight - padY - (pt.revenue / maxRevenue) * (chartHeight - padY * 2);
      return `${x.toFixed(1)},${y.toFixed(1)}`;
    })
    .join(' ');

  const areaPoints = `${padX},${chartHeight - padY} ${linePoints} ${
    padX + (data.revenueTrend.length - 1) * stepX
  },${chartHeight - padY}`;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-ink">Analytics dashboard</h1>
          <p className="text-sm text-slate-500">Live revenue, order throughput, and warehouse stock alerts.</p>
        </div>
        <div className="inline-flex rounded-lg border border-slate-200 bg-white p-1 text-xs font-semibold">
          {[7, 14, 30].map((windowDays) => (
            <button
              key={windowDays}
              type="button"
              onClick={() => setDays(windowDays)}
              className={`rounded-md px-3 py-1.5 transition ${
                days === windowDays ? 'bg-ink text-white' : 'text-slate-600 hover:text-ink'
              }`}
            >
              {windowDays}d
            </button>
          ))}
        </div>
      </div>

      {/* KPI Strip */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="card p-5">
          <div className="flex items-center justify-between text-slate-500">
            <span className="text-xs font-semibold uppercase tracking-wide">Gross Revenue</span>
            <DollarSign className="h-4 w-4 text-brand-700" />
          </div>
          <p className="mt-2 text-2xl font-bold text-ink tabular-nums">{formatCurrency(data.totalRevenue)}</p>
          <p className="mt-1 text-xs text-slate-500 tabular-nums">
            Avg order: {formatCurrency(data.averageOrderValue)}
          </p>
        </div>

        <div className="card p-5">
          <div className="flex items-center justify-between text-slate-500">
            <span className="text-xs font-semibold uppercase tracking-wide">Active Orders</span>
            <ShoppingCart className="h-4 w-4 text-brand-700" />
          </div>
          <p className="mt-2 text-2xl font-bold text-ink tabular-nums">{data.totalActiveOrders}</p>
          <p className="mt-1 text-xs text-slate-500 tabular-nums">{data.totalCancelledOrders} cancelled</p>
        </div>

        <div className="card p-5">
          <div className="flex items-center justify-between text-slate-500">
            <span className="text-xs font-semibold uppercase tracking-wide">Customers</span>
            <Users className="h-4 w-4 text-brand-700" />
          </div>
          <p className="mt-2 text-2xl font-bold text-ink tabular-nums">{data.totalCustomers}</p>
          <p className="mt-1 text-xs text-slate-500 tabular-nums">{data.activeProducts} active products</p>
        </div>

        <div className="card p-5">
          <div className="flex items-center justify-between text-slate-500">
            <span className="text-xs font-semibold uppercase tracking-wide">Stock Alerts</span>
            <AlertTriangle className="h-4 w-4 text-amber-600" />
          </div>
          <p className="mt-2 text-2xl font-bold text-ink tabular-nums">
            {data.lowStockProducts + data.outOfStockProducts}
          </p>
          <p className="mt-1 text-xs text-slate-500 tabular-nums">
            {data.lowStockProducts} low · {data.outOfStockProducts} out of stock
          </p>
        </div>
      </div>

      {/* Charts Row */}
      <div className="grid gap-6 lg:grid-cols-3">
        <section className="card p-6 lg:col-span-2">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-base font-bold text-ink">Revenue trend</h2>
              <p className="text-xs text-slate-500">Daily non-cancelled order revenue (UTC)</p>
            </div>
            <span className="font-mono text-xs text-slate-500">Last {days} days</span>
          </div>

          <div className="mt-4 overflow-x-auto">
            <svg viewBox={`0 0 ${chartWidth} ${chartHeight + 24}`} className="w-full min-w-[440px]">
              {[0, 0.5, 1].map((frac) => {
                const y = chartHeight - padY - frac * (chartHeight - padY * 2);
                return (
                  <g key={frac}>
                    <line
                      x1={padX}
                      x2={chartWidth - padX}
                      y1={y}
                      y2={y}
                      stroke="#E2E8F0"
                      strokeDasharray={frac === 0 ? undefined : '4 4'}
                    />
                  </g>
                );
              })}
              <polygon points={areaPoints} fill="#0F766E" fillOpacity="0.12" />
              <polyline fill="none" stroke="#0F766E" strokeWidth="2.5" strokeLinejoin="round" points={linePoints} />
              {data.revenueTrend.map((pt, idx) => {
                const x = padX + idx * stepX;
                const y = chartHeight - padY - (pt.revenue / maxRevenue) * (chartHeight - padY * 2);
                const showLabel =
                  idx === 0 || idx === data.revenueTrend.length - 1 || idx % Math.ceil(data.revenueTrend.length / 5) === 0;
                return (
                  <g key={pt.date}>
                    <circle cx={x} cy={y} r={pt.revenue > 0 ? 3.5 : 2} fill="#0F766E" />
                    {showLabel && (
                      <text x={x} y={chartHeight + 12} textAnchor="middle" className="fill-slate-400 text-[10px]">
                        {formatShortDate(pt.date)}
                      </text>
                    )}
                  </g>
                );
              })}
            </svg>
          </div>
        </section>

        <section className="card p-6">
          <h2 className="text-base font-bold text-ink">Orders by status</h2>
          <p className="text-xs text-slate-500">Current fulfillment pipeline distribution</p>
          <div className="mt-5 space-y-3.5">
            {data.ordersByStatus.map((item) => {
              const pct = Math.max(2, (item.count / maxStatusCount) * 100);
              return (
                <div key={item.status}>
                  <div className="flex justify-between text-xs">
                    <span className="font-medium text-slate-700">{humanizeEnum(item.status)}</span>
                    <span className="font-bold text-ink tabular-nums">{item.count}</span>
                  </div>
                  <div className="mt-1 h-2 overflow-hidden rounded-full bg-slate-100">
                    <div
                      className={`h-full rounded-full ${
                        item.status === 'CANCELLED' ? 'bg-rose-500' : 'bg-brand-700'
                      }`}
                      style={{ width: `${item.count === 0 ? 0 : pct}%` }}
                    />
                  </div>
                </div>
              );
            })}
          </div>
        </section>
      </div>

      {/* Bottom Panels */}
      <div className="grid gap-6 lg:grid-cols-2">
        <section className="card p-6">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold text-ink">Low-stock alerts</h2>
            <Link to="/admin/inventory" className="inline-flex items-center gap-1 text-xs font-semibold text-brand-700 hover:underline">
              Open inventory <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>

          {data.lowStockAlerts.length === 0 ? (
            <p className="mt-6 text-sm text-slate-500">All active products are comfortably above reorder thresholds.</p>
          ) : (
            <div className="mt-4 divide-y divide-slate-100">
              {data.lowStockAlerts.map((item) => (
                <div key={item.productId} className="flex items-center justify-between gap-3 py-3 text-sm">
                  <div className="min-w-0">
                    <p className="truncate font-semibold text-ink">{item.productName}</p>
                    <p className="font-mono text-[11px] text-slate-500">
                      {item.sku} · Bin {item.warehouseLocation || '—'}
                    </p>
                  </div>
                  <span
                    className={`shrink-0 rounded-full border px-2.5 py-0.5 text-xs font-semibold tabular-nums ${
                      item.availableQuantity === 0
                        ? 'border-rose-200 bg-rose-50 text-rose-800'
                        : 'border-amber-200 bg-amber-50 text-amber-800'
                    }`}
                  >
                    {item.availableQuantity} / {item.reorderThreshold} min
                  </span>
                </div>
              ))}
            </div>
          )}
        </section>

        <section className="card p-6">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold text-ink">Top products</h2>
            <Package className="h-4 w-4 text-slate-400" />
          </div>

          {data.topProducts.length === 0 ? (
            <p className="mt-6 text-sm text-slate-500">Place your first order to populate product velocity.</p>
          ) : (
            <div className="mt-4 divide-y divide-slate-100">
              {data.topProducts.map((prod) => (
                <div key={prod.productId} className="flex items-center justify-between gap-3 py-3 text-sm">
                  <div className="min-w-0">
                    <p className="truncate font-semibold text-ink">{prod.productName}</p>
                    <p className="font-mono text-[11px] text-slate-500">
                      {prod.sku} · {prod.unitsSold} units sold
                    </p>
                  </div>
                  <span className="shrink-0 font-bold text-ink tabular-nums">{formatCurrency(prod.revenue)}</span>
                </div>
              ))}
            </div>
          )}
        </section>
      </div>

      {/* Recent Orders */}
      <section className="card overflow-hidden">
        <div className="flex items-center justify-between border-b border-slate-100 px-6 py-4">
          <h2 className="text-base font-bold text-ink">Recent orders</h2>
          <Link to="/admin/orders" className="inline-flex items-center gap-1 text-xs font-semibold text-brand-700 hover:underline">
            Manage orders <ArrowRight className="h-3.5 w-3.5" />
          </Link>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-[11px] font-semibold uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-6 py-3">Order #</th>
                <th className="px-6 py-3">Customer</th>
                <th className="px-6 py-3">Status</th>
                <th className="px-6 py-3">Total</th>
                <th className="px-6 py-3">Placed</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data.recentOrders.length === 0 ? (
                <tr>
                  <td colSpan={5} className="px-6 py-8 text-center text-slate-500">
                    No orders yet.
                  </td>
                </tr>
              ) : (
                data.recentOrders.map((order) => (
                  <tr key={order.orderId} className="hover:bg-slate-50/70">
                    <td className="px-6 py-3 font-mono text-xs font-semibold text-ink">{order.orderNumber}</td>
                    <td className="px-6 py-3">
                      <p className="font-medium text-ink">{order.customerName}</p>
                      <p className="text-xs text-slate-500">{order.customerEmail}</p>
                    </td>
                    <td className="px-6 py-3">
                      <span className={`rounded-full border px-2.5 py-0.5 text-xs font-semibold ${orderStatusTone(order.status)}`}>
                        {humanizeEnum(order.status)}
                      </span>
                    </td>
                    <td className="px-6 py-3 font-semibold text-ink tabular-nums">
                      {formatCurrency(order.totalAmount)}
                    </td>
                    <td className="px-6 py-3 text-xs text-slate-500">{formatDateTime(order.createdAt)}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}
