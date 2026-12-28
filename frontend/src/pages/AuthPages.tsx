import { ArrowRight, Lock, ShieldCheck } from 'lucide-react';
import { useState, type FormEvent } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { extractErrorMessage, extractFieldErrors } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

export function LoginPage() {
  const { login } = useAuth();
  const { notify } = useToast();
  const navigate = useNavigate();
  const location = useLocation();
  const redirectTo = (location.state as { from?: string } | null)?.from || '/';

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      const user = await login(email, password);
      notify('success', `Welcome back, ${user.fullName}.`);
      navigate(user.role === 'ADMIN' && redirectTo === '/' ? '/admin' : redirectTo, { replace: true });
    } catch (err) {
      setError(extractErrorMessage(err, 'Invalid email or password.'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="mx-auto grid max-w-4xl overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-card md:grid-cols-5">
      <div className="hidden flex-col justify-between bg-slate-900 p-8 text-slate-100 md:col-span-2 md:flex">
        <div>
          <span className="inline-flex items-center gap-1.5 rounded-full bg-teal-500/15 px-3 py-1 text-xs font-semibold text-teal-200 ring-1 ring-teal-400/30">
            <ShieldCheck className="h-3.5 w-3.5" />
            JWT Secured
          </span>
          <h2 className="mt-5 text-2xl font-bold tracking-tight text-white">
            Sign in to Kestrel Commerce
          </h2>
          <p className="mt-3 text-sm leading-relaxed text-slate-300">
            Manage your shopping bag, place idempotent orders, track fulfillment status, or enter the operations console.
          </p>
        </div>
        <div className="rounded-xl border border-slate-700/80 bg-slate-800/70 p-4 text-xs text-slate-300">
          <p className="font-semibold text-slate-100">Local dev profile defaults</p>
          <p className="mt-2 font-mono text-[11px]">Admin: admin@kestrel.local / Admin@12345</p>
          <p className="mt-1 font-mono text-[11px]">Buyer: maya@kestrel.local / Customer@12345</p>
          <p className="mt-2 text-[11px] text-slate-400">Seeded only when SPRING_PROFILES_ACTIVE=dev.</p>
        </div>
      </div>

      <div className="p-8 md:col-span-3">
        <h1 className="text-2xl font-bold tracking-tight text-ink">Sign in</h1>
        <p className="mt-1 text-sm text-slate-500">Enter your email and password to continue.</p>

        {error && (
          <div className="mt-5 rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="mt-6 space-y-4">
          <div>
            <label htmlFor="login-email" className="label-text">Email address</label>
            <input
              id="login-email"
              type="email"
              required
              autoComplete="email"
              className="input-field"
              placeholder="you@example.com"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
            />
          </div>
          <div>
            <label htmlFor="login-password" className="label-text">Password</label>
            <input
              id="login-password"
              type="password"
              required
              autoComplete="current-password"
              className="input-field"
              placeholder="••••••••"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
          </div>

          <button type="submit" disabled={submitting} className="btn-primary w-full">
            <Lock className="h-4 w-4" />
            {submitting ? 'Signing in...' : 'Sign in'}
          </button>
        </form>

        <p className="mt-6 text-center text-sm text-slate-600">
          New to Kestrel?{' '}
          <Link to="/register" className="font-semibold text-brand-700 hover:underline">
            Create an account
          </Link>
        </p>
      </div>
    </div>
  );
}

export function RegisterPage() {
  const { register } = useAuth();
  const { notify } = useToast();
  const navigate = useNavigate();

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    setFieldErrors({});
    try {
      const user = await register(fullName, email, password);
      notify('success', `Account created! Welcome, ${user.fullName}.`);
      navigate('/', { replace: true });
    } catch (err) {
      setError(extractErrorMessage(err));
      setFieldErrors(extractFieldErrors(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="mx-auto max-w-md rounded-2xl border border-slate-200 bg-white p-8 shadow-card">
      <h1 className="text-2xl font-bold tracking-tight text-ink">Create account</h1>
      <p className="mt-1 text-sm text-slate-500">
        Register as a customer to save your cart and track orders.
      </p>

      {error && (
        <div className="mt-5 rounded-lg border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-800">
          {error}
        </div>
      )}

      <form onSubmit={handleSubmit} className="mt-6 space-y-4">
        <div>
          <label htmlFor="reg-name" className="label-text">Full name</label>
          <input
            id="reg-name"
            type="text"
            required
            className="input-field"
            placeholder="Alex Rivera"
            value={fullName}
            onChange={(e) => setFullName(e.target.value)}
          />
          {fieldErrors.fullName && <p className="mt-1 text-xs text-rose-600">{fieldErrors.fullName}</p>}
        </div>

        <div>
          <label htmlFor="reg-email" className="label-text">Email address</label>
          <input
            id="reg-email"
            type="email"
            required
            className="input-field"
            placeholder="alex@example.com"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
          />
          {fieldErrors.email && <p className="mt-1 text-xs text-rose-600">{fieldErrors.email}</p>}
        </div>

        <div>
          <label htmlFor="reg-password" className="label-text">Password</label>
          <input
            id="reg-password"
            type="password"
            required
            className="input-field"
            placeholder="Min 8 chars, upper, lower & digit"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
          />
          {fieldErrors.password && <p className="mt-1 text-xs text-rose-600">{fieldErrors.password}</p>}
        </div>

        <button type="submit" disabled={submitting} className="btn-primary w-full">
          {submitting ? 'Creating account...' : 'Create customer account'}
          <ArrowRight className="h-4 w-4" />
        </button>
      </form>

      <p className="mt-6 text-center text-sm text-slate-600">
        Already have an account?{' '}
        <Link to="/login" className="font-semibold text-brand-700 hover:underline">
          Sign in
        </Link>
      </p>
    </div>
  );
}
