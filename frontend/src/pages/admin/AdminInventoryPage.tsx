import { ArrowUpDown, History, Search, Settings2 } from 'lucide-react';
import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { extractErrorMessage } from '../../api/client';
import { adminApi } from '../../api/services';
import { Modal } from '../../components/Modal';
import { Pagination } from '../../components/Pagination';
import { useToast } from '../../context/ToastContext';
import type {
  InventoryRecord,
  InventoryTransaction,
  InventoryTransactionType,
  PageResponse,
} from '../../types/api';
import { formatDateTime, humanizeEnum } from '../../utils/format';

export function AdminInventoryPage() {
  const { notify } = useToast();
  const [tab, setTab] = useState<'stock' | 'ledger'>('stock');

  // Stock table state
  const [inventoryPage, setInventoryPage] = useState<PageResponse<InventoryRecord> | null>(null);
  const [stockQuery, setStockQuery] = useState('');
  const [filterMode, setFilterMode] = useState<'all' | 'low' | 'out'>('all');
  const [stockPage, setStockPage] = useState(0);
  const [loadingStock, setLoadingStock] = useState(true);

  // Ledger state
  const [txPage, setTxPage] = useState<PageResponse<InventoryTransaction> | null>(null);
  const [txTypeFilter, setTxTypeFilter] = useState<InventoryTransactionType | ''>('');
  const [txPageNum, setTxPageNum] = useState(0);
  const [loadingTx, setLoadingTx] = useState(false);

  // Adjust modal state
  const [adjustTarget, setAdjustTarget] = useState<InventoryRecord | null>(null);
  const [adjustType, setAdjustType] = useState<InventoryTransactionType>('RESTOCK');
  const [adjustQty, setAdjustQty] = useState('10');
  const [adjustReason, setAdjustReason] = useState('');
  const [saving, setSaving] = useState(false);

  // Settings modal state
  const [settingsTarget, setSettingsTarget] = useState<InventoryRecord | null>(null);
  const [threshold, setThreshold] = useState('10');
  const [location, setLocation] = useState('');

  const loadInventory = useCallback(() => {
    setLoadingStock(true);
    adminApi
      .listInventory({
        q: stockQuery.trim() || undefined,
        lowStockOnly: filterMode === 'low',
        outOfStockOnly: filterMode === 'out',
        page: stockPage,
        size: 15,
      })
      .then(setInventoryPage)
      .catch((err) => notify('error', extractErrorMessage(err)))
      .finally(() => setLoadingStock(false));
  }, [stockQuery, filterMode, stockPage, notify]);

  const loadTransactions = useCallback(() => {
    setLoadingTx(true);
    adminApi
      .listTransactions({
        type: txTypeFilter || undefined,
        page: txPageNum,
        size: 20,
      })
      .then(setTxPage)
      .catch((err) => notify('error', extractErrorMessage(err)))
      .finally(() => setLoadingTx(false));
  }, [txTypeFilter, txPageNum, notify]);

  useEffect(() => {
    loadInventory();
  }, [loadInventory]);

  useEffect(() => {
    if (tab === 'ledger') {
      loadTransactions();
    }
  }, [tab, loadTransactions]);

  const handleAdjust = async (e: FormEvent) => {
    e.preventDefault();
    if (!adjustTarget) return;
    setSaving(true);
    try {
      await adminApi.adjustStock(adjustTarget.productId, {
        type: adjustType,
        quantity: Number(adjustQty),
        reason: adjustReason,
      });
      notify('success', `Adjusted stock for ${adjustTarget.sku}.`);
      setAdjustTarget(null);
      setAdjustReason('');
      loadInventory();
      if (tab === 'ledger') loadTransactions();
    } catch (err) {
      notify('error', extractErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  const handleSaveSettings = async (e: FormEvent) => {
    e.preventDefault();
    if (!settingsTarget) return;
    setSaving(true);
    try {
      await adminApi.updateInventorySettings(settingsTarget.productId, {
        reorderThreshold: Number(threshold),
        warehouseLocation: location || undefined,
      });
      notify('success', `Updated settings for ${settingsTarget.sku}.`);
      setSettingsTarget(null);
      loadInventory();
    } catch (err) {
      notify('error', extractErrorMessage(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-ink">Inventory & ledger</h1>
        <p className="text-sm text-slate-500">
          Every adjustment runs under a pessimistic row lock and writes an append-only audit entry.
        </p>
      </div>

      <div className="flex gap-2 border-b border-slate-200">
        <button
          type="button"
          onClick={() => setTab('stock')}
          className={`inline-flex items-center gap-2 border-b-2 px-4 py-2.5 text-sm font-semibold transition ${
            tab === 'stock' ? 'border-brand-700 text-brand-800' : 'border-transparent text-slate-500 hover:text-ink'
          }`}
        >
          <ArrowUpDown className="h-4 w-4" />
          Stock levels
        </button>
        <button
          type="button"
          onClick={() => setTab('ledger')}
          className={`inline-flex items-center gap-2 border-b-2 px-4 py-2.5 text-sm font-semibold transition ${
            tab === 'ledger' ? 'border-brand-700 text-brand-800' : 'border-transparent text-slate-500 hover:text-ink'
          }`}
        >
          <History className="h-4 w-4" />
          Transaction ledger
        </button>
      </div>

      {tab === 'stock' ? (
        <>
          <div className="flex flex-wrap gap-3">
            <div className="relative flex-1 min-w-[220px]">
              <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <input
                type="search"
                value={stockQuery}
                onChange={(e) => {
                  setStockQuery(e.target.value);
                  setStockPage(0);
                }}
                placeholder="Search SKU, product name, or bin..."
                className="input-field pl-9"
              />
            </div>
            <div className="inline-flex rounded-lg border border-slate-200 bg-white p-1 text-xs font-semibold">
              {(
                [
                  ['all', 'All'],
                  ['low', 'Low stock'],
                  ['out', 'Out of stock'],
                ] as const
              ).map(([mode, label]) => (
                <button
                  key={mode}
                  type="button"
                  onClick={() => {
                    setFilterMode(mode);
                    setStockPage(0);
                  }}
                  className={`rounded-md px-3 py-1.5 transition ${
                    filterMode === mode ? 'bg-ink text-white' : 'text-slate-600 hover:text-ink'
                  }`}
                >
                  {label}
                </button>
              ))}
            </div>
          </div>

          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 text-[11px] font-semibold uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-5 py-3">SKU / Product</th>
                    <th className="px-5 py-3">Warehouse Bin</th>
                    <th className="px-5 py-3">Available</th>
                    <th className="px-5 py-3">Reorder Min</th>
                    <th className="px-5 py-3">Health</th>
                    <th className="px-5 py-3 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {loadingStock ? (
                    <tr>
                      <td colSpan={6} className="px-5 py-8 text-center text-slate-500">
                        Loading inventory...
                      </td>
                    </tr>
                  ) : !inventoryPage || inventoryPage.content.length === 0 ? (
                    <tr>
                      <td colSpan={6} className="px-5 py-8 text-center text-slate-500">
                        No matching stock records.
                      </td>
                    </tr>
                  ) : (
                    inventoryPage.content.map((rec) => (
                      <tr key={rec.id} className="hover:bg-slate-50/70">
                        <td className="px-5 py-3">
                          <p className="font-semibold text-ink">{rec.productName}</p>
                          <p className="font-mono text-[11px] text-slate-500">{rec.sku}</p>
                        </td>
                        <td className="px-5 py-3 font-mono text-xs text-slate-600">{rec.warehouseLocation || '—'}</td>
                        <td className="px-5 py-3 text-base font-bold text-ink tabular-nums">{rec.availableQuantity}</td>
                        <td className="px-5 py-3 text-slate-600 tabular-nums">{rec.reorderThreshold}</td>
                        <td className="px-5 py-3">
                          <span
                            className={`rounded-full border px-2.5 py-0.5 text-xs font-semibold ${
                              rec.outOfStock
                                ? 'border-rose-200 bg-rose-50 text-rose-800'
                                : rec.lowStock
                                  ? 'border-amber-200 bg-amber-50 text-amber-800'
                                  : 'border-emerald-200 bg-emerald-50 text-emerald-800'
                            }`}
                          >
                            {rec.outOfStock ? 'Out of stock' : rec.lowStock ? 'Reorder soon' : 'Healthy'}
                          </span>
                        </td>
                        <td className="px-5 py-3 text-right">
                          <div className="inline-flex items-center gap-2">
                            <button
                              type="button"
                              onClick={() => {
                                setAdjustTarget(rec);
                                setAdjustType('RESTOCK');
                                setAdjustQty('10');
                                setAdjustReason('');
                              }}
                              className="btn-secondary px-3 py-1.5 text-xs"
                            >
                              Adjust stock
                            </button>
                            <button
                              type="button"
                              onClick={() => {
                                setSettingsTarget(rec);
                                setThreshold(String(rec.reorderThreshold));
                                setLocation(rec.warehouseLocation || '');
                              }}
                              className="rounded-lg p-1.5 text-slate-500 hover:bg-slate-100 hover:text-ink"
                              title="Threshold & bin settings"
                            >
                              <Settings2 className="h-4 w-4" />
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>

          {inventoryPage && (
            <Pagination
              page={inventoryPage.page}
              totalPages={inventoryPage.totalPages}
              totalElements={inventoryPage.totalElements}
              onPageChange={setStockPage}
            />
          )}
        </>
      ) : (
        <>
          <div className="flex flex-wrap items-center justify-between gap-3">
            <select
              value={txTypeFilter}
              onChange={(e) => {
                setTxTypeFilter(e.target.value as InventoryTransactionType | '');
                setTxPageNum(0);
              }}
              className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm font-medium text-slate-700"
            >
              <option value="">All transaction types</option>
              <option value="INITIAL_STOCK">Initial stock</option>
              <option value="RESTOCK">Restock</option>
              <option value="SALE">Sale</option>
              <option value="ORDER_CANCELLED">Order cancelled</option>
              <option value="ADJUSTMENT_IN">Adjustment in</option>
              <option value="ADJUSTMENT_OUT">Adjustment out</option>
              <option value="DAMAGE">Damage</option>
            </select>
          </div>

          <div className="card overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-sm">
                <thead className="bg-slate-50 text-[11px] font-semibold uppercase tracking-wide text-slate-500">
                  <tr>
                    <th className="px-5 py-3">Timestamp</th>
                    <th className="px-5 py-3">SKU</th>
                    <th className="px-5 py-3">Type</th>
                    <th className="px-5 py-3">Change</th>
                    <th className="px-5 py-3">Balance</th>
                    <th className="px-5 py-3">Reason</th>
                    <th className="px-5 py-3">Actor</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {loadingTx ? (
                    <tr>
                      <td colSpan={7} className="px-5 py-8 text-center text-slate-500">
                        Loading ledger...
                      </td>
                    </tr>
                  ) : !txPage || txPage.content.length === 0 ? (
                    <tr>
                      <td colSpan={7} className="px-5 py-8 text-center text-slate-500">
                        No transactions found.
                      </td>
                    </tr>
                  ) : (
                    txPage.content.map((tx) => (
                      <tr key={tx.id} className="hover:bg-slate-50/70">
                        <td className="whitespace-nowrap px-5 py-3 text-xs text-slate-500">
                          {formatDateTime(tx.createdAt)}
                        </td>
                        <td className="px-5 py-3">
                          <span className="font-mono text-xs font-semibold text-ink">{tx.productSku}</span>
                        </td>
                        <td className="px-5 py-3">
                          <span className="rounded bg-slate-100 px-2 py-0.5 text-[11px] font-semibold text-slate-700">
                            {humanizeEnum(tx.transactionType)}
                          </span>
                        </td>
                        <td
                          className={`px-5 py-3 font-mono text-xs font-bold tabular-nums ${
                            tx.quantityDelta > 0 ? 'text-emerald-700' : 'text-rose-700'
                          }`}
                        >
                          {tx.quantityDelta > 0 ? `+${tx.quantityDelta}` : tx.quantityDelta}
                        </td>
                        <td className="px-5 py-3 font-mono text-xs text-slate-600 tabular-nums">
                          {tx.quantityBefore} → <strong className="text-ink">{tx.quantityAfter}</strong>
                        </td>
                        <td className="max-w-xs truncate px-5 py-3 text-xs text-slate-600" title={tx.reason}>
                          {tx.reason}
                        </td>
                        <td className="px-5 py-3 text-xs text-slate-500">{tx.performedByEmail}</td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>

          {txPage && (
            <Pagination
              page={txPage.page}
              totalPages={txPage.totalPages}
              totalElements={txPage.totalElements}
              onPageChange={setTxPageNum}
            />
          )}
        </>
      )}

      {/* Adjust Stock Modal */}
      <Modal
        open={Boolean(adjustTarget)}
        onClose={() => setAdjustTarget(null)}
        title={`Adjust stock · ${adjustTarget?.sku || ''}`}
        subtitle={`Current available quantity: ${adjustTarget?.availableQuantity ?? 0}`}
      >
        <form onSubmit={handleAdjust} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <div>
              <label className="label-text">Adjustment type</label>
              <select
                className="input-field"
                value={adjustType}
                onChange={(e) => setAdjustType(e.target.value as InventoryTransactionType)}
              >
                <option value="RESTOCK">Restock (+)</option>
                <option value="ADJUSTMENT_IN">Audit adjustment in (+)</option>
                <option value="ADJUSTMENT_OUT">Audit adjustment out (-)</option>
                <option value="DAMAGE">Damaged / shrink (-)</option>
              </select>
            </div>
            <div>
              <label className="label-text">Quantity</label>
              <input
                required
                type="number"
                min="1"
                className="input-field tabular-nums"
                value={adjustQty}
                onChange={(e) => setAdjustQty(e.target.value)}
              />
            </div>
          </div>
          <div>
            <label className="label-text">Reason (mandatory for ledger audit)</label>
            <input
              required
              className="input-field"
              placeholder="e.g., PO-2026-0412 shipment received"
              value={adjustReason}
              onChange={(e) => setAdjustReason(e.target.value)}
            />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setAdjustTarget(null)} className="btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="btn-primary">
              {saving ? 'Applying...' : 'Apply adjustment'}
            </button>
          </div>
        </form>
      </Modal>

      {/* Settings Modal */}
      <Modal
        open={Boolean(settingsTarget)}
        onClose={() => setSettingsTarget(null)}
        title={`Warehouse settings · ${settingsTarget?.sku || ''}`}
      >
        <form onSubmit={handleSaveSettings} className="space-y-4">
          <div>
            <label className="label-text">Reorder threshold</label>
            <input
              required
              type="number"
              min="0"
              className="input-field tabular-nums"
              value={threshold}
              onChange={(e) => setThreshold(e.target.value)}
            />
          </div>
          <div>
            <label className="label-text">Warehouse bin location</label>
            <input
              className="input-field font-mono"
              value={location}
              onChange={(e) => setLocation(e.target.value)}
            />
          </div>
          <div className="flex justify-end gap-2">
            <button type="button" onClick={() => setSettingsTarget(null)} className="btn-secondary">
              Cancel
            </button>
            <button type="submit" disabled={saving} className="btn-primary">
              {saving ? 'Saving...' : 'Save settings'}
            </button>
          </div>
        </form>
      </Modal>
    </div>
  );
}
