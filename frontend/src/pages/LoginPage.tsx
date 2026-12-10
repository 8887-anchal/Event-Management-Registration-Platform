import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { Lock, Mail, ShieldCheck, Sparkles } from 'lucide-react';
import { api, getErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import type { AuthResponse } from '../types';

export const LoginPage: React.FC<{ isAdmin?: boolean }> = ({ isAdmin = false }) => {
  const { setSession } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const endpoint = isAdmin ? '/api/auth/admin/login' : '/api/auth/login';
      const res = await api.post<AuthResponse>(endpoint, { email, password });
      setSession(res.data);
      showToast(`Welcome back, ${res.data.organization.name}!`, 'success');
      navigate(isAdmin ? '/admin' : '/dashboard');
    } catch (err) {
      setError(getErrorMessage(err, 'Invalid credentials'));
    } finally {
      setLoading(false);
    }
  };

  const fillDemoCredentials = () => {
    if (isAdmin) {
      setEmail('admin@eventsphere.io');
      setPassword('Admin@123456');
    } else {
      setEmail('demo@techspark.org');
      setPassword('DemoOrg@123456');
    }
  };

  return (
    <div className="min-h-[calc(100vh-4rem)] flex items-center justify-center bg-slate-50 px-4 py-12">
      <div className="max-w-md w-full bg-white rounded-3xl border border-slate-200 shadow-xl p-8 space-y-6">
        <div className="text-center space-y-2">
          <div className={`w-12 h-12 rounded-2xl mx-auto flex items-center justify-center ${isAdmin ? 'bg-slate-900 text-white' : 'bg-indigo-600 text-white'}`}>
            {isAdmin ? <ShieldCheck className="w-6 h-6" /> : <Lock className="w-6 h-6" />}
          </div>
          <h1 className="text-2xl font-extrabold text-slate-900">
            {isAdmin ? 'Platform Admin Login' : 'Organization Sign In'}
          </h1>
          <p className="text-sm text-slate-500">
            {isAdmin
              ? 'Manage organizations, monitor registrations, and moderate reported events.'
              : 'Access your events dashboard, landing page builder, and participant list.'}
          </p>
        </div>

        <button
          type="button"
          onClick={fillDemoCredentials}
          className="w-full flex items-center justify-center gap-2 py-2.5 px-4 rounded-xl bg-indigo-50 border border-indigo-200 text-indigo-700 text-xs font-bold hover:bg-indigo-100 transition"
        >
          <Sparkles className="w-4 h-4" />
          Fill Demo {isAdmin ? 'Admin' : 'Organization'} Credentials
        </button>

        {error && (
          <div className="rounded-xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-700">
            {error}
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-xs font-bold text-slate-700 mb-1.5">Email Address</label>
            <div className="relative">
              <Mail className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder={isAdmin ? 'admin@eventsphere.io' : 'org@example.com'}
                className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-100 focus:border-indigo-500"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-bold text-slate-700 mb-1.5">Password</label>
            <div className="relative">
              <Lock className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="password"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="Enter your password"
                className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:ring-2 focus:ring-indigo-100 focus:border-indigo-500"
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={loading}
            className={`w-full py-3 rounded-xl font-bold text-white shadow-sm transition disabled:opacity-60 ${
              isAdmin ? 'bg-slate-900 hover:bg-slate-800' : 'bg-indigo-600 hover:bg-indigo-700'
            }`}
          >
            {loading ? 'Signing in...' : isAdmin ? 'Sign In as Admin' : 'Sign In'}
          </button>
        </form>

        <div className="text-center text-sm text-slate-500 space-y-2 pt-2 border-t border-slate-100">
          {!isAdmin ? (
            <>
              <p>
                New organization?{' '}
                <Link to="/signup" className="font-bold text-indigo-600 hover:underline">
                  Create an account
                </Link>
              </p>
              <p>
                <Link to="/admin/login" className="text-xs text-slate-400 hover:text-slate-600">
                  Switch to Platform Admin Login
                </Link>
              </p>
            </>
          ) : (
            <p>
              <Link to="/login" className="font-semibold text-indigo-600 hover:underline">
                Back to Organization Login
              </Link>
            </p>
          )}
        </div>
      </div>
    </div>
  );
};
