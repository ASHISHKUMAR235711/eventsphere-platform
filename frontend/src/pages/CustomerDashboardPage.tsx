import React from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Bell, Shield, Ticket } from 'lucide-react';
import { api } from '../lib/api';
import { useAuth } from '../context/AuthContext';

export const CustomerDashboardPage: React.FC = () => {
  const { user } = useAuth();
  const { data: bookingsData } = useQuery({
    queryKey: ['my-bookings-summary'],
    queryFn: async () => (await api.get('/bookings/me?size=5')).data?.data,
  });

  const { data: sessions = [] } = useQuery({
    queryKey: ['my-sessions'],
    queryFn: async () => (await api.get('/auth/sessions')).data?.data ?? [],
  });

  const { data: unreadData } = useQuery({
    queryKey: ['unread-notifications'],
    queryFn: async () => (await api.get('/notifications/unread-count')).data?.data,
  });

  const bookings = bookingsData?.content ?? [];
  const totalTickets = bookings.reduce((acc: number, b: any) => acc + (b.bookingStatus === 'CONFIRMED' ? b.ticketQuantity : 0), 0);

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 py-10 space-y-8">
      <div>
        <h1 className="text-3xl font-bold tracking-tight">Welcome back, {user?.fullName}</h1>
        <p className="text-sm text-slate-500 mt-1">Manage your upcoming events, tickets, and active sessions.</p>
      </div>

      <div className="grid grid-cols-1 sm:grid-cols-3 gap-6">
        <div className="p-6 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900">
          <div className="flex items-center justify-between text-slate-500 text-xs font-medium">
            <span>Confirmed Tickets</span>
            <Ticket className="w-4 h-4 text-indigo-600" />
          </div>
          <div className="mt-3 text-3xl font-bold">{totalTickets}</div>
        </div>
        <div className="p-6 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900">
          <div className="flex items-center justify-between text-slate-500 text-xs font-medium">
            <span>Active Sessions</span>
            <Shield className="w-4 h-4 text-emerald-600" />
          </div>
          <div className="mt-3 text-3xl font-bold">{sessions.length}</div>
        </div>
        <div className="p-6 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900">
          <div className="flex items-center justify-between text-slate-500 text-xs font-medium">
            <span>Unread Notifications</span>
            <Bell className="w-4 h-4 text-amber-500" />
          </div>
          <div className="mt-3 text-3xl font-bold">{unreadData?.count ?? 0}</div>
        </div>
      </div>

      <div className="p-6 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900">
        <div className="flex items-center justify-between mb-4">
          <h2 className="font-bold text-lg">Recent Bookings</h2>
          <Link to="/bookings" className="text-sm font-semibold text-indigo-600">View all</Link>
        </div>
        {bookings.length === 0 ? (
          <p className="text-sm text-slate-500">No bookings yet. <Link to="/events" className="text-indigo-600 font-semibold">Discover events</Link></p>
        ) : (
          <div className="divide-y divide-slate-100 dark:divide-slate-800">
            {bookings.map((b: any) => (
              <div key={b.id} className="py-3 flex items-center justify-between text-sm">
                <div>
                  <div className="font-semibold">{b.eventTitle}</div>
                  <div className="text-xs text-slate-500">{b.bookingReference} • {b.ticketQuantity} ticket(s)</div>
                </div>
                <span className="px-2.5 py-1 rounded-full text-xs font-semibold bg-slate-100 dark:bg-slate-800">
                  {b.bookingStatus}
                </span>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
};
