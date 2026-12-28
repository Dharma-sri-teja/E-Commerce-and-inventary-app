import { Archive, Edit2, Plus, Search, Tag } from 'lucide-react';
import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { extractErrorMessage } from '../../api/client';
import { adminApi } from '../../api/services';
import { Modal } from '../../components/Modal';
import { Pagination } from '../../components/Pagination';
import { useToast } from '../../context/ToastContext';
import type { Category, PageResponse, Product, ProductStatus } from '../../types/api';
import { formatCurrency } from '../../utils/format';

export function AdminProductsPage() {
  const { notify } = useToast();
  const [tab, setTab] = useState<'products' | 'categories'>('products');
  const [categories, setCategories] = useState<Category[]>([]);
  const [productsPage, setProductsPage] = useState<PageResponse<Product> | null>(null);
  const [page, setPage] = useState(0);
  const [query, setQuery] = useState('');
  const [statusFilter, setStatusFilter] = useState<ProductStatus | ''>('');
  const [loading, setLoading] = useState(true);

  const [productModalOpen, setProductModalOpen] = useState(false);
  const [editingProduct, setEditingProduct] = useState<Product | null>(null);
  const [categoryModalOpen, setCategoryModalOpen] = useState(false);
  const [saving, setSaving] = useState(false);

  // Product form state
  const [sku, setSku] = useState('');
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [price, setPrice] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [imageUrl, setImageUrl] = useState('');
  const [status, setStatus] = useState<ProductStatus>('ACTIVE');
  const [initialStock, setInitialStock] = useState('20');
  const [reorderThreshold, setReorderThreshold] = useState('8');
  const [warehouseLocation, setWarehouseLocation] = useState('');

  // Category form state
  const [catName, setCatName] = useState('');
  const [catDesc, setCatDesc] = useState('');

  const loadCategories = useCallback(() => {
    adminApi.listCategories().then(setCategories).catch((err) => notify('error', extractErrorMessage(err)));
  }, [notify]);

  const loadProducts = useCallback(() => {
    setLoading(true);
    adminApi
      .listProducts({
        q: query.trim() || undefined,
        status: statusFilter || undefined,
        page,
        size: 12,
      })
      .then(setProductsPage)
      .catch((err) => notify('error', extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [query, statusFilter, page, notify]);

  useEffect(() => {
    loadCategories();
  }, [loadCategories]);

  useEffect(() => {
    loadProducts();
  }, [loadProducts]);

  const openCreateProduct = () => {
    setEditingProduct(null);
    setSku('');
    setName('');
    setDescription('');
    setPrice('');
    setCategoryId(categories[0]?.id || '');
    setImageUrl('');
    setStatus('ACTIVE');
    setInitialStock('20');
    setReorderThreshold('8');
    setWarehouseLocation('A1-01');
    setProductModalOpen(true);
  };

  const openEditProduct = (product: Product) => {
    setEditingProduct(product);
    setSku(product.sku);
    setName(product.name);
    setDescription(product.description);
    setPrice(String(product.price));
    setCategoryId(product.categoryId);
    setImageUrl(product.imageUrl || '');
    setStatus(product.status);
    setProductModalOpen(true);
  };

  const handleSaveProduct = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      if (editingProduct) {
        await adminApi.updateProduct(editingProduct.id, {
          sku,
          name,
          description,
          price: Number(price),
          categoryId,
          imageUrl: imageUrl || undefined,
          status,
        });
        notify('success', `Updated "${name}".`);
      } else {
        await adminApi.createProduct({
          sku,
          name,
          description,
          price: Number(price),
          categoryId,
          imageUrl: imageUrl || undefined,
          status,
          initialStock: Number(initialStock),
          reorderThreshold: Number(reorderThreshold),
          warehouseLocation: warehouseLocation || undefined,
        });
        notify('success', `Created "${name}" with initial inventory.`);
      }
      setProductModalOpen(false);
      loadProducts();
      loadCategories();
    } catch (err) {
      notify('error', extractErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const handleArchive = async (product: Product) => {
    if (!window.confirm(`Archive "${product.name}"? It will be hidden from the storefront.`)) return;
    try {
      await adminApi.archiveProduct(product.id);
      notify('info', `Archived "${product.name}".`);
      loadProducts();
      loadCategories();
    } catch (err) {
      notify('error', extractErrorMessage(err));
    }
  };

  const handleCreateCategory = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await adminApi.createCategory({ name: catName, description: catDesc || undefined, active: true });
      notify('success', `Created category "${catName}".`);
      setCatName('');
      setCatDesc('');
      setCategoryModalOpen(false);
      loadCategories();
    } catch (err) {
      notify('error', extractErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-ink">Products & categories</h1>
          <p className="text-sm text-slate-500">Create SKUs with opening stock, adjust metadata, or archive listings.</p>
        </div>
        <div className="flex gap-2">
          <button type="button" onClick={() => setCategoryModalOpen(true)} className="btn-secondary">
            <Tag className="h-4 w-4" />
            New category
          </button>
          <button type="button" onClick={openCreateProduct} className="btn-primary">
            <Plus className="h-4 w-4" />
            New product
          </button>
        </div>
      </div>

      <div className="flex gap-2 border-b border-slate-200">
        {(['products', 'categories'] as const).map((t) => (
          <button
            key={t}
            type="button"
            onClick={() => setTab(t)}
            className={`border-b-2 px-4 py-2.5 text-sm font-semibold transition ${
              tab === t
                ? 'border-brand-700 text-brand-800'
                : 'border-transparent text-slate-500 hover:text-ink'
            }`}
          >
            {t === 'products' ? 'Products' : `Categories (${categories.length})`}
          </button>
        ))}
      </div>

      {tab === 'products' ? (
        <>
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
                placeholder="Search by name, SKU, or description..."
                className="input-field pl-9"
              />
            </div>
            <select
              value={statusFilter}
              onChange={(e) => {
                setStatusFilter(e.target.value as ProductStatus | '');
                setPage(0);
              }}
              className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm font-medium text-slate-700"
            >
              <option value="">All statuses</option>
              <option value="ACTIVE">Active</option>
              <option value="DRAFT">Draft</option>
              <option value="ARCHIVED">Archived</option>
            </select>
          </div>

          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 text-[11px] font-semibold uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-5 py-3">Product</th>
                    <th className="px-5 py-3">Category</th>
                    <th className="px-5 py-3">Price</th>
                    <th className="px-5 py-3">Stock</th>
                    <th className="px-5 py-3">Status</th>
                    <th className="px-5 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {loading ? (
                    <tr>
                      <td colSpan={6} className="px-5 py-8 text-center text-slate-500">
                        Loading catalog...
                      </td>
                    </tr>
                  ) : !productsPage || productsPage.content.length === 0 ? (
                    <tr>
                      <td colSpan={6} className="px-5 py-8 text-center text-slate-500">
                        No products found.
                      </td>
                    </tr>
                  ) : (
                    productsPage.content.map((p) => (
                      <tr key={p.id} className="hover:bg-slate-50/70">
                        <td className="px-5 py-3">
                          <p className="font-semibold text-ink">{p.name}</p>
                          <p className="font-mono text-[11px] text-slate-500">{p.sku}</p>
                        </td>
                        <td className="px-5 py-3 text-slate-600">{p.categoryName}</td>
                        <td className="px-5 py-3 font-semibold text-ink tabular-nums">
                          {formatCurrency(p.price, p.currency)}
                        </td>
                        <td className="px-5 py-3 tabular-nums">
                          <span
                            className={`rounded-full border px-2 py-0.5 text-xs font-semibold ${
                              p.availableQuantity === 0
                                ? 'border-rose-200 bg-rose-50 text-rose-800'
                                : p.lowStock
                                  ? 'border-amber-200 bg-amber-50 text-amber-800'
                                  : 'border-emerald-200 bg-emerald-50 text-emerald-800'
                            }`}
                          >
                            {p.availableQuantity}
                          </span>
                        </td>
                        <td className="px-5 py-3">
                          <span
                            className={`rounded-full border px-2.5 py-0.5 text-[11px] font-semibold ${
                              p.status === 'ACTIVE'
                                ? 'border-teal-200 bg-teal-50 text-teal-800'
                                : p.status === 'DRAFT'
                                  ? 'border-amber-200 bg-amber-50 text-amber-800'
                                  : 'border-slate-200 bg-slate-100 text-slate-600'
                            }`}
                          >
                            {p.status}
                          </span>
                        </td>
                        <td className="px-5 py-3 text-right">
                          <div className="inline-flex items-center gap-1">
                            <button
                              type="button"
                              onClick={() => openEditProduct(p)}
                              className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-ink"
                              title="Edit product"
                            >
                              <Edit2 className="h-4 w-4" />
                            </button>
                            {p.status !== 'ARCHIVED' && (
                              <button
                                type="button"
                                onClick={() => handleArchive(p)}
                                className="rounded-lg p-1.5 text-slate-500 hover:bg-rose-50 hover:text-rose-700"
                                title="Archive product"
                              >
                                <Archive className="h-4 w-4" />
                              </button>
                            )}
                          </div>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>

          {productsPage && (
            <Pagination
              page={productsPage.page}
              totalPages={productsPage.totalPages}
              totalElements={productsPage.totalElements}
              onPageChange={setPage}
            />
          )}
        </>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {categories.map((cat) => (
            <div key={cat.id} className="card p-5">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <h3 className="font-semibold text-ink">{cat.name}</h3>
                  <p className="font-mono text-[11px] text-slate-500">{cat.slug}</p>
                </div>
                <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-semibold text-slate-700 tabular-nums">
                  {cat.productCount} active
                </span>
              </div>
              {cat.description && <p className="mt-3 text-xs leading-relaxed text-slate-600">{cat.description}</p>}
            </div>
          ))}
        </div>
      )}

      {/* Product Create/Edit Modal */}
      <Modal
        open={productModalOpen}
        onClose={() => setProductModalOpen(false)}
        title={editingProduct ? 'Edit product' : 'Create product'}
        subtitle={
          editingProduct
            ? 'Adjust catalog metadata and pricing. Use Inventory to modify stock counts.'
            : 'Opening stock automatically creates an INITIAL_STOCK ledger entry.'
        }
        maxWidth="max-w-xl"
      >
        <form onSubmit={handleSaveProduct} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="label-text">SKU</label>
              <input required className="input-field font-mono uppercase" value={sku} onChange={(e) => setSku(e.target.value)} />
            </div>
            <div>
              <label className="label-text">Price (USD)</label>
              <input
                required
                type="number"
                step="0.01"
                min="0"
                className="input-field tabular-nums"
                value={price}
                onChange={(e) => setPrice(e.target.value)}
              />
            </div>
          </div>

          <div>
            <label className="label-text">Product name</label>
            <input required className="input-field" value={name} onChange={(e) => setName(e.target.value)} />
          </div>

          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="label-text">Category</label>
              <select required className="input-field" value={categoryId} onChange={(e) => setCategoryId(e.target.value)}>
                {categories.map((cat) => (
                  <option key={cat.id} value={cat.id}>
                    {cat.name}
                  </option>
                ))}
              </select>
            </div>
            <div>
              <label className="label-text">Status</label>
              <select className="input-field" value={status} onChange={(e) => setStatus(e.target.value as ProductStatus)}>
                <option value="ACTIVE">Active</option>
                <option value="DRAFT">Draft</option>
                <option value="ARCHIVED">Archived</option>
              </select>
            </div>
          </div>

          <div>
            <label className="label-text">Description</label>
            <textarea
              required
              rows={3}
              className="input-field"
              value={description}
              onChange={(e) => setDescription(e.target.value)}
            />
          </div>

          <div>
            <label className="label-text">Image URL (optional — leave blank for studio artwork)</label>
            <input
              type="url"
              className="input-field"
              placeholder="https://..."
              value={imageUrl}
              onChange={(e) => setImageUrl(e.target.value)}
            />
          </div>

          {!editingProduct && (
            <div className="grid gap-4 rounded-xl border border-slate-200 bg-slate-50 p-4 sm:grid-cols-3">
              <div>
                <label className="label-text">Initial stock</label>
                <input
                  required
                  type="number"
                  min="0"
                  className="input-field tabular-nums"
                  value={initialStock}
                  onChange={(e) => setInitialStock(e.target.value)}
                />
              </div>
              <div>
                <label className="label-text">Reorder min</label>
                <input
                  required
                  type="number"
                  min="0"
                  className="input-field tabular-nums"
                  value={reorderThreshold}
                  onChange={(e) => setReorderThreshold(e.target.value)}
                />
              </div>
              <div>
                <label className="label-text">Warehouse bin</label>
                <input
                  className="input-field font-mono"
                  placeholder="A1-01"
                  value={warehouseLocation}
                  onChange={(e) => setWarehouseLocation(e.target.value)}
                />
              </div>
            </div>
          )}

          <div className="flex justify-end gap-2 pt-2">
            <button type="button" onClick={() => setProductModalOpen(false)} className="btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="btn-primary">
              {saving ? 'Saving...' : editingProduct ? 'Save changes' : 'Create product'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Category Create Modal */}
      <Modal
        open={categoryModalOpen}
        onClose={() => setCategoryModalOpen(false)}
        title="New category"
        subtitle="Organize catalog products into storefront collections."
      >
        <form onSubmit={handleCreateCategory} className="space-y-4">
          <div>
            <label className="label-text">Category name</label>
            <input required className="input-field" value={catName} onChange={(e) => setCatName(e.target.value)} />
          </div>
          <div>
            <label className="label-text">Description</label>
            <textarea rows={3} className="input-field" value={catDesc} onChange={(e) => setCatDesc(e.target.value)} />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setCategoryModalOpen(false)} className="btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="btn-primary">
              {saving ? 'Creating...' : 'Create category'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
