import { Search } from 'lucide-react';
import { useCallback, useEffect, useState } from 'react';
import { extractErrorMessage } from '../../api/client';
import { adminApi } from '../../api/services';
import { Pagination } from '../../components/Pagination';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import type { CustomerSummary, PageResponse, UserRole } from '../../types/api';
import { formatCurrency, formatDateTime } from '../../utils/format';

export function AdminCustomersPage() {
  const { user: currentAdmin } = useAuth();
  const { notify } = useToast();
  const [usersPage, setUsersPage] = useState<PageResponse<CustomerSummary> | null>(null);
  const [query, setQuery] = useState('');
  const [roleFilter, setRoleFilter] = useState<UserRole | ''>('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<string | null>(null);

  const loadUsers = useCallback(() => {
    setLoading(true);
    adminApi
      .listUsers({
        q: query.trim() || undefined,
        role: roleFilter || undefined,
        page,
        size: 15,
      })
      .then(setUsersPage)
      .catch((err) => notify('error', extractErrorMessage(err)))
      .finally(() => setLoading(false));
  }, [query, roleFilter, page, notify]);

  useEffect(() => {
    loadUsers();
  }, [loadUsers]);

  const toggleStatus = async (target: CustomerSummary) => {
    setBusyId(target.id);
    try {
      await adminApi.updateUserStatus(target.id, !target.active);
      notify('success', `${target.email} is now ${!target.active ? 'active' : 'deactivated'}.`);
      loadUsers();
    } catch (err) {
      notify('error', extractErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  };

  const toggleRole = async (target: CustomerSummary) => {
    const nextRole: UserRole = target.role === 'ADMIN' ? 'CUSTOMER' : 'ADMIN';
    setBusyId(target.id);
    try {
      await adminApi.updateUserRole(target.id, nextRole);
      notify('success', `Updated ${target.email} to ${nextRole}.`);
      loadUsers();
    } catch (err) {
      notify('error', extractErrorMessage(err));
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-ink">Customer & user directory</h1>
        <p className="text-sm text-slate-500">Review lifetime spend, manage roles, or deactivate accounts immediately.</p>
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
            placeholder="Search name or email..."
            className="input-field pl-9"
          />
        </div>
        <select
          value={roleFilter}
          onChange={(e) => {
            setRoleFilter(e.target.value as UserRole | '');
            setPage(0);
          }}
          className="rounded-lg border border-slate-200 bg-white px-3 py-2 text-sm font-medium text-slate-700"
        >
          <option value="">All roles</option>
          <option value="CUSTOMER">Customer</option>
          <option value="ADMIN">Admin</option>
        </select>
      </div>

      <div className="card overflow-hidden">
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead className="bg-slate-50 text-[11px] font-semibold uppercase tracking-wide text-slate-500">
              <tr>
                <th className="px-5 py-3">User</th>
                <th className="px-5 py-3">Role</th>
                <th className="px-5 py-3">Orders</th>
                <th className="px-5 py-3">Lifetime Spend</th>
                <th className="px-5 py-3">Status</th>
                <th className="px-5 py-3">Joined</th>
                <th className="px-5 py-3 text-right">Actions</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loading ? (
                <tr>
                  <td colSpan={7} className="px-5 py-8 text-center text-slate-500">
                    Loading users...
                  </td>
                </tr>
              ) : !usersPage || usersPage.content.length === 0 ? (
                <tr>
                  <td colSpan={7} className="px-5 py-8 text-center text-slate-500">
                    No users found.
                  </td>
                </tr>
              ) : (
                usersPage.content.map((u) => {
                  const isSelf = currentAdmin?.id === u.id;
                  return (
                    <tr key={u.id} className="hover:bg-slate-50/70">
                      <td className="px-5 py-3">
                        <p className="font-semibold text-ink">
                          {u.fullName} {isSelf && <span className="ml-1 text-[10px] text-brand-700">(You)</span>}
                        </p>
                        <p className="text-xs text-slate-500">{u.email}</p>
                      </td>
                      <td className="px-5 py-3">
                        <span
                          className={`rounded-full border px-2.5 py-0.5 text-[11px] font-semibold ${
                            u.role === 'ADMIN'
                              ? 'border-slate-300 bg-slate-900 text-white'
                              : 'border-slate-200 bg-slate-100 text-slate-700'
                          }`}
                        >
                          {u.role}
                        </span>
                      </td>
                      <td className="px-5 py-3 font-medium text-ink tabular-nums">{u.orderCount}</td>
                      <td className="px-5 py-3 font-bold text-ink tabular-nums">{formatCurrency(u.totalSpent)}</td>
                      <td className="px-5 py-3">
                        <span
                          className={`rounded-full border px-2.5 py-0.5 text-[11px] font-semibold ${
                            u.active
                              ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
                              : 'border-rose-200 bg-rose-50 text-rose-800'
                          }`}
                        >
                          {u.active ? 'Active' : 'Disabled'}
                        </span>
                      </td>
                      <td className="whitespace-nowrap px-5 py-3 text-xs text-slate-500">
                        {formatDateTime(u.createdAt)}
                      </td>
                      <td className="px-5 py-3 text-right">
                        <div className="inline-flex gap-1.5">
                          <button
                            type="button"
                            disabled={isSelf || busyId === u.id}
                            onClick={() => toggleRole(u)}
                            className="rounded-lg border border-slate-200 px-2.5 py-1 text-xs font-semibold text-slate-700 hover:bg-slate-50 disabled:opacity-40"
                          >
                            {u.role === 'ADMIN' ? 'Demote' : 'Promote'}
                          </button>
                          <button
                            type="button"
                            disabled={isSelf || busyId === u.id}
                            onClick={() => toggleStatus(u)}
                            className={`rounded-lg border px-2.5 py-1 text-xs font-semibold disabled:opacity-40 ${
                              u.active
                                ? 'border-rose-200 text-rose-700 hover:bg-rose-50'
                                : 'border-emerald-200 text-emerald-700 hover:bg-emerald-50'
                            }`}
                          >
                            {u.active ? 'Disable' : 'Activate'}
                          </button>
                        </div>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
      </div>

      {usersPage && (
        <Pagination
          page={usersPage.page}
          totalPages={usersPage.totalPages}
          totalElements={usersPage.totalElements}
          onPageChange={setPage}
        />
      )}
    </div>
  );
}
