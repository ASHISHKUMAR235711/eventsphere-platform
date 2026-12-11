import React from 'react';
import { Link } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useQuery } from '@tanstack/react-query';
import { ArrowRight, Calendar, MapPin, ShieldCheck, Sparkles, Timer } from 'lucide-react';
import { motion } from 'framer-motion';
import { api } from '../lib/api';

export interface EventItem {
  id: number;
  eventCode: string;
  title: string;
  description: string;
  category: string;
  venueName: string;
  city: string;
  state: string;
  eventDate: string;
  startTime: string;
  ticketPrice: number;
  totalSeats: number;
  availableSeats: number;
  bannerUrl: string;
  assignedSeating: boolean;
  status: string;
  featured: boolean;
}

export const LandingPage: React.FC = () => {
  const { t } = useTranslation();
  const { data: events = [], isLoading } = useQuery<EventItem[]>({
    queryKey: ['featured-events'],
    queryFn: async () => {
      const res = await api.get('/events?size=6');
      return res.data?.data?.content ?? [];
    },
  });

  return (
    <div>
      <section className="relative overflow-hidden border-b border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-950">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 py-20 lg:py-28">
          <motion.div
            initial={{ opacity: 0, y: 16 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.45 }}
            className="max-w-3xl"
          >
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-indigo-50 dark:bg-indigo-950/50 text-indigo-700 dark:text-indigo-300 text-xs font-semibold mb-6">
              <Sparkles className="w-3.5 h-3.5" />
              {t('tagline')}
            </div>
            <h1 className="text-4xl sm:text-5xl lg:text-6xl font-extrabold tracking-tight text-slate-900 dark:text-white leading-[1.1]">
              {t('hero.title')}
            </h1>
            <p className="mt-6 text-lg text-slate-600 dark:text-slate-400 leading-relaxed max-w-2xl">
              {t('hero.subtitle')}
            </p>
            <div className="mt-8 flex flex-wrap gap-4">
              <Link
                to="/events"
                className="inline-flex items-center gap-2 px-6 py-3 rounded-xl bg-indigo-600 text-white font-semibold hover:bg-indigo-700 transition-colors"
              >
                {t('hero.cta')}
                <ArrowRight className="w-4 h-4" />
              </Link>
              <Link
                to="/register"
                className="inline-flex items-center gap-2 px-6 py-3 rounded-xl border border-slate-300 dark:border-slate-700 font-semibold hover:bg-slate-50 dark:hover:bg-slate-900 transition-colors"
              >
                {t('nav.register')}
              </Link>
            </div>
          </motion.div>

          <div className="mt-14 grid grid-cols-1 sm:grid-cols-3 gap-6 pt-10 border-t border-slate-200 dark:border-slate-800">
            <div className="flex items-start gap-3">
              <Timer className="w-5 h-5 text-indigo-600 mt-0.5" />
              <div>
                <h3 className="font-semibold text-sm">5-Minute Seat Locking</h3>
                <p className="text-xs text-slate-500 mt-1">Redis-backed atomic reservations prevent double-booking.</p>
              </div>
            </div>
            <div className="flex items-start gap-3">
              <ShieldCheck className="w-5 h-5 text-indigo-600 mt-0.5" />
              <div>
                <h3 className="font-semibold text-sm">Enterprise Security</h3>
                <p className="text-xs text-slate-500 mt-1">Rotating refresh tokens, session limits, and audit trails.</p>
              </div>
            </div>
            <div className="flex items-start gap-3">
              <Calendar className="w-5 h-5 text-indigo-600 mt-0.5" />
              <div>
                <h3 className="font-semibold text-sm">Instant QR E-Tickets</h3>
                <p className="text-xs text-slate-500 mt-1">Downloadable PDF passes with verifiable QR codes.</p>
              </div>
            </div>
          </div>
        </div>
      </section>

      <section className="max-w-7xl mx-auto px-4 sm:px-6 py-16">
        <div className="flex items-center justify-between mb-8">
          <h2 className="text-2xl font-bold tracking-tight">Upcoming Experiences</h2>
          <Link to="/events" className="text-sm font-semibold text-indigo-600 hover:text-indigo-700 flex items-center gap-1">
            View all <ArrowRight className="w-4 h-4" />
          </Link>
        </div>

        {isLoading ? (
          <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
            {[1, 2, 3].map((i) => (
              <div key={i} className="h-80 rounded-2xl bg-slate-200 dark:bg-slate-800 animate-pulse" />
            ))}
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {events.map((evt) => (
              <Link
                key={evt.id}
                to={`/events/${evt.id}`}
                className="group rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 overflow-hidden hover:border-indigo-500/50 transition-all"
              >
                <div className="aspect-[16/10] overflow-hidden bg-slate-100 dark:bg-slate-800 relative">
                  <img
                    src={evt.bannerUrl || 'https://images.unsplash.com/photo-1540039155733-5bb30b53aa14?auto=format&fit=crop&w=800&q=80'}
                    alt={evt.title}
                    className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
                  />
                  <span className="absolute top-3 left-3 px-2.5 py-1 rounded-full text-xs font-semibold bg-white/90 dark:bg-slate-950/90 text-slate-900 dark:text-white">
                    {evt.category}
                  </span>
                </div>
                <div className="p-5">
                  <div className="text-xs font-medium text-indigo-600 dark:text-indigo-400">
                    {evt.eventDate} • {evt.startTime?.slice(0, 5)}
                  </div>
                  <h3 className="mt-1.5 font-bold text-lg line-clamp-1 group-hover:text-indigo-600 transition-colors">
                    {evt.title}
                  </h3>
                  <div className="mt-2 flex items-center gap-1.5 text-xs text-slate-500">
                    <MapPin className="w-3.5 h-3.5" />
                    <span className="line-clamp-1">{evt.venueName}, {evt.city}</span>
                  </div>
                  <div className="mt-4 pt-4 border-t border-slate-100 dark:border-slate-800 flex items-center justify-between">
                    <span className="font-bold text-base">
                      {evt.ticketPrice === 0 ? t('common.free') : `₹${evt.ticketPrice.toLocaleString('en-IN')}`}
                    </span>
                    <span className="text-xs text-slate-500">{evt.availableSeats} seats left</span>
                  </div>
                </div>
              </Link>
            ))}
          </div>
        )}
      </section>
    </div>
  );
};
