import { ArrowLeft, CheckCircle2, Minus, Package, Plus, ShieldCheck, ShoppingBag, Truck } from 'lucide-react';
import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { extractErrorMessage } from '../api/client';
import { catalogApi } from '../api/services';
import { ProductArtwork } from '../components/ProductArtwork';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { useToast } from '../context/ToastContext';
import type { Product } from '../types/api';
import { formatCurrency } from '../utils/format';

export function ProductDetailPage() {
  const { slug } = useParams<{ slug: string }>();
  const { user } = useAuth();
  const { addToCart } = useCart();
  const { notify } = useToast();
  const navigate = useNavigate();

  const [product, setProduct] = useState<Product | null>(null);
  const [loading, setLoading] = useState(true);
  const [quantity, setQuantity] = useState(1);
  const [adding, setAdding] = useState(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!slug) return;
    setLoading(true);
    setError(null);
    catalogApi
      .getProductBySlug(slug)
      .then((data) => {
        setProduct(data);
        setQuantity(1);
      })
      .catch((err) => setError(extractErrorMessage(err, 'Product not found.')))
      .finally(() => setLoading(false));
  }, [slug]);

  const handleAdd = async () => {
    if (!product) return;
    if (!user) {
      notify('info', 'Please sign in to add items to your cart.');
      navigate('/login', { state: { from: `/products/${product.slug}` } });
      return;
    }
    setAdding(true);
    try {
      await addToCart(product.id, quantity);
      notify('success', `Added ${quantity} × ${product.name} to your cart.`);
    } catch (err) {
      notify('error', extractErrorMessage(err));
    } finally {
      setAdding(false);
    }
  };

  if (loading) {
    return <div className="card h-[420px] animate-pulse bg-slate-100/80" />;
  }

  if (error || !product) {
    return (
      <div className="card py-16 text-center">
        <p className="text-lg font-semibold text-ink">{error || 'Product not found'}</p>
        <Link to="/" className="btn-secondary mt-5">
          <ArrowLeft className="h-4 w-4" /> Back to catalog
        </Link>
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <Link to="/" className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-ink">
        <ArrowLeft className="h-4 w-4" />
        Back to catalog
      </Link>

      <div className="card grid overflow-hidden lg:grid-cols-2">
        <div className="aspect-[4/3] lg:aspect-auto lg:min-h-[460px]">
          <ProductArtwork
            categorySlug={product.categorySlug}
            sku={product.sku}
            name={product.name}
            imageUrl={product.imageUrl}
          />
        </div>

        <div className="flex flex-col p-7 sm:p-10">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-semibold uppercase tracking-wider text-brand-700">
              {product.categoryName}
            </span>
            <span className="font-mono text-xs text-slate-500">{product.sku}</span>
          </div>

          <h1 className="mt-2 text-3xl font-bold tracking-tight text-ink">{product.name}</h1>

          <div className="mt-4 flex flex-wrap items-center gap-4">
            <span className="text-2xl font-bold text-ink tabular-nums">
              {formatCurrency(product.price, product.currency)}
            </span>
            <span
              className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 text-xs font-semibold ${
                !product.inStock
                  ? 'border-rose-200 bg-rose-50 text-rose-800'
                  : product.lowStock
                    ? 'border-amber-200 bg-amber-50 text-amber-800'
                    : 'border-emerald-200 bg-emerald-50 text-emerald-800'
              }`}
            >
              <CheckCircle2 className="h-3.5 w-3.5" />
              {!product.inStock
                ? 'Out of stock'
                : product.lowStock
                  ? `Low stock · ${product.availableQuantity} available`
                  : `In stock · ${product.availableQuantity} available`}
            </span>
          </div>

          <p className="mt-6 text-sm leading-relaxed text-slate-600">{product.description}</p>

          <div className="mt-8 flex flex-wrap items-center gap-3">
            <div className="inline-flex items-center rounded-lg border border-slate-200 bg-slate-50">
              <button
                type="button"
                onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                disabled={quantity <= 1 || !product.inStock}
                className="p-2.5 text-slate-700 hover:text-ink disabled:opacity-40"
                aria-label="Decrease quantity"
              >
                <Minus className="h-4 w-4" />
              </button>
              <span className="w-12 text-center text-sm font-semibold tabular-nums">{quantity}</span>
              <button
                type="button"
                onClick={() => setQuantity((q) => Math.min(product.availableQuantity, q + 1))}
                disabled={quantity >= product.availableQuantity || !product.inStock}
                className="p-2.5 text-slate-700 hover:text-ink disabled:opacity-40"
                aria-label="Increase quantity"
              >
                <Plus className="h-4 w-4" />
              </button>
            </div>

            <button
              type="button"
              onClick={handleAdd}
              disabled={!product.inStock || adding}
              className="btn-primary flex-1 py-3"
            >
              <ShoppingBag className="h-4 w-4" />
              {adding ? 'Adding to cart...' : product.inStock ? 'Add to cart' : 'Currently unavailable'}
            </button>
          </div>

          <div className="mt-8 grid gap-3 border-t border-slate-100 pt-6 text-xs text-slate-600 sm:grid-cols-3">
            <div className="flex items-start gap-2">
              <Truck className="mt-0.5 h-4 w-4 shrink-0 text-brand-700" />
              <span>Free shipping on orders over $150</span>
            </div>
            <div className="flex items-start gap-2">
              <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-brand-700" />
              <span>Protected against overselling at checkout</span>
            </div>
            <div className="flex items-start gap-2">
              <Package className="mt-0.5 h-4 w-4 shrink-0 text-brand-700" />
              <span>Easy self-service cancellation before dispatch</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
