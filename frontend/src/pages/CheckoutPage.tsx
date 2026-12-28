import { CheckCircle2, CreditCard, ShieldCheck } from 'lucide-react';
import { useRef, useState, type FormEvent } from 'react';
import { Link } from 'react-router-dom';
import { extractErrorMessage, extractFieldErrors } from '../api/client';
import { orderApi } from '../api/services';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { useToast } from '../context/ToastContext';
import type { Order, PaymentMethod } from '../types/api';
import { formatCurrency, paymentMethodLabel } from '../utils/format';

function createIdempotencyKey(): string {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) {
    return `chk-${crypto.randomUUID()}`;
  }
  return `chk-${Date.now()}-${Math.random().toString(36).slice(2, 12)}`;
}

export function CheckoutPage() {
  const { user } = useAuth();
  const { cart, refreshCart } = useCart();
  const { notify } = useToast();

  // Stable key for this checkout attempt so retries never create duplicate orders.
  const idempotencyKeyRef = useRef<string>(createIdempotencyKey());

  const [recipient, setRecipient] = useState(user?.fullName || '');
  const [line1, setLine1] = useState('');
  const [line2, setLine2] = useState('');
  const [city, setCity] = useState('');
  const [stateRegion, setStateRegion] = useState('');
  const [postalCode, setPostalCode] = useState('');
  const [country, setCountry] = useState('US');
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('SIMULATED_CARD');
  const [cardLast4, setCardLast4] = useState('4242');
  const [notes, setNotes] = useState('');

  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [placedOrder, setPlacedOrder] = useState<{ order: Order; replayed: boolean } | null>(null);

  if (placedOrder) {
    const { order, replayed } = placedOrder;
    return (
      <div className="card mx-auto max-w-2xl p-8 text-center">
        <div className="mx-auto flex h-14 w-14 items-center justify-center rounded-full bg-emerald-50 text-emerald-700">
          <CheckCircle2 className="h-7 w-7" />
        </div>
        <h1 className="mt-4 text-2xl font-bold text-ink">
          {replayed ? 'Order retrieved safely' : 'Order confirmed'}
        </h1>
        <p className="mt-1 text-sm text-slate-600">
          Order number <span className="font-mono font-semibold text-ink">{order.orderNumber}</span>
          {replayed && ' (idempotent replay prevented duplicate billing)'}
        </p>

        <div className="mt-6 rounded-xl border border-slate-200 bg-slate-50 p-5 text-left text-sm">
          <div className="flex justify-between">
            <span className="text-slate-500">Order status</span>
            <span className="font-semibold text-ink">{order.status}</span>
          </div>
          <div className="mt-2 flex justify-between">
            <span className="text-slate-500">Payment</span>
            <span className="font-semibold text-ink">
              {order.payment?.status} · <span className="font-mono text-xs">{order.payment?.paymentReference}</span>
            </span>
          </div>
          <div className="mt-2 flex justify-between border-t border-slate-200 pt-2">
            <span className="font-semibold text-ink">Total charged</span>
            <span className="font-bold text-ink tabular-nums">
              {formatCurrency(order.totalAmount, order.currency)}
            </span>
          </div>
        </div>

        <div className="mt-7 flex flex-wrap justify-center gap-3">
          <Link to="/orders" className="btn-primary">
            View order history
          </Link>
          <Link to="/" className="btn-secondary">
            Continue shopping
          </Link>
        </div>
      </div>
    );
  }

  if (!cart || cart.items.length === 0) {
    return (
      <div className="card mx-auto max-w-lg py-14 text-center">
        <h1 className="text-xl font-bold text-ink">Nothing to check out</h1>
        <p className="mt-1 text-sm text-slate-500">Add items to your cart before starting checkout.</p>
        <Link to="/" className="btn-primary mt-6">
          Browse catalog
        </Link>
      </div>
    );
  }

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    setFieldErrors({});
    try {
      const result = await orderApi.placeOrder(idempotencyKeyRef.current, {
        shippingAddress: {
          recipient,
          line1,
          line2: line2 || undefined,
          city,
          state: stateRegion || undefined,
          postalCode,
          country: country.toUpperCase(),
        },
        paymentMethod,
        cardLast4: paymentMethod === 'SIMULATED_CARD' || paymentMethod === 'CARD' ? cardLast4 : undefined,
        notes: notes || undefined,
      });
      setPlacedOrder(result);
      await refreshCart();
      notify('success', `Order ${result.order.orderNumber} placed.`);
    } catch (err) {
      setError(extractErrorMessage(err));
      setFieldErrors(extractFieldErrors(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-ink">Checkout</h1>
        <p className="mt-1 flex items-center gap-1.5 text-xs text-slate-500">
          <ShieldCheck className="h-3.5 w-3.5 text-brand-700" />
          Idempotency key: <span className="font-mono">{idempotencyKeyRef.current}</span>
        </p>
      </div>

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} className="grid gap-6 lg:grid-cols-3">
        <div className="space-y-6 lg:col-span-2">
          <section className="card p-6">
            <h2 className="text-base font-bold text-ink">Shipping address</h2>
            <div className="mt-4 grid gap-4 sm:grid-cols-2">
              <div className="sm:col-span-2">
                <label className="label-text">Recipient name</label>
                <input
                  required
                  className="input-field"
                  value={recipient}
                  onChange={(e) => setRecipient(e.target.value)}
                />
                {fieldErrors['shippingAddress.recipient'] && (
                  <p className="mt-1 text-xs text-rose-600">{fieldErrors['shippingAddress.recipient']}</p>
                )}
              </div>
              <div className="sm:col-span-2">
                <label className="label-text">Address line 1</label>
                <input
                  required
                  className="input-field"
                  placeholder="742 Harbor View Drive"
                  value={line1}
                  onChange={(e) => setLine1(e.target.value)}
                />
              </div>
              <div className="sm:col-span-2">
                <label className="label-text">Address line 2 (optional)</label>
                <input
                  className="input-field"
                  placeholder="Suite or apartment"
                  value={line2}
                  onChange={(e) => setLine2(e.target.value)}
                />
              </div>
              <div>
                <label className="label-text">City</label>
                <input required className="input-field" value={city} onChange={(e) => setCity(e.target.value)} />
              </div>
              <div>
                <label className="label-text">State / Region</label>
                <input className="input-field" value={stateRegion} onChange={(e) => setStateRegion(e.target.value)} />
              </div>
              <div>
                <label className="label-text">Postal code</label>
                <input
                  required
                  className="input-field"
                  value={postalCode}
                  onChange={(e) => setPostalCode(e.target.value)}
                />
              </div>
              <div>
                <label className="label-text">Country (2-letter ISO)</label>
                <input
                  required
                  maxLength={2}
                  className="input-field uppercase"
                  value={country}
                  onChange={(e) => setCountry(e.target.value)}
                />
              </div>
            </div>
          </section>

          <section className="card p-6">
            <h2 className="flex items-center gap-2 text-base font-bold text-ink">
              <CreditCard className="h-4 w-4 text-brand-700" />
              Payment method
            </h2>
            <p className="mt-1 text-xs text-slate-500">
              Payments are simulated locally by the backend payment adapter. Do not enter real card numbers.
            </p>
            <div className="mt-4 grid gap-3 sm:grid-cols-2">
              {(['SIMULATED_CARD', 'CARD', 'WALLET', 'BANK_TRANSFER'] as PaymentMethod[]).map((method) => (
                <label
                  key={method}
                  className={`flex cursor-pointer items-center gap-3 rounded-xl border p-3.5 text-sm font-medium transition ${
                    paymentMethod === method
                      ? 'border-brand-700 bg-brand-50/70 text-brand-900'
                      : 'border-slate-200 bg-white text-slate-700 hover:border-slate-300'
                  }`}
                >
                  <input
                    type="radio"
                    name="paymentMethod"
                    checked={paymentMethod === method}
                    onChange={() => setPaymentMethod(method)}
                    className="text-brand-700 focus:ring-brand-600"
                  />
                  {paymentMethodLabel(method)}
                </label>
              ))}
            </div>

            {(paymentMethod === 'SIMULATED_CARD' || paymentMethod === 'CARD') && (
              <div className="mt-4 max-w-xs">
                <label className="label-text">Demo card last 4 digits</label>
                <input
                  maxLength={4}
                  pattern="[0-9]{4}"
                  className="input-field font-mono"
                  value={cardLast4}
                  onChange={(e) => setCardLast4(e.target.value.replace(/\D/g, '').slice(0, 4))}
                />
              </div>
            )}

            <div className="mt-4">
              <label className="label-text">Order notes (optional)</label>
              <textarea
                rows={2}
                maxLength={500}
                className="input-field"
                placeholder="Delivery instructions..."
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
              />
            </div>
          </section>
        </div>

        <aside className="card h-fit p-6">
          <h2 className="text-base font-bold text-ink">Items ({cart.totalItems})</h2>
          <ul className="mt-4 divide-y divide-slate-100 text-sm">
            {cart.items.map((item) => (
              <li key={item.id} className="flex justify-between gap-3 py-2.5">
                <span className="min-w-0 flex-1 text-slate-700">
                  <span className="font-medium text-ink">{item.productName}</span>
                  <span className="ml-1.5 text-xs text-slate-500">× {item.quantity}</span>
                </span>
                <span className="shrink-0 font-medium text-ink tabular-nums">
                  {formatCurrency(item.lineTotal, cart.currency)}
                </span>
              </li>
            ))}
          </ul>

          <dl className="mt-4 space-y-2 border-t border-slate-200 pt-4 text-sm">
            <div className="flex justify-between text-slate-600">
              <dt>Subtotal</dt>
              <dd className="tabular-nums">{formatCurrency(cart.estimatedSubtotal, cart.currency)}</dd>
            </div>
            <div className="flex justify-between text-slate-600">
              <dt>Tax</dt>
              <dd className="tabular-nums">{formatCurrency(cart.estimatedTax, cart.currency)}</dd>
            </div>
            <div className="flex justify-between text-slate-600">
              <dt>Shipping</dt>
              <dd className="tabular-nums">
                {cart.estimatedShipping === 0 ? 'Free' : formatCurrency(cart.estimatedShipping, cart.currency)}
              </dd>
            </div>
            <div className="flex justify-between border-t border-slate-200 pt-3 text-base font-bold text-ink">
              <dt>Total</dt>
              <dd className="tabular-nums">{formatCurrency(cart.estimatedTotal, cart.currency)}</dd>
            </div>
          </dl>

          <button type="submit" disabled={submitting || cart.hasStockIssues} className="btn-primary mt-6 w-full py-3">
            {submitting ? 'Placing order...' : `Place order · ${formatCurrency(cart.estimatedTotal, cart.currency)}`}
          </button>
        </aside>
      </form>
    </div>
  );
}
