import { Plus, Search, SlidersHorizontal } from 'lucide-react';
import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { extractErrorMessage } from '../api/client';
import { catalogApi } from '../api/services';
import { Pagination } from '../components/Pagination';
import { ProductArtwork } from '../components/ProductArtwork';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { useToast } from '../context/ToastContext';
import type { Category, PageResponse, Product } from '../types/api';
import { formatCurrency } from '../utils/format';

export function CatalogPage() {
  const { user } = useAuth();
  const { addToCart } = useCart();
  const { notify } = useToast();
  const navigate = useNavigate();

  const [categories, setCategories] = useState<Category[]>([]);
  const [productsPage, setProductsPage] = useState<PageResponse<Product> | null>(null);
  const [loading, setLoading] = useState(true);
  const [addingId, setAddingId] = useState<string | null>(null);

  const [searchInput, setSearchInput] = useState('');
  const [query, setQuery] = useState('');
  const [selectedCategory, setSelectedCategory] = useState('');
  const [sort, setSort] = useState('newest');
  const [inStockOnly, setInStockOnly] = useState(false);
  const [minPrice, setMinPrice] = useState('');
  const [maxPrice, setMaxPrice] = useState('');
  const [page, setPage] = useState(0);

  useEffect(() => {
    catalogApi.listCategories().then(setCategories).catch(() => {});
  }, []);

  useEffect(() => {
    const timer = window.setTimeout(() => {
      setQuery(searchInput.trim());
      setPage(0);
    }, 250);
    return () => window.clearTimeout(timer);
  }, [searchInput]);

  useEffect(() => {
    setLoading(true);
    catalogApi
      .listProducts({
        q: query || undefined,
        category: selectedCategory || undefined,
        minPrice: minPrice ? Number(minPrice) : undefined,
        maxPrice: maxPrice ? Number(maxPrice) : undefined,
        inStockOnly: inStockOnly || undefined,
        sort,
        page,
        size: 12,
      })
      .then(setProductsPage)
      .catch((err) => notify('error', extractErrorMessage(err, 'Failed to load catalog.')))
      .finally(() => setLoading(false));
  }, [query, selectedCategory, minPrice, maxPrice, inStockOnly, sort, page, notify]);

  const handleQuickAdd = async (product: Product) => {
    if (!user) {
      notify('info', 'Sign in to add items to your cart.');
      navigate('/login');
      return;
    }
    setAddingId(product.id);
    try {
      await addToCart(product.id, 1);
      notify('success', `Added "${product.name}" to your cart.`);
    } catch (err) {
      notify('error', extractErrorMessage(err));
    } finally {
      setAddingId(null);
    }
  };

  return (
    <div className="space-y-8">
      {/* Editorial Hero */}
      <section className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white px-6 py-9 shadow-card sm:px-10">
        <div className="flex flex-col justify-between gap-6 lg:flex-row lg:items-end">
          <div className="max-w-2xl">
            <span className="inline-flex items-center rounded-full bg-brand-50 px-3 py-1 text-xs font-semibold text-brand-800">
              Curated Goods · Live Stock Sync
            </span>
            <h1 className="mt-3 text-3xl font-bold tracking-tight text-ink sm:text-4xl">
              Precision tools for modern desks, studios, and travel.
            </h1>
            <p className="mt-3 text-sm leading-relaxed text-slate-600 sm:text-base">
              Every listing reflects real-time warehouse availability backed by pessimistic row locking and an immutable stock ledger.
            </p>
          </div>
          <div className="relative w-full lg:w-80">
            <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="search"
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
              placeholder="Search products or SKU..."
              className="input-field pl-10"
              aria-label="Search products"
            />
          </div>
        </div>

        {/* Category Pills */}
        <div className="mt-7 flex flex-wrap items-center gap-2 border-t border-slate-100 pt-5">
          <button
            type="button"
            onClick={() => {
              setSelectedCategory('');
              setPage(0);
            }}
            className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
              selectedCategory === ''
                ? 'bg-ink text-white'
                : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
            }`}
          >
            All Categories
          </button>
          {categories.map((cat) => (
            <button
              key={cat.id}
              type="button"
              onClick={() => {
                setSelectedCategory(cat.slug);
                setPage(0);
              }}
              className={`rounded-full px-3.5 py-1.5 text-xs font-semibold transition ${
                selectedCategory === cat.slug
                  ? 'bg-brand-700 text-white'
                  : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
              }`}
            >
              {cat.name}
              <span className="ml-1.5 opacity-65 tabular-nums">{cat.productCount}</span>
            </button>
          ))}
        </div>
      </section>

      {/* Filter Bar */}
      <div className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-slate-200/80 bg-white px-4 py-3 text-sm">
        <div className="flex flex-wrap items-center gap-3">
          <span className="inline-flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-slate-500">
            <SlidersHorizontal className="h-3.5 w-3.5" />
            Filters
          </span>
          <input
            type="number"
            min="0"
            step="1"
            placeholder="Min $"
            value={minPrice}
            onChange={(e) => {
              setMinPrice(e.target.value);
              setPage(0);
            }}
            className="w-24 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs tabular-nums focus:border-brand-700 focus:outline-none"
          />
          <span className="text-slate-300">—</span>
          <input
            type="number"
            min="0"
            step="1"
            placeholder="Max $"
            value={maxPrice}
            onChange={(e) => {
              setMaxPrice(e.target.value);
              setPage(0);
            }}
            className="w-24 rounded-lg border border-slate-200 px-2.5 py-1.5 text-xs tabular-nums focus:border-brand-700 focus:outline-none"
          />
          <label className="ml-1 inline-flex cursor-pointer items-center gap-2 text-xs font-medium text-slate-700">
            <input
              type="checkbox"
              checked={inStockOnly}
              onChange={(e) => {
                setInStockOnly(e.target.checked);
                setPage(0);
              }}
              className="h-4 w-4 rounded border-slate-300 text-brand-700 focus:ring-brand-600"
            />
            In stock only
          </label>
        </div>

        <div className="flex items-center gap-3">
          <span className="text-xs text-slate-500 tabular-nums">
            {productsPage ? `${productsPage.totalElements} products` : ''}
          </span>
          <select
            value={sort}
            onChange={(e) => {
              setSort(e.target.value);
              setPage(0);
            }}
            className="rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-800 focus:border-brand-700 focus:outline-none"
            aria-label="Sort products"
          >
            <option value="newest">Newest arrivals</option>
            <option value="price_asc">Price: Low to High</option>
            <option value="price_desc">Price: High to Low</option>
            <option value="name_asc">Name: A to Z</option>
          </select>
        </div>
      </div>

      {/* Product Grid */}
      {loading ? (
        <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3">
          {Array.from({ length: 6 }).map((_, idx) => (
            <div key={idx} className="card h-96 animate-pulse bg-slate-100/80" />
          ))}
        </div>
      ) : productsPage && productsPage.content.length > 0 ? (
        <>
          <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3">
            {productsPage.content.map((product) => (
              <article
                key={product.id}
                className="card group flex flex-col overflow-hidden transition hover:border-slate-300 hover:shadow-panel"
              >
                <Link to={`/products/${product.slug}`} className="relative block aspect-[4/3] overflow-hidden">
                  <ProductArtwork
                    categorySlug={product.categorySlug}
                    sku={product.sku}
                    name={product.name}
                    imageUrl={product.imageUrl}
                    className="transition duration-300 group-hover:scale-[1.03]"
                  />
                  <span
                    className={`absolute right-3 top-3 rounded-full border px-2.5 py-0.5 text-[11px] font-semibold backdrop-blur-sm ${
                      !product.inStock
                        ? 'border-rose-200 bg-rose-50/95 text-rose-800'
                        : product.lowStock
                          ? 'border-amber-200 bg-amber-50/95 text-amber-800'
                          : 'border-emerald-200 bg-emerald-50/95 text-emerald-800'
                    }`}
                  >
                    {!product.inStock
                      ? 'Out of stock'
                      : product.lowStock
                        ? `Only ${product.availableQuantity} left`
                        : `${product.availableQuantity} in stock`}
                  </span>
                </Link>

                <div className="flex flex-1 flex-col p-5">
                  <p className="text-[11px] font-semibold uppercase tracking-wider text-brand-700">
                    {product.categoryName}
                  </p>
                  <Link
                    to={`/products/${product.slug}`}
                    className="mt-1 text-base font-semibold text-ink transition hover:text-brand-700"
                  >
                    {product.name}
                  </Link>
                  <p className="mt-2 line-clamp-2 flex-1 text-xs leading-relaxed text-slate-600">
                    {product.description}
                  </p>

                  <div className="mt-5 flex items-center justify-between border-t border-slate-100 pt-4">
                    <span className="text-lg font-bold text-ink tabular-nums">
                      {formatCurrency(product.price, product.currency)}
                    </span>
                    <button
                      type="button"
                      disabled={!product.inStock || addingId === product.id}
                      onClick={() => handleQuickAdd(product)}
                      className="btn-primary px-3.5 py-2 text-xs"
                    >
                      <Plus className="h-3.5 w-3.5" />
                      {addingId === product.id ? 'Adding...' : 'Add to cart'}
                    </button>
                  </div>
                </div>
              </article>
            ))}
          </div>

          <Pagination
            page={productsPage.page}
            totalPages={productsPage.totalPages}
            totalElements={productsPage.totalElements}
            onPageChange={setPage}
          />
        </>
      ) : (
        <div className="card py-16 text-center">
          <p className="text-base font-semibold text-ink">No products match your filters</p>
          <p className="mt-1 text-sm text-slate-500">Try clearing your search term or expanding your price range.</p>
          <button
            type="button"
            onClick={() => {
              setSearchInput('');
              setSelectedCategory('');
              setMinPrice('');
              setMaxPrice('');
              setInStockOnly(false);
            }}
            className="btn-secondary mt-5"
          >
            Reset filters
          </button>
        </div>
      )}
    </div>
  );
}
