import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { MapPin, Search, X } from 'lucide-react';
import { api } from '../lib/api';
import type { EventItem } from './LandingPage';

const CATEGORIES = ['Concert', 'Technology', 'Conference', 'Sports', 'Workshop', 'Theatre', 'Entertainment', 'Festival', 'Education'];
const CITIES = ['Delhi', 'Mumbai', 'Bengaluru', 'Hyderabad', 'Chennai', 'Pune', 'Kolkata', 'Chandigarh', 'Amritsar', 'Jaipur'];

export const EventsPage: React.FC = () => {
  const { t } = useTranslation();
  const [search, setSearch] = useState('');
  const [debouncedQ, setDebouncedQ] = useState('');
  const [category, setCategory] = useState('');
  const [city, setCity] = useState('');
  const [freeOnly, setFreeOnly] = useState(false);
  const [page, setPage] = useState(0);

  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedQ(search);
      setPage(0);
    }, 300);
    return () => clearTimeout(timer);
  }, [search]);

  const { data, isLoading } = useQuery({
    queryKey: ['events-search', debouncedQ, category, city, freeOnly, page],
    queryFn: async () => {
      const params = new URLSearchParams();
      if (debouncedQ) params.set('q', debouncedQ);
      if (category) params.set('category', category);
      if (city) params.set('city', city);
      if (freeOnly) params.set('freeOnly', 'true');
      params.set('page', String(page));
      params.set('size', '9');
      const res = await api.get(`/events/search?${params.toString()}`);
      return res.data?.data;
    },
  });

  const events: EventItem[] = data?.content ?? [];
  const totalPages: number = data?.totalPages ?? 0;

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-10">
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 mb-8">
        <div>
          <h1 className="text-3xl font-bold tracking-tight">{t('nav.discover')}</h1>
          <p className="text-sm text-slate-500 mt-1">Find concerts, conferences, sports, and workshops across India.</p>
        </div>
        <div className="relative w-full md:w-96">
          <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder={t('common.searchPlaceholder')}
            className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-sm outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>
      </div>

      <div className="flex flex-wrap items-center gap-3 mb-8">
        <select
          value={category}
          onChange={(e) => { setCategory(e.target.value); setPage(0); }}
          className="px-3 py-2 rounded-lg border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-sm"
        >
          <option value="">All Categories</option>
          {CATEGORIES.map((c) => <option key={c} value={c}>{c}</option>)}
        </select>

        <select
          value={city}
          onChange={(e) => { setCity(e.target.value); setPage(0); }}
          className="px-3 py-2 rounded-lg border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-sm"
        >
          <option value="">All Cities</option>
          {CITIES.map((c) => <option key={c} value={c}>{c}</option>)}
        </select>

        <label className="inline-flex items-center gap-2 px-3 py-2 rounded-lg border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 text-sm cursor-pointer">
          <input type="checkbox" checked={freeOnly} onChange={(e) => { setFreeOnly(e.target.checked); setPage(0); }} />
          Free Events Only
        </label>

        {(category || city || freeOnly || search) && (
          <button
            onClick={() => { setSearch(''); setCategory(''); setCity(''); setFreeOnly(false); setPage(0); }}
            className="inline-flex items-center gap-1 px-3 py-2 rounded-lg text-xs font-medium text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/30"
          >
            <X className="w-3.5 h-3.5" /> Clear Filters
          </button>
        )}
      </div>

      {isLoading ? (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
          {[1, 2, 3, 4, 5, 6].map((i) => (
            <div key={i} className="h-72 rounded-2xl bg-slate-200 dark:bg-slate-800 animate-pulse" />
          ))}
        </div>
      ) : events.length === 0 ? (
        <div className="text-center py-20 border border-dashed border-slate-300 dark:border-slate-800 rounded-2xl">
          <p className="text-slate-500">{t('common.noEvents')}</p>
        </div>
      ) : (
        <>
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {events.map((evt) => (
              <Link
                key={evt.id}
                to={`/events/${evt.id}`}
                className="group rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 overflow-hidden hover:border-indigo-500/50 transition-all"
              >
                <div className="aspect-[16/10] bg-slate-100 dark:bg-slate-800 overflow-hidden relative">
                  <img src={evt.bannerUrl} alt={evt.title} className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300" />
                  <span className="absolute top-3 left-3 px-2.5 py-1 rounded-full text-xs font-semibold bg-white/90 dark:bg-slate-950/90">
                    {evt.category}
                  </span>
                </div>
                <div className="p-5">
                  <div className="text-xs font-medium text-indigo-600">{evt.eventDate} • {evt.startTime?.slice(0, 5)}</div>
                  <h3 className="mt-1 font-bold text-lg line-clamp-1">{evt.title}</h3>
                  <div className="mt-2 flex items-center gap-1.5 text-xs text-slate-500">
                    <MapPin className="w-3.5 h-3.5" />
                    <span className="line-clamp-1">{evt.venueName}, {evt.city}</span>
                  </div>
                  <div className="mt-4 pt-4 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between">
                    <span className="font-bold">{evt.ticketPrice === 0 ? t('common.free') : `₹${evt.ticketPrice.toLocaleString('en-IN')}`}</span>
                    <span className="text-xs text-slate-500">{evt.availableSeats} left</span>
                  </div>
                </div>
              </Link>
            ))}
          </div>

          {totalPages > 1 && (
            <div className="mt-10 flex justify-center gap-2">
              <button
                disabled={page === 0}
                onClick={() => setPage((p) => p - 1)}
                className="px-4 py-2 rounded-lg border border-slate-200 dark:border-slate-800 text-sm disabled:opacity-40"
              >
                Previous
              </button>
              <span className="px-4 py-2 text-sm text-slate-500">Page {page + 1} of {totalPages}</span>
              <button
                disabled={page + 1 >= totalPages}
                onClick={() => setPage((p) => p + 1)}
                className="px-4 py-2 rounded-lg border border-slate-200 dark:border-slate-800 text-sm disabled:opacity-40"
              >
                Next
              </button>
            </div>
          )}
        </>
      )}
    </div>
  );
};
