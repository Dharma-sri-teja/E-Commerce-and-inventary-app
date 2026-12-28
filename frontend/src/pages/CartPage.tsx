import { AlertTriangle, ArrowRight, Minus, Plus, ShoppingBag, Trash2 } from 'lucide-react';
import { useState } from 'react';
import { Link } from 'react-router-dom';
import { extractErrorMessage } from '../api/client';
import { ProductArtwork } from '../components/ProductArtwork';
import { useCart } from '../context/CartContext';
import { useToast } from '../context/ToastContext';
import { formatCurrency } from '../utils/format';

export function CartPage() {
  const { cart, loading, updateQuantity, removeItem, clearCart } = useCart();
  const { notify } = useToast();
  const [busyId, setBusyId] = useState<string | null>(null);

  const handleQty = async (productId: string, nextQty: number) => {
    setBusyId(productId);
    try {
      await updateQuantity(productId, nextQty);
    } catch (err) {
      notify('error', extractErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  };

  const handleRemove = async (productId: string) => {
    setBusyId(productId);
    try {
      await removeItem(productId);
      notify('info', 'Item removed from cart.');
    } catch (err) {
      notify('error', extractErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  };

  if (loading && !cart) {
    return <div className="card h-64 animate-pulse bg-slate-100/80" />;
  }

  if (!cart || cart.items.length === 0) {
    return (
      <div className="card mx-auto max-w-xl py-16 text-center">
        <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-brand-50 text-brand-700">
          <ShoppingBag className="h-6 w-6" />
        </div>
        <h1 className="mt-4 text-xl font-bold text-ink">Your cart is empty</h1>
        <p className="mt-1 text-sm text-slate-500">Explore our catalog to add desk, studio, and carry essentials.</p>
        <Link to="/" className="btn-primary mt-6">
          Browse catalog
        </Link>
      </div>
    );
  }

  const remainingForFreeShipping = Math.max(0, cart.freeShippingThreshold - cart.estimatedSubtotal);
  const progressPct = Math.min(100, (cart.estimatedSubtotal / cart.freeShippingThreshold) * 100);

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-ink">Shopping cart</h1>
          <p className="text-sm text-slate-500 tabular-nums">{cart.totalItems} item(s) ready for checkout</p>
        </div>
        <button
          type="button"
          onClick={() => clearCart().catch((err) => notify('error', extractErrorMessage(err)))}
          className="text-xs font-semibold text-rose-700 hover:underline"
        >
          Clear cart
        </button>
      </div>

      {cart.hasStockIssues && (
        <div className="flex items-start gap-3 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-900">
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-amber-700" />
          <span>
            One or more items have limited stock or are no longer available. Adjust quantities before checkout.
          </span>
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="space-y-3 lg:col-span-2">
          {cart.items.map((item) => (
            <div key={item.id} className="card flex flex-col gap-4 p-4 sm:flex-row sm:items-center">
              <Link to={`/products/${item.productSlug}`} className="h-24 w-28 shrink-0 overflow-hidden rounded-lg">
                <ProductArtwork
                  categorySlug={item.categorySlug}
                  sku={item.sku}
                  name={item.productName}
                  imageUrl={item.imageUrl}
                />
              </Link>

              <div className="min-w-0 flex-1">
                <Link
                  to={`/products/${item.productSlug}`}
                  className="text-sm font-semibold text-ink hover:text-brand-700"
                >
                  {item.productName}
                </Link>
                <p className="mt-0.5 font-mono text-[11px] text-slate-500">{item.sku}</p>
                <div className="mt-1.5 flex flex-wrap items-center gap-2 text-xs">
                  <span className="font-semibold text-slate-800 tabular-nums">
                    {formatCurrency(item.unitPrice, cart.currency)}
                  </span>
                  {item.priceChanged && (
                    <span className="rounded bg-amber-50 px-2 py-0.5 font-medium text-amber-800">
                      Price updated from {formatCurrency(item.unitPriceSnapshot, cart.currency)}
                    </span>
                  )}
                  {item.stockInsufficient ? (
                    <span className="rounded bg-rose-50 px-2 py-0.5 font-medium text-rose-800">
                      Only {item.availableQuantity} available
                    </span>
                  ) : (
                    <span className="text-slate-500 tabular-nums">{item.availableQuantity} in stock</span>
                  )}
                </div>
              </div>

              <div className="flex items-center justify-between gap-4 sm:flex-col sm:items-end">
                <span className="text-sm font-bold text-ink tabular-nums">
                  {formatCurrency(item.lineTotal, cart.currency)}
                </span>
                <div className="flex items-center gap-2">
                  <div className="inline-flex items-center rounded-lg border border-slate-200 bg-slate-50">
                    <button
                      type="button"
                      disabled={item.quantity <= 1 || busyId === item.productId}
                      onClick={() => handleQty(item.productId, item.quantity - 1)}
                      className="p-1.5 text-slate-600 hover:text-ink disabled:opacity-40"
                    >
                      <Minus className="h-3.5 w-3.5" />
                    </button>
                    <span className="w-8 text-center text-xs font-semibold tabular-nums">{item.quantity}</span>
                    <button
                      type="button"
                      disabled={item.quantity >= item.availableQuantity || busyId === item.productId}
                      onClick={() => handleQty(item.productId, item.quantity + 1)}
                      className="p-1.5 text-slate-600 hover:text-ink disabled:opacity-40"
                    >
                      <Plus className="h-3.5 w-3.5" />
                    </button>
                  </div>
                  <button
                    type="button"
                    disabled={busyId === item.productId}
                    onClick={() => handleRemove(item.productId)}
                    className="rounded-lg p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-700"
                    aria-label="Remove item"
                  >
                    <Trash2 className="h-4 w-4" />
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>

        <aside className="card h-fit p-6">
          <h2 className="text-base font-bold text-ink">Order summary</h2>

          <div className="mt-4 rounded-lg bg-slate-50 p-3">
            <p className="text-xs font-medium text-slate-700">
              {remainingForFreeShipping > 0
                ? `Add ${formatCurrency(remainingForFreeShipping, cart.currency)} more for free shipping.`
                : 'You unlocked free standard shipping.'}
            </p>
            <div className="mt-2 h-1.5 w-full overflow-hidden rounded-full bg-slate-200">
              <div
                className="h-full rounded-full bg-brand-700 transition-all"
                style={{ width: `${progressPct}%` }}
              />
            </div>
          </div>

          <dl className="mt-5 space-y-2.5 text-sm">
            <div className="flex justify-between text-slate-600">
              <dt>Subtotal</dt>
              <dd className="font-medium text-ink tabular-nums">
                {formatCurrency(cart.estimatedSubtotal, cart.currency)}
              </dd>
            </div>
            <div className="flex justify-between text-slate-600">
              <dt>Estimated tax (8%)</dt>
              <dd className="font-medium text-ink tabular-nums">
                {formatCurrency(cart.estimatedTax, cart.currency)}
              </dd>
            </div>
            <div className="flex justify-between text-slate-600">
              <dt>Shipping</dt>
              <dd className="font-medium text-ink tabular-nums">
                {cart.estimatedShipping === 0 ? 'Free' : formatCurrency(cart.estimatedShipping, cart.currency)}
              </dd>
            </div>
            <div className="flex justify-between border-t border-slate-200 pt-3 text-base font-bold text-ink">
              <dt>Total</dt>
              <dd className="tabular-nums">{formatCurrency(cart.estimatedTotal, cart.currency)}</dd>
            </div>
          </dl>

          <Link
            to="/checkout"
            className={`btn-primary mt-6 w-full py-3 ${cart.hasStockIssues ? 'pointer-events-none opacity-50' : ''}`}
          >
            Proceed to checkout
            <ArrowRight className="h-4 w-4" />
          </Link>
        </aside>
      </div>
    </div>
  );
}
