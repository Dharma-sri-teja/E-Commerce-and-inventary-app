import { LayoutDashboard, LogOut, Menu, PackageCheck, ShoppingBag, User as UserIcon, X } from 'lucide-react';
import { useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useCart } from '../context/CartContext';
import { BrandMark } from '../components/BrandMark';

export function StorefrontLayout() {
  const { user, isAdmin, logout } = useAuth();
  const { itemCount } = useCart();
  const navigate = useNavigate();
  const [mobileOpen, setMobileOpen] = useState(false);

  const handleLogout = () => {
    logout();
    setMobileOpen(false);
    navigate('/');
  };

  const navLinkClass = ({ isActive }: { isActive: boolean }) =>
    `text-sm font-medium transition ${isActive ? 'text-brand-700' : 'text-slate-600 hover:text-ink'}`;

  return (
    <div className="flex min-h-screen flex-col bg-canvas">
      <header className="sticky top-0 z-40 border-b border-slate-200/80 bg-white/90 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
          <div className="flex items-center gap-8">
            <Link to="/" className="focus:outline-none">
              <BrandMark />
            </Link>
            <nav className="hidden items-center gap-6 md:flex">
              <NavLink to="/" end className={navLinkClass}>
                Catalog
              </NavLink>
              {user && (
                <NavLink to="/orders" className={navLinkClass}>
                  Orders
                </NavLink>
              )}
              {isAdmin && (
                <NavLink
                  to="/admin"
                  className="inline-flex items-center gap-1.5 rounded-full bg-slate-900 px-3 py-1 text-xs font-semibold text-white transition hover:bg-slate-800"
                >
                  <LayoutDashboard className="h-3.5 w-3.5" />
                  Admin Console
                </NavLink>
              )}
            </nav>
          </div>

          <div className="hidden items-center gap-3 md:flex">
            <Link
              to="/cart"
              className="relative inline-flex items-center gap-2 rounded-lg border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-800 transition hover:border-slate-300 hover:bg-slate-50"
            >
              <ShoppingBag className="h-4 w-4 text-brand-700" />
              <span>Cart</span>
              {itemCount > 0 && (
                <span className="inline-flex h-5 min-w-5 items-center justify-center rounded-full bg-brand-700 px-1.5 text-[11px] font-bold text-white tabular-nums">
                  {itemCount}
                </span>
              )}
            </Link>

            {user ? (
              <div className="flex items-center gap-2 pl-2 border-l border-slate-200">
                <div className="flex items-center gap-2 px-2">
                  <div className="flex h-8 w-8 items-center justify-center rounded-full bg-brand-50 text-xs font-bold text-brand-800">
                    {user.fullName.charAt(0).toUpperCase()}
                  </div>
                  <div className="hidden lg:block leading-tight">
                    <p className="text-xs font-semibold text-ink">{user.fullName}</p>
                    <p className="text-[11px] text-slate-500">{user.role}</p>
                  </div>
                </div>
                <button
                  type="button"
                  onClick={handleLogout}
                  className="rounded-lg p-2 text-slate-500 transition hover:bg-slate-100 hover:text-ink"
                  title="Sign out"
                >
                  <LogOut className="h-4 w-4" />
                </button>
              </div>
            ) : (
              <div className="flex items-center gap-2">
                <Link to="/login" className="btn-secondary py-2">
                  Sign in
                </Link>
                <Link to="/register" className="btn-primary py-2">
                  Create account
                </Link>
              </div>
            )}
          </div>

          <button
            type="button"
            onClick={() => setMobileOpen((prev) => !prev)}
            className="rounded-lg p-2 text-slate-700 md:hidden"
            aria-label="Toggle menu"
          >
            {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>
        </div>

        {mobileOpen && (
          <div className="border-t border-slate-200 bg-white px-4 py-4 md:hidden">
            <div className="flex flex-col gap-3">
              <Link to="/" onClick={() => setMobileOpen(false)} className="text-sm font-medium text-ink">
                Catalog
              </Link>
              <Link to="/cart" onClick={() => setMobileOpen(false)} className="flex items-center gap-2 text-sm font-medium text-ink">
                <ShoppingBag className="h-4 w-4 text-brand-700" />
                Cart ({itemCount})
              </Link>
              {user && (
                <Link to="/orders" onClick={() => setMobileOpen(false)} className="flex items-center gap-2 text-sm font-medium text-ink">
                  <PackageCheck className="h-4 w-4 text-brand-700" />
                  Order History
                </Link>
              )}
              {isAdmin && (
                <Link to="/admin" onClick={() => setMobileOpen(false)} className="flex items-center gap-2 text-sm font-semibold text-brand-700">
                  <LayoutDashboard className="h-4 w-4" />
                  Admin Console
                </Link>
              )}
              <div className="mt-2 border-t border-slate-100 pt-3">
                {user ? (
                  <button type="button" onClick={handleLogout} className="flex items-center gap-2 text-sm font-medium text-rose-700">
                    <LogOut className="h-4 w-4" />
                    Sign out ({user.fullName})
                  </button>
                ) : (
                  <div className="flex gap-2">
                    <Link to="/login" onClick={() => setMobileOpen(false)} className="btn-secondary flex-1">
                      <UserIcon className="h-4 w-4" />
                      Sign in
                    </Link>
                    <Link to="/register" onClick={() => setMobileOpen(false)} className="btn-primary flex-1">
                      Register
                    </Link>
                  </div>
                )}
              </div>
            </div>
          </div>
        )}
      </header>

      <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-8 sm:px-6 lg:px-8">
        <Outlet />
      </main>

      <footer className="border-t border-slate-200/80 bg-white">
        <div className="mx-auto flex max-w-7xl flex-col items-start justify-between gap-4 px-4 py-8 sm:flex-row sm:items-center sm:px-6 lg:px-8">
          <div className="flex flex-col gap-1">
            <BrandMark />
            <p className="text-xs text-slate-500">
              Original e-commerce & inventory platform engineered with Spring Boot 3, PostgreSQL, and React.
            </p>
          </div>
          <div className="flex items-center gap-5 text-xs text-slate-500">
            <span>Lock-ordered stock control</span>
            <span>Idempotent checkout</span>
            <span>Audit-logged ledger</span>
          </div>
        </div>
      </footer>
    </div>
  );
}
