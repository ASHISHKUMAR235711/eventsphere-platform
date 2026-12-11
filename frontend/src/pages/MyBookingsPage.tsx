import React from 'react';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { Download, XCircle } from 'lucide-react';
import { api } from '../lib/api';

export const MyBookingsPage: React.FC = () => {
  const queryClient = useQueryClient();
  const { data, isLoading } = useQuery({
    queryKey: ['my-bookings'],
    queryFn: async () => (await api.get('/bookings/me?size=20')).data?.data,
  });

  const cancelMutation = useMutation({
    mutationFn: async (id: number) => api.post(`/bookings/${id}/cancel`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['my-bookings'] }),
  });

  const downloadPdf = async (id: number) => {
    const res = await api.get(`/bookings/${id}/ticket`, { responseType: 'blob' });
    const url = window.URL.createObjectURL(new Blob([res.data]));
    const a = document.createElement('a');
    a.href = url;
    a.download = `eventsphere-ticket-${id}.pdf`;
    a.click();
  };

  const bookings = data?.content ?? [];

  return (
    <div className="max-w-5xl mx-auto px-4 sm:px-6 py-10">
      <h1 className="text-3xl font-bold tracking-tight mb-6">My Bookings</h1>
      {isLoading ? (
        <div className="h-48 rounded-2xl bg-slate-200 dark:bg-slate-800 animate-pulse" />
      ) : bookings.length === 0 ? (
        <div className="p-12 text-center border border-dashed border-slate-300 dark:border-slate-800 rounded-2xl text-slate-500">
          You have no bookings yet.
        </div>
      ) : (
        <div className="space-y-4">
          {bookings.map((b: any) => (
            <div key={b.id} className="p-5 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
              <div>
                <div className="text-xs font-mono text-indigo-600">{b.bookingReference}</div>
                <h3 className="font-bold text-lg">{b.eventTitle}</h3>
                <p className="text-xs text-slate-500 mt-1">
                  {b.ticketQuantity} ticket(s) • ₹{b.totalAmount} • Status: <span className="font-semibold">{b.bookingStatus}</span>
                </p>
              </div>
              <div className="flex items-center gap-2">
                {b.bookingStatus === 'CONFIRMED' && (
                  <>
                    <button
                      onClick={() => downloadPdf(b.id)}
                      className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold hover:bg-slate-50 dark:hover:bg-slate-800"
                    >
                      <Download className="w-3.5 h-3.5" /> E-Ticket PDF
                    </button>
                    <button
                      onClick={() => cancelMutation.mutate(b.id)}
                      disabled={cancelMutation.isPending}
                      className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl text-rose-600 border border-rose-200 dark:border-rose-900 text-xs font-semibold hover:bg-rose-50 dark:hover:bg-rose-950/30"
                    >
                      <XCircle className="w-3.5 h-3.5" /> Cancel
                    </button>
                  </>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
};
