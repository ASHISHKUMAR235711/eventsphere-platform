import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { Calendar, Globe, LogOut, Moon, Sun, Ticket, User } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export const Navbar: React.FC = () => {
  const { t, i18n } = useTranslation();
  const { user, logout, hasRole, inactivityWarning, extendActivity } = useAuth();
  const navigate = useNavigate();
  const [dark, setDark] = useState(() => localStorage.getItem('es_theme') === 'dark');

  useEffect(() => {
    document.documentElement.classList.toggle('dark', dark);
    localStorage.setItem('es_theme', dark ? 'dark' : 'light');
  }, [dark]);

  const changeLang = (lng: string) => {
    i18n.changeLanguage(lng);
    localStorage.setItem('es_lang', lng);
  };

  return (
    <>
      {inactivityWarning && (
        <div className="bg-amber-500 text-slate-950 px-4 py-2 text-sm font-medium flex items-center justify-center gap-4">
          <span>Your session will expire in 2 minutes due to inactivity.</span>
          <button
            onClick={extendActivity}
            className="bg-slate-950 text-white px-3 py-1 rounded-md text-xs font-semibold hover:bg-slate-800"
          >
            Extend Session
          </button>
        </div>
      )}
      <header className="sticky top-0 z-40 border-b border-slate-200/80 dark:border-slate-800/80 bg-white/90 dark:bg-slate-950/90 backdrop-blur-md">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 h-16 flex items-center justify-between">
          <Link to="/" className="flex items-center gap-2.5">
            <div className="w-9 h-9 rounded-xl bg-indigo-600 text-white flex items-center justify-center">
              <Ticket className="w-5 h-5" />
            </div>
            <div>
              <span className="font-bold text-lg tracking-tight text-slate-900 dark:text-white">
                {t('brand')}
              </span>
            </div>
          </Link>

          <nav className="hidden md:flex items-center gap-6 text-sm font-medium text-slate-600 dark:text-slate-300">
            <Link to="/events" className="hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors">
              {t('nav.discover')}
            </Link>
            {user && (
              <>
                <Link to="/dashboard" className="hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors">
                  {t('nav.dashboard')}
                </Link>
                <Link to="/bookings" className="hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors">
                  {t('nav.myBookings')}
                </Link>
              </>
            )}
            {(hasRole('EVENT_MANAGER') || hasRole('SUPER_ADMIN')) && (
              <Link to="/manager" className="hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors">
                {t('nav.manager')}
              </Link>
            )}
            {hasRole('SUPER_ADMIN') && (
              <Link to="/admin" className="hover:text-indigo-600 dark:hover:text-indigo-400 transition-colors">
                {t('nav.admin')}
              </Link>
            )}
          </nav>

          <div className="flex items-center gap-3">
            <div className="flex items-center gap-1 border border-slate-200 dark:border-slate-800 rounded-lg px-2 py-1 text-xs">
              <Globe className="w-3.5 h-3.5 text-slate-500" />
              <select
                aria-label="Language"
                value={i18n.language}
                onChange={(e) => changeLang(e.target.value)}
                className="bg-transparent outline-none cursor-pointer font-medium"
              >
                <option value="en">EN</option>
                <option value="hi">HI</option>
                <option value="pa">PA</option>
              </select>
            </div>

            <button
              aria-label="Toggle theme"
              onClick={() => setDark(!dark)}
              className="p-2 rounded-lg border border-slate-200 dark:border-slate-800 hover:bg-slate-100 dark:hover:bg-slate-900 transition-colors"
            >
              {dark ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
            </button>

            {user ? (
              <div className="flex items-center gap-2">
                <Link
                  to="/dashboard"
                  className="hidden sm:flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-slate-100 dark:bg-slate-900 text-xs font-medium"
                >
                  <User className="w-3.5 h-3.5" />
                  {user.fullName.split(' ')[0]}
                </Link>
                <button
                  onClick={async () => {
                    await logout();
                    navigate('/login');
                  }}
                  className="p-2 rounded-lg text-slate-600 hover:text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/30 transition-colors"
                  title={t('nav.logout')}
                >
                  <LogOut className="w-4 h-4" />
                </button>
              </div>
            ) : (
              <div className="flex items-center gap-2">
                <Link
                  to="/login"
                  className="px-3 py-1.5 text-sm font-medium text-slate-700 dark:text-slate-200 hover:text-indigo-600"
                >
                  {t('nav.login')}
                </Link>
                <Link
                  to="/register"
                  className="px-4 py-1.5 rounded-lg bg-indigo-600 text-white text-sm font-medium hover:bg-indigo-700 transition-colors"
                >
                  {t('nav.register')}
                </Link>
              </div>
            )}
          </div>
        </div>
      </header>
    </>
  );
};
