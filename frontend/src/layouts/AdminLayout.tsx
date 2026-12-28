import {
  ArrowLeft,
  BarChart3,
  Boxes,
  ClipboardList,
  LogOut,
  Menu,
  Package,
  Users,
  X,
} from 'lucide-react';
import { useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { BrandMark } from '../components/BrandMark';
import { useAuth } from '../context/AuthContext';

const NAV_ITEMS = [
  { to: '/admin', label: 'Dashboard', icon: BarChart3, end: true },
  { to: '/admin/products', label: 'Products & Categories', icon: Package },
  { to: '/admin/inventory', label: 'Inventory & Ledger', icon: Boxes },
  { to: '/admin/orders', label: 'Orders', icon: ClipboardList },
  { to: '/admin/customers', label: 'Customers', icon: Users },
];

export function AdminLayout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const renderNav = () => (
    <nav className="mt-6 flex flex-col gap-1 px-3">
      {NAV_ITEMS.map(({ to, label, icon: Icon, end }) => (
        <NavLink
          key={to}
          to={to}
          end={end}
          onClick={() => setSidebarOpen(false)}
          className={({ isActive }) =>
            `flex items-center gap-3 rounded-lg px-3 py-2.5 text-sm font-medium transition ${
              isActive
                ? 'bg-teal-500/15 text-teal-200 ring-1 ring-inset ring-teal-400/25'
                : 'text-slate-300 hover:bg-slate-800 hover:text-white'
            }`
          }
        >
          <Icon className="h-4 w-4 shrink-0" />
          <span>{label}</span>
        </NavLink>
      ))}
    </nav>
  );

  return (
    <div className="flex min-h-screen bg-canvas">
      {/* Desktop Sidebar */}
      <aside className="hidden w-64 shrink-0 flex-col bg-slate-900 text-slate-100 lg:flex">
        <div className="flex h-16 items-center border-b border-slate-800 px-5">
          <Link to="/admin">
            <BrandMark dark />
          </Link>
        </div>
        <div className="px-5 pt-4">
          <span className="text-[10px] font-semibold uppercase tracking-widest text-slate-400">
            Operations Console
          </span>
        </div>
        {renderNav()}
        <div className="mt-auto border-t border-slate-800 p-4">
          <Link
            to="/"
            className="mb-3 flex items-center gap-2 rounded-lg px-3 py-2 text-xs font-medium text-slate-300 transition hover:bg-slate-800 hover:text-white"
          >
            <ArrowLeft className="h-3.5 w-3.5" />
            Back to storefront
          </Link>
          <div className="flex items-center justify-between gap-2 rounded-lg bg-slate-800/70 px-3 py-2.5">
            <div className="min-w-0">
              <p className="truncate text-xs font-semibold text-white">{user?.fullName}</p>
              <p className="truncate text-[11px] text-slate-400">{user?.email}</p>
            </div>
            <button
              type="button"
              onClick={handleLogout}
              className="rounded p-1.5 text-slate-400 hover:bg-slate-700 hover:text-white"
              title="Sign out"
            >
              <LogOut className="h-4 w-4" />
            </button>
          </div>
        </div>
      </aside>

      {/* Mobile Drawer */}
      {sidebarOpen && (
        <div className="fixed inset-0 z-50 flex lg:hidden">
          <div className="fixed inset-0 bg-slate-900/50" onClick={() => setSidebarOpen(false)} />
          <aside className="relative z-10 flex w-64 flex-col bg-slate-900 text-slate-100">
            <div className="flex h-16 items-center justify-between border-b border-slate-800 px-5">
              <BrandMark dark />
              <button onClick={() => setSidebarOpen(false)} className="text-slate-400 hover:text-white">
                <X className="h-5 w-5" />
              </button>
            </div>
            {renderNav()}
            <div className="mt-auto border-t border-slate-800 p-4">
              <Link to="/" className="mb-2 flex items-center gap-2 text-xs text-slate-300 hover:text-white">
                <ArrowLeft className="h-3.5 w-3.5" /> Back to storefront
              </Link>
              <button onClick={handleLogout} className="flex items-center gap-2 text-xs text-rose-300">
                <LogOut className="h-3.5 w-3.5" /> Sign out
              </button>
            </div>
          </aside>
        </div>
      )}

      {/* Main Content */}
      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-30 flex h-16 items-center justify-between border-b border-slate-200 bg-white px-4 sm:px-6 lg:px-8">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => setSidebarOpen(true)}
              className="rounded-lg p-2 text-slate-700 hover:bg-slate-100 lg:hidden"
              aria-label="Open navigation"
            >
              <Menu className="h-5 w-5" />
            </button>
            <span className="text-sm font-medium text-slate-500">Kestrel Commerce</span>
            <span className="text-slate-300">/</span>
            <span className="text-sm font-semibold text-ink">Admin Workbench</span>
          </div>
          <Link to="/" className="btn-secondary py-1.5 text-xs">
            View Storefront
          </Link>
        </header>

        <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-7 sm:px-6 lg:px-8">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
