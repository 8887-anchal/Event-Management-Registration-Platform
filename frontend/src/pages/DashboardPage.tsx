import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { CalendarDays, ExternalLink, Plus, Settings, Ticket, Users, Sparkles } from 'lucide-react';
import { api, getErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import type { EventSummary, OrgDashboardData, RegistrationRecord } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { EmptyState, PageLoader } from '../components/common/UiStates';
import { formatDateReadable } from '../utils/validation';

export const DashboardPage: React.FC = () => {
  const { organization } = useAuth();
  const { showToast } = useToast();

  const [dashboard, setDashboard] = useState<OrgDashboardData | null>(null);
  const [recentRegs, setRecentRegs] = useState<RegistrationRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [tab, setTab] = useState<'upcoming' | 'past'>('upcoming');

  const loadData = async () => {
    setLoading(true);
    try {
      const [dashRes, regRes] = await Promise.all([
        api.get<OrgDashboardData>('/api/events/dashboard'),
        api.get<RegistrationRecord[]>('/api/registrations/recent').catch(() => ({ data: [] })),
      ]);
      setDashboard(dashRes.data);
      setRecentRegs(regRes.data || []);
    } catch (err) {
      showToast(getErrorMessage(err, 'Failed to load dashboard'), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  if (loading) return <PageLoader message="Loading organization dashboard..." />;

  const displayedEvents: EventSummary[] =
    tab === 'upcoming' ? dashboard?.upcomingEvents || [] : dashboard?.pastEvents || [];

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 bg-white border border-slate-200 rounded-3xl p-6 shadow-sm">
        <div className="flex items-center gap-4">
          {organization?.logoUrl ? (
            <img src={organization.logoUrl} alt={organization.name} className="w-14 h-14 rounded-2xl object-cover border border-slate-200" />
          ) : (
            <div className="w-14 h-14 rounded-2xl bg-indigo-600 text-white font-bold text-xl flex items-center justify-center">
              {(organization?.name || 'O').slice(0, 2).toUpperCase()}
            </div>
          )}
          <div>
            <h1 className="text-2xl font-extrabold text-slate-900">{organization?.name}</h1>
            <p className="text-sm text-slate-500">{organization?.email} • Organization Dashboard</p>
          </div>
        </div>
        <Link
          to="/events/new"
          className="inline-flex items-center justify-center gap-2 px-5 py-3 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-bold shadow-sm transition"
        >
          <Plus className="w-4 h-4" />
          Create New Event
        </Link>
      </div>

      {/* Metrics */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-5">
        <div className="bg-white border border-slate-200 rounded-2xl p-5 flex items-center gap-4 shadow-sm">
          <div className="w-12 h-12 rounded-2xl bg-indigo-50 text-indigo-600 flex items-center justify-center">
            <CalendarDays className="w-6 h-6" />
          </div>
          <div>
            <div className="text-xs font-semibold uppercase tracking-wider text-slate-500">Total Events Created</div>
            <div className="text-3xl font-extrabold text-slate-900">{dashboard?.totalEvents ?? 0}</div>
          </div>
        </div>

        <div className="bg-white border border-slate-200 rounded-2xl p-5 flex items-center gap-4 shadow-sm">
          <div className="w-12 h-12 rounded-2xl bg-emerald-50 text-emerald-600 flex items-center justify-center">
            <Sparkles className="w-6 h-6" />
          </div>
          <div>
            <div className="text-xs font-semibold uppercase tracking-wider text-slate-500">Total Active Events</div>
            <div className="text-3xl font-extrabold text-slate-900">{dashboard?.activeEvents ?? 0}</div>
          </div>
        </div>

        <div className="bg-white border border-slate-200 rounded-2xl p-5 flex items-center gap-4 shadow-sm">
          <div className="w-12 h-12 rounded-2xl bg-cyan-50 text-cyan-600 flex items-center justify-center">
            <Users className="w-6 h-6" />
          </div>
          <div>
            <div className="text-xs font-semibold uppercase tracking-wider text-slate-500">Total Registrations</div>
            <div className="text-3xl font-extrabold text-slate-900">{dashboard?.totalRegistrations ?? 0}</div>
          </div>
        </div>
      </div>

      {/* Events & Recent Registrations */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-8">
        <div className="lg:col-span-8 space-y-4">
          <div className="flex items-center justify-between">
            <div className="inline-flex rounded-xl bg-slate-200/70 p-1">
              <button
                onClick={() => setTab('upcoming')}
                className={`px-4 py-1.5 rounded-lg text-xs font-bold transition ${
                  tab === 'upcoming' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600'
                }`}
              >
                Upcoming Events ({dashboard?.upcomingEvents.length ?? 0})
              </button>
              <button
                onClick={() => setTab('past')}
                className={`px-4 py-1.5 rounded-lg text-xs font-bold transition ${
                  tab === 'past' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600'
                }`}
              >
                Past Events ({dashboard?.pastEvents.length ?? 0})
              </button>
            </div>
          </div>

          {displayedEvents.length === 0 ? (
            <EmptyState
              icon={<CalendarDays className="w-6 h-6" />}
              title={`No ${tab} events yet`}
              description="Create your first event, design its landing page without code, and publish your registration link."
              action={
                <Link
                  to="/events/new"
                  className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-indigo-600 text-white text-sm font-semibold"
                >
                  <Plus className="w-4 h-4" /> Create Event
                </Link>
              }
            />
          ) : (
            <div className="space-y-4">
              {displayedEvents.map((ev) => (
                <div
                  key={ev.id}
                  className="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm flex flex-col sm:flex-row sm:items-center justify-between gap-4 hover:border-indigo-200 transition"
                >
                  <div className="space-y-1.5">
                    <div className="flex flex-wrap items-center gap-2">
                      <StatusBadge status={ev.status} />
                      <span className="text-xs font-semibold text-slate-500">{ev.category}</span>
                    </div>
                    <h3 className="text-lg font-bold text-slate-900">{ev.title}</h3>
                    <div className="text-xs text-slate-500 flex flex-wrap gap-3">
                      <span>{formatDateReadable(ev.eventDate)}</span>
                      <span>• {ev.mode}</span>
                      <span>• {ev.totalRegistrations} registrations</span>
                    </div>
                  </div>

                  <div className="flex flex-wrap items-center gap-2 shrink-0">
                    {ev.status === 'PUBLISHED' && (
                      <Link
                        to={`/event/${ev.slug}`}
                        target="_blank"
                        className="inline-flex items-center gap-1.5 px-3 py-2 rounded-xl border border-slate-200 text-xs font-semibold text-slate-700 hover:bg-slate-50"
                      >
                        <ExternalLink className="w-3.5 h-3.5" />
                        Public Page
                      </Link>
                    )}
                    <Link
                      to={`/events/${ev.id}/manage`}
                      className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-slate-900 hover:bg-indigo-600 text-white text-xs font-bold transition"
                    >
                      <Settings className="w-3.5 h-3.5" />
                      Manage &amp; Builder
                    </Link>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Recent Registrations */}
        <div className="lg:col-span-4 space-y-4">
          <h2 className="text-base font-extrabold text-slate-900 flex items-center gap-2">
            <Ticket className="w-4 h-4 text-indigo-600" />
            Recent Registrations
          </h2>
          <div className="bg-white border border-slate-200 rounded-2xl divide-y divide-slate-100 shadow-sm">
            {recentRegs.length === 0 ? (
              <div className="p-6 text-center text-sm text-slate-500">
                No participant registrations yet. Publish an event and share its public link!
              </div>
            ) : (
              recentRegs.map((reg) => (
                <div key={reg.id} className="p-4 space-y-1">
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-bold text-sm text-slate-900 truncate">{reg.attendeeName}</span>
                    <span className="text-[11px] font-mono px-2 py-0.5 rounded bg-indigo-50 text-indigo-700 font-semibold">
                      {reg.ticketCategoryName}
                    </span>
                  </div>
                  <div className="text-xs text-slate-500 truncate">{reg.attendeeEmail}</div>
                  <div className="text-[11px] text-slate-400 flex items-center justify-between pt-1">
                    <span className="truncate">{reg.eventTitle}</span>
                    <span>{formatDateReadable(reg.createdAt)}</span>
                  </div>
                </div>
              ))
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
