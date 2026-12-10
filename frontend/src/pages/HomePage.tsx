import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Calendar, MapPin, Search, Sparkles, ArrowRight, Users, Layers } from 'lucide-react';
import { api } from '../api/client';
import type { EventSummary, PageResponse } from '../types';
import { CardSkeleton, EmptyState } from '../components/common/UiStates';
import { formatDateReadable } from '../utils/validation';

const CATEGORIES = ['All', 'Technology & Engineering', 'Hackathon', 'Workshop', 'Business & Startup', 'Design & Creative', 'Cultural & Campus'];

export const HomePage: React.FC = () => {
  const [events, setEvents] = useState<EventSummary[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [category, setCategory] = useState('All');

  const fetchEvents = async (q: string, cat: string) => {
    setLoading(true);
    try {
      const res = await api.get<PageResponse<EventSummary>>('/api/public/events', {
        params: { search: q || undefined, category: cat !== 'All' ? cat : undefined, size: 12 },
      });
      setEvents(res.data.content || []);
    } catch {
      setEvents([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchEvents(search, category);
  }, [category]);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    fetchEvents(search, category);
  };

  return (
    <div className="min-h-screen bg-slate-50">
      {/* Hero */}
      <section className="relative overflow-hidden bg-slate-950 text-white py-16 sm:py-24 px-4 sm:px-6 lg:px-8">
        <div className="absolute inset-0 bg-[radial-gradient(circle_at_top_right,_rgba(79,70,229,0.38),_transparent_50%),radial-gradient(circle_at_bottom_left,_rgba(6,182,212,0.28),_transparent_50%)]" />
        <div className="relative max-w-7xl mx-auto grid grid-cols-1 lg:grid-cols-12 gap-10 items-center">
          <div className="lg:col-span-7 space-y-6">
            <div className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-indigo-500/20 border border-indigo-400/30 text-indigo-200 text-xs font-bold uppercase tracking-wider">
              <Sparkles className="w-3.5 h-3.5" />
              Microservices • Kafka • React • MySQL
            </div>
            <h1 className="text-4xl sm:text-5xl lg:text-6xl font-extrabold tracking-tight leading-tight">
              Launch Stunning Event Pages &amp; Collect Registrations in Minutes
            </h1>
            <p className="text-lg text-slate-300 max-w-2xl">
              No-code landing page builder, dynamic participant forms, real-time seat capacity, QR code passes, and instant email confirmations.
            </p>
            <div className="flex flex-wrap gap-3 pt-2">
              <Link
                to="/signup"
                className="inline-flex items-center gap-2 px-6 py-3.5 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white font-bold shadow-lg shadow-indigo-600/30 transition"
              >
                Host Your Event Free
                <ArrowRight className="w-4 h-4" />
              </Link>
              <Link
                to="/event/techfest-2027"
                className="inline-flex items-center gap-2 px-6 py-3.5 rounded-xl bg-white/10 hover:bg-white/20 text-white font-semibold border border-white/15 transition"
              >
                View Live Demo Event
              </Link>
            </div>
          </div>

          <div className="lg:col-span-5 grid grid-cols-2 gap-4">
            <div className="rounded-2xl bg-white/5 border border-white/10 p-5 space-y-2 backdrop-blur">
              <Layers className="w-6 h-6 text-cyan-400" />
              <div className="font-bold text-base">3 Page Templates</div>
              <p className="text-xs text-slate-400">Drag-and-drop 7 customizable sections with live split preview.</p>
            </div>
            <div className="rounded-2xl bg-white/5 border border-white/10 p-5 space-y-2 backdrop-blur">
              <Users className="w-6 h-6 text-indigo-400" />
              <div className="font-bold text-base">Dynamic Forms</div>
              <p className="text-xs text-slate-400">10 field types including file uploads &amp; server-side validation.</p>
            </div>
            <div className="rounded-2xl bg-white/5 border border-white/10 p-5 space-y-2 backdrop-blur col-span-2">
              <div className="flex items-center justify-between">
                <span className="text-xs font-bold uppercase tracking-wider text-emerald-400">Concurrency Safe</span>
                <span className="text-xs text-slate-400">Kafka Async Email + QR Pass</span>
              </div>
              <div className="font-bold text-sm">Atomic ticket seat reservation + instant downloadable QR pass</div>
            </div>
          </div>
        </div>
      </section>

      {/* Public Events Directory */}
      <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-12 space-y-8">
        <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
          <div>
            <h2 className="text-2xl sm:text-3xl font-extrabold text-slate-900">Upcoming Published Events</h2>
            <p className="text-sm text-slate-500 mt-1">Open any event page to register without logging in.</p>
          </div>

          <form onSubmit={handleSearch} className="flex gap-2 w-full md:w-96">
            <div className="relative flex-1">
              <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search events or organizers..."
                className="w-full pl-10 pr-4 py-2.5 rounded-xl border border-slate-300 bg-white text-sm focus:outline-none focus:ring-2 focus:ring-indigo-100 focus:border-indigo-500"
              />
            </div>
            <button
              type="submit"
              className="px-4 py-2.5 rounded-xl bg-slate-900 hover:bg-slate-800 text-white text-sm font-semibold"
            >
              Search
            </button>
          </form>
        </div>

        {/* Category Filter Pills */}
        <div className="flex flex-wrap gap-2">
          {CATEGORIES.map((cat) => (
            <button
              key={cat}
              onClick={() => setCategory(cat)}
              className={`px-3.5 py-1.5 rounded-full text-xs font-semibold border transition ${
                category === cat
                  ? 'bg-indigo-600 text-white border-indigo-600'
                  : 'bg-white text-slate-600 border-slate-200 hover:border-slate-300'
              }`}
            >
              {cat}
            </button>
          ))}
        </div>

        {loading ? (
          <CardSkeleton count={3} />
        ) : events.length === 0 ? (
          <EmptyState
            icon={<Calendar className="w-6 h-6" />}
            title="No published events match your filter"
            description="Try clearing your search or create an organization account to publish the next big event."
            action={
              <Link
                to="/signup"
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-indigo-600 text-white text-sm font-semibold"
              >
                Create Organization &amp; Event
              </Link>
            }
          />
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {events.map((ev) => (
              <Link
                key={ev.id}
                to={`/event/${ev.slug}`}
                className="group bg-white rounded-2xl border border-slate-200 overflow-hidden shadow-sm hover:shadow-xl hover:-translate-y-0.5 transition flex flex-col"
              >
                <div className="h-44 bg-gradient-to-br from-indigo-600 via-indigo-700 to-cyan-600 relative overflow-hidden">
                  {ev.bannerUrl && (
                    <img src={ev.bannerUrl} alt={ev.title} className="w-full h-full object-cover group-hover:scale-105 transition duration-300" />
                  )}
                  <div className="absolute top-3 left-3 flex gap-2">
                    <span className="px-2.5 py-1 rounded-full bg-white/90 text-slate-900 text-[11px] font-bold">
                      {ev.category}
                    </span>
                    <span className="px-2.5 py-1 rounded-full bg-slate-900/75 text-white text-[11px] font-semibold">
                      {ev.mode}
                    </span>
                  </div>
                </div>

                <div className="p-5 flex-1 flex flex-col justify-between space-y-4">
                  <div className="space-y-2">
                    <div className="text-xs font-semibold text-indigo-600">{ev.organizationName}</div>
                    <h3 className="font-bold text-lg text-slate-900 group-hover:text-indigo-600 transition line-clamp-2">
                      {ev.title}
                    </h3>
                    <p className="text-sm text-slate-500 line-clamp-2">{ev.description}</p>
                  </div>

                  <div className="pt-3 border-t border-slate-100 space-y-1.5 text-xs text-slate-600">
                    <div className="flex items-center gap-2">
                      <Calendar className="w-3.5 h-3.5 text-slate-400" />
                      <span>{formatDateReadable(ev.eventDate)} • {ev.startTime?.slice(0, 5)}</span>
                    </div>
                    <div className="flex items-center gap-2">
                      <MapPin className="w-3.5 h-3.5 text-slate-400" />
                      <span className="truncate">{ev.venueLocation}</span>
                    </div>
                    <div className="pt-2 flex items-center justify-between">
                      <span className={`font-bold ${ev.registrationOpen ? 'text-emerald-600' : 'text-amber-600'}`}>
                        {ev.registrationOpen ? 'Open • Free' : ev.registrationClosedReason || 'Closed'}
                      </span>
                      <span className="font-bold text-indigo-600 inline-flex items-center gap-1">
                        View &amp; Register <ArrowRight className="w-3.5 h-3.5" />
                      </span>
                    </div>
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
