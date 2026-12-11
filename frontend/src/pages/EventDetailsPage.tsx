import React, { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query';
import { Calendar, CheckCircle2, Clock, MapPin, ShieldAlert, Ticket } from 'lucide-react';
import { api } from '../lib/api';
import { useAuth } from '../context/AuthContext';
import type { EventItem } from './LandingPage';

interface EventSeat {
  id: number;
  seatLabel: string;
  sectionName: string;
  price: number;
  status: 'AVAILABLE' | 'LOCKED' | 'BOOKED' | 'INACCESSIBLE';
}

export const EventDetailsPage: React.FC = () => {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const queryClient = useQueryClient();

  const [selectedSeats, setSelectedSeats] = useState<number[]>([]);
  const [quantity, setQuantity] = useState(1);
  const [reservation, setReservation] = useState<any>(null);
  const [secondsLeft, setSecondsLeft] = useState(0);
  const [errorMsg, setErrorMsg] = useState('');
  const [confirmedBooking, setConfirmedBooking] = useState<any>(null);

  const { data: event, isLoading } = useQuery<EventItem>({
    queryKey: ['event', id],
    queryFn: async () => (await api.get(`/events/${id}`)).data?.data,
  });

  const { data: seats = [] } = useQuery<EventSeat[]>({
    queryKey: ['event-seats', id],
    enabled: Boolean(event?.assignedSeating),
    queryFn: async () => (await api.get(`/events/${id}/seats`)).data?.data ?? [],
  });

  useEffect(() => {
    if (!reservation?.expiresAt) return;
    const update = () => {
      const diff = Math.max(0, Math.floor((new Date(reservation.expiresAt).getTime() - Date.now()) / 1000));
      setSecondsLeft(diff);
    };
    update();
    const timer = setInterval(update, 1000);
    return () => clearInterval(timer);
  }, [reservation]);

  const reserveMutation = useMutation({
    mutationFn: async () => {
      const payload = event?.assignedSeating
        ? { eventId: Number(id), seatIds: selectedSeats }
        : { eventId: Number(id), ticketQuantity: quantity };
      return (await api.post('/reservations', payload)).data?.data;
    },
    onSuccess: (data) => {
      setErrorMsg('');
      setReservation(data);
      queryClient.invalidateQueries({ queryKey: ['event-seats', id] });
    },
    onError: (err: any) => {
      setErrorMsg(err.response?.data?.message || 'Could not reserve seats');
    },
  });

  const checkoutMutation = useMutation({
    mutationFn: async () => {
      const bookingRes = await api.post(`/events/${id}/book`, { reservationId: reservation.id });
      const booking = bookingRes.data?.data;
      const payRes = await api.post(`/payments/${booking.id}/simulate-success`);
      return payRes.data?.data;
    },
    onSuccess: (data) => {
      setConfirmedBooking(data);
      setReservation(null);
      queryClient.invalidateQueries({ queryKey: ['event', id] });
      queryClient.invalidateQueries({ queryKey: ['event-seats', id] });
    },
    onError: (err: any) => {
      setErrorMsg(err.response?.data?.message || 'Payment failed');
    },
  });

  if (isLoading || !event) {
    return <div className="max-w-5xl mx-auto p-8 animate-pulse h-96 bg-slate-200 dark:bg-slate-800 rounded-2xl mt-8" />;
  }

  const toggleSeat = (seatId: number) => {
    setSelectedSeats((prev) => (prev.includes(seatId) ? prev.filter((s) => s !== seatId) : [...prev, seatId]));
  };

  return (
    <div className="max-w-6xl mx-auto px-4 sm:px-6 py-10">
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-8">
        <div className="lg:col-span-2 space-y-6">
          <div className="aspect-[16/9] rounded-2xl overflow-hidden bg-slate-100 dark:bg-slate-800">
            <img src={event.bannerUrl} alt={event.title} className="w-full h-full object-cover" />
          </div>

          <div>
            <span className="px-3 py-1 rounded-full text-xs font-semibold bg-indigo-50 dark:bg-indigo-950 text-indigo-600">
              {event.category} • {event.eventCode}
            </span>
            <h1 className="mt-3 text-3xl font-bold tracking-tight">{event.title}</h1>
            <div className="mt-4 flex flex-wrap gap-5 text-sm text-slate-600 dark:text-slate-400">
              <span className="flex items-center gap-1.5"><Calendar className="w-4 h-4" /> {event.eventDate} • {event.startTime?.slice(0, 5)}</span>
              <span className="flex items-center gap-1.5"><MapPin className="w-4 h-4" /> {event.venueName}, {event.city}</span>
            </div>
            <p className="mt-6 text-slate-600 dark:text-slate-300 leading-relaxed">{event.description}</p>
          </div>

          {event.assignedSeating && seats.length > 0 && !confirmedBooking && (
            <div className="p-6 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900">
              <h2 className="font-bold text-lg mb-4">Select Your Seats</h2>
              <div className="flex flex-wrap gap-4 text-xs mb-5">
                <span className="flex items-center gap-1.5"><span className="w-3 h-3 rounded bg-emerald-500 inline-block" /> Available</span>
                <span className="flex items-center gap-1.5"><span className="w-3 h-3 rounded bg-indigo-600 inline-block" /> Selected</span>
                <span className="flex items-center gap-1.5"><span className="w-3 h-3 rounded bg-amber-400 inline-block" /> Locked</span>
                <span className="flex items-center gap-1.5"><span className="w-3 h-3 rounded bg-slate-400 inline-block" /> Booked</span>
              </div>
              <div className="grid grid-cols-5 sm:grid-cols-10 gap-2">
                {seats.map((seat) => {
                  const isSelected = selectedSeats.includes(seat.id);
                  const disabled = seat.status !== 'AVAILABLE';
                  let cls = 'bg-emerald-50 text-emerald-700 border-emerald-200 hover:bg-emerald-100';
                  if (isSelected) cls = 'bg-indigo-600 text-white border-indigo-600';
                  else if (seat.status === 'LOCKED') cls = 'bg-amber-100 text-amber-800 border-amber-300 cursor-not-allowed';
                  else if (seat.status === 'BOOKED') cls = 'bg-slate-200 text-slate-500 border-slate-300 cursor-not-allowed';

                  return (
                    <button
                      key={seat.id}
                      disabled={disabled || Boolean(reservation)}
                      onClick={() => toggleSeat(seat.id)}
                      title={`${seat.sectionName} - ₹${seat.price}`}
                      className={`py-2 px-1 rounded-lg border text-[11px] font-semibold transition-colors ${cls}`}
                    >
                      {seat.seatLabel}
                    </button>
                  );
                })}
              </div>
            </div>
          )}
        </div>

        <div className="lg:col-span-1">
          <div className="sticky top-24 p-6 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 space-y-5">
            {confirmedBooking ? (
              <div className="text-center space-y-4">
                <CheckCircle2 className="w-12 h-12 text-emerald-500 mx-auto" />
                <h3 className="text-xl font-bold">Booking Confirmed!</h3>
                <p className="text-sm text-slate-500">Reference: <span className="font-mono font-bold text-slate-900 dark:text-white">{confirmedBooking.bookingReference}</span></p>
                <button
                  onClick={() => navigate('/bookings')}
                  className="w-full py-2.5 rounded-xl bg-indigo-600 text-white font-semibold hover:bg-indigo-700"
                >
                  View My Bookings & E-Ticket
                </button>
              </div>
            ) : (
              <>
                <div className="flex items-center justify-between">
                  <span className="text-sm text-slate-500">Ticket Price</span>
                  <span className="text-2xl font-bold">
                    {event.ticketPrice === 0 ? 'Free' : `₹${event.ticketPrice.toLocaleString('en-IN')}`}
                  </span>
                </div>

                {!event.assignedSeating && !reservation && (
                  <div>
                    <label className="block text-xs font-medium text-slate-500 mb-1.5">Ticket Quantity</label>
                    <input
                      type="number"
                      min={1}
                      max={Math.min(10, event.availableSeats)}
                      value={quantity}
                      onChange={(e) => setQuantity(Math.max(1, Number(e.target.value)))}
                      className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent"
                    />
                  </div>
                )}

                {errorMsg && (
                  <div className="p-3 rounded-xl bg-rose-50 dark:bg-rose-950/40 text-rose-600 text-xs flex items-center gap-2">
                    <ShieldAlert className="w-4 h-4 shrink-0" />
                    {errorMsg}
                  </div>
                )}

                {reservation ? (
                  <div className="space-y-4">
                    <div className="p-4 rounded-xl bg-amber-50 dark:bg-amber-950/30 border border-amber-200 dark:border-amber-800 flex items-center justify-between">
                      <span className="text-xs font-semibold text-amber-800 dark:text-amber-300 flex items-center gap-1.5">
                        <Clock className="w-4 h-4" /> Seats Locked
                      </span>
                      <span className="font-mono font-bold text-amber-900 dark:text-amber-200">
                        {Math.floor(secondsLeft / 60)}:{String(secondsLeft % 60).padStart(2, '0')}
                      </span>
                    </div>
                    <div className="text-sm flex justify-between">
                      <span className="text-slate-500">Total Amount</span>
                      <span className="font-bold">₹{reservation.totalAmount}</span>
                    </div>
                    <button
                      disabled={checkoutMutation.isPending || secondsLeft === 0}
                      onClick={() => checkoutMutation.mutate()}
                      className="w-full py-3 rounded-xl bg-emerald-600 text-white font-semibold hover:bg-emerald-700 disabled:opacity-50"
                    >
                      {checkoutMutation.isPending ? 'Processing...' : 'Complete Simulated Payment'}
                    </button>
                  </div>
                ) : (
                  <button
                    disabled={reserveMutation.isPending || (event.assignedSeating && selectedSeats.length === 0)}
                    onClick={() => {
                      if (!user) return navigate('/login');
                      reserveMutation.mutate();
                    }}
                    className="w-full py-3 rounded-xl bg-indigo-600 text-white font-semibold hover:bg-indigo-700 disabled:opacity-50 flex items-center justify-center gap-2"
                  >
                    <Ticket className="w-4 h-4" />
                    {reserveMutation.isPending ? 'Locking Seats...' : 'Reserve & Proceed to Checkout'}
                  </button>
                )}
              </>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
