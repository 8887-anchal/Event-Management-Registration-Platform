import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  BarChart3,
  CheckCircle2,
  Copy,
  Download,
  ExternalLink,
  Eye,
  FileSpreadsheet,
  Layout,
  Plus,
  Save,
  Search,
  Settings,
  Ticket,
  Trash2,
  Users,
  X,
} from 'lucide-react';
import { api, getErrorMessage } from '../api/client';
import { useToast } from '../context/ToastContext';
import type {
  EventAnalytics,
  EventDetail,
  EventMode,
  EventStatus,
  FormField,
  LandingConfig,
  PageResponse,
  RegistrationRecord,
  TicketCategory,
} from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { PageLoader } from '../components/common/UiStates';
import { LandingPageBuilder } from '../components/builder/LandingPageBuilder';
import { DynamicFormBuilder } from '../components/forms/DynamicFormBuilder';
import { RegistrationsChart } from '../components/charts/RegistrationsChart';
import { formatDateReadable } from '../utils/validation';

type TabKey = 'overview' | 'landing' | 'form' | 'tickets' | 'participants' | 'settings';

export const EventManagePage: React.FC = () => {
  const { eventId } = useParams<{ eventId: string }>();
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [event, setEvent] = useState<EventDetail | null>(null);
  const [analytics, setAnalytics] = useState<EventAnalytics | null>(null);
  const [participants, setParticipants] = useState<RegistrationRecord[]>([]);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [tab, setTab] = useState<TabKey>('overview');

  // Participants filters
  const [search, setSearch] = useState('');
  const [ticketFilter, setTicketFilter] = useState('');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [selectedParticipant, setSelectedParticipant] = useState<RegistrationRecord | null>(null);

  // Ticket editor state
  const [tickets, setTickets] = useState<TicketCategory[]>([]);

  // Event details edit state
  const [detailsForm, setDetailsForm] = useState<any>(null);

  const loadEventAndStats = async () => {
    setLoading(true);
    try {
      const [evRes, analyticsRes] = await Promise.all([
        api.get<EventDetail>(`/api/events/${eventId}`),
        api.get<EventAnalytics>(`/api/registrations/events/${eventId}/analytics`).catch(() => ({ data: null })),
      ]);
      setEvent(evRes.data);
      setTickets(evRes.data.ticketCategories);
      setDetailsForm({
        title: evRes.data.title,
        slug: evRes.data.slug,
        description: evRes.data.description,
        category: evRes.data.category,
        eventDate: evRes.data.eventDate,
        startTime: evRes.data.startTime?.slice(0, 5),
        endTime: evRes.data.endTime?.slice(0, 5),
        mode: evRes.data.mode,
        venueLocation: evRes.data.venueLocation,
        organizerName: evRes.data.organizerName,
        contactEmail: evRes.data.contactEmail,
        contactPhone: evRes.data.contactPhone || '',
        bannerUrl: evRes.data.bannerUrl || '',
        logoUrl: evRes.data.logoUrl || '',
        galleryUrls: evRes.data.galleryUrls || [],
        promoVideoUrl: evRes.data.promoVideoUrl || '',
        maxRegistrations: evRes.data.maxRegistrations ?? '',
        registrationStart: evRes.data.registrationStart.slice(0, 16),
        registrationEnd: evRes.data.registrationEnd.slice(0, 16),
      });
      setAnalytics(analyticsRes.data);
    } catch (err) {
      showToast(getErrorMessage(err, 'Failed to load event'), 'error');
      navigate('/dashboard');
    } finally {
      setLoading(false);
    }
  };

  const loadParticipants = async () => {
    if (!eventId) return;
    try {
      const res = await api.get<PageResponse<RegistrationRecord>>(`/api/registrations/events/${eventId}`, {
        params: {
          search: search || undefined,
          ticketCategoryId: ticketFilter || undefined,
          fromDate: fromDate || undefined,
          toDate: toDate || undefined,
          size: 50,
        },
      });
      setParticipants(res.data.content || []);
    } catch {
      setParticipants([]);
    }
  };

  useEffect(() => {
    loadEventAndStats();
  }, [eventId]);

  useEffect(() => {
    if (tab === 'participants') {
      loadParticipants();
    }
  }, [tab, ticketFilter, fromDate, toDate]);

  const handleStatusChange = async (status: EventStatus) => {
    if (!event) return;
    setSaving(true);
    try {
      const res = await api.patch<EventDetail>(`/api/events/${event.id}/status`, { status });
      setEvent(res.data);
      showToast(`Event status updated to ${status.replace('_', ' ')}`, 'success');
    } catch (err) {
      showToast(getErrorMessage(err, 'Could not update event status'), 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleSaveLanding = async (config: LandingConfig) => {
    if (!event) return;
    setSaving(true);
    try {
      const res = await api.put<LandingConfig>(`/api/events/${event.id}/landing-page`, config);
      setEvent({ ...event, landingConfig: res.data });
      showToast('Landing page saved!', 'success');
    } catch (err) {
      showToast(getErrorMessage(err, 'Failed to save landing page'), 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleSaveForm = async (fields: FormField[]) => {
    if (!event) return;
    setSaving(true);
    try {
      const res = await api.put<FormField[]>(`/api/events/${event.id}/form-fields`, fields);
      setEvent({ ...event, formFields: res.data });
      showToast('Registration form saved!', 'success');
    } catch (err) {
      showToast(getErrorMessage(err, 'Failed to save registration form'), 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleSaveTickets = async () => {
    if (!event) return;
    setSaving(true);
    try {
      const res = await api.put<TicketCategory[]>(`/api/events/${event.id}/ticket-categories`, tickets);
      setTickets(res.data);
      setEvent({ ...event, ticketCategories: res.data });
      showToast('Ticket categories updated!', 'success');
    } catch (err) {
      showToast(getErrorMessage(err, 'Failed to update ticket categories'), 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleSaveDetails = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!event) return;
    setSaving(true);
    try {
      const payload = {
        ...detailsForm,
        maxRegistrations: detailsForm.maxRegistrations ? Number(detailsForm.maxRegistrations) : null,
        registrationStart: new Date(detailsForm.registrationStart).toISOString(),
        registrationEnd: new Date(detailsForm.registrationEnd).toISOString(),
      };
      const res = await api.put<EventDetail>(`/api/events/${event.id}`, payload);
      setEvent(res.data);
      showToast('Event details saved!', 'success');
    } catch (err) {
      showToast(getErrorMessage(err, 'Failed to save event details'), 'error');
    } finally {
      setSaving(false);
    }
  };

  const handleDeleteEvent = async () => {
    if (!event || !window.confirm('Are you sure you want to permanently delete this event?')) return;
    try {
      await api.delete(`/api/events/${event.id}`);
      showToast('Event deleted', 'info');
      navigate('/dashboard');
    } catch (err) {
      showToast(getErrorMessage(err, 'Failed to delete event'), 'error');
    }
  };

  const handleExportCsv = async () => {
    if (!event) return;
    try {
      const res = await api.get(`/api/registrations/events/${event.id}/export`, {
        params: {
          search: search || undefined,
          ticketCategoryId: ticketFilter || undefined,
          fromDate: fromDate || undefined,
          toDate: toDate || undefined,
        },
        responseType: 'blob',
      });
      const blob = new Blob([res.data], { type: 'text/csv;charset=utf-8;' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `participants-${event.slug}.csv`;
      a.click();
      URL.revokeObjectURL(url);
      showToast('CSV exported!', 'success');
    } catch (err) {
      showToast(getErrorMessage(err, 'CSV export failed'), 'error');
    }
  };

  const handleToggleCheckIn = async (reg: RegistrationRecord) => {
    try {
      const res = await api.patch<RegistrationRecord>(`/api/registrations/${reg.id}/check-in`, {
        checkedIn: !reg.checkedIn,
      });
      setParticipants((prev) => prev.map((p) => (p.id === reg.id ? res.data : p)));
      showToast(res.data.checkedIn ? 'Checked in!' : 'Check-in reverted', 'success');
    } catch (err) {
      showToast(getErrorMessage(err, 'Could not update check-in'), 'error');
    }
  };

  const copyPublicUrl = () => {
    if (!event) return;
    const url = `${window.location.origin}/event/${event.slug}`;
    navigator.clipboard.writeText(url);
    showToast('Public event URL copied!', 'success');
  };

  if (loading || !event) return <PageLoader message="Loading event workspace..." />;

  const publicUrl = `${window.location.origin}/event/${event.slug}`;

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      {/* Header Bar */}
      <div className="bg-white border border-slate-200 rounded-3xl p-5 sm:p-6 shadow-sm space-y-4">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div className="space-y-1">
            <Link to="/dashboard" className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 hover:text-slate-900">
              <ArrowLeft className="w-4 h-4" /> Back to Dashboard
            </Link>
            <div className="flex flex-wrap items-center gap-2.5">
              <h1 className="text-2xl font-extrabold text-slate-900">{event.title}</h1>
              <StatusBadge status={event.status} />
            </div>
            <div className="flex flex-wrap items-center gap-2 text-xs text-slate-500">
              <span className="font-mono bg-slate-100 px-2.5 py-1 rounded-lg text-slate-700">{publicUrl}</span>
              <button onClick={copyPublicUrl} className="inline-flex items-center gap-1 text-indigo-600 font-semibold hover:underline">
                <Copy className="w-3.5 h-3.5" /> Copy Link
              </button>
              {event.status === 'PUBLISHED' && (
                <Link to={`/event/${event.slug}`} target="_blank" className="inline-flex items-center gap-1 text-emerald-600 font-semibold hover:underline">
                  <ExternalLink className="w-3.5 h-3.5" /> Open Live Page
                </Link>
              )}
            </div>
          </div>

          {/* Publish / Close / Cancel Actions */}
          <div className="flex flex-wrap items-center gap-2">
            {event.status !== 'PUBLISHED' && event.status !== 'TAKEN_DOWN' && (
              <button
                disabled={saving}
                onClick={() => handleStatusChange('PUBLISHED')}
                className="px-4 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold shadow-sm"
              >
                Publish Event
              </button>
            )}
            {event.status === 'PUBLISHED' && (
              <>
                <button
                  disabled={saving}
                  onClick={() => handleStatusChange('REGISTRATIONS_CLOSED')}
                  className="px-3.5 py-2 rounded-xl bg-amber-500 hover:bg-amber-600 text-white text-xs font-bold"
                >
                  Close Registrations
                </button>
                <button
                  disabled={saving}
                  onClick={() => handleStatusChange('DRAFT')}
                  className="px-3.5 py-2 rounded-xl border border-slate-300 text-xs font-bold text-slate-700 hover:bg-slate-50"
                >
                  Unpublish
                </button>
              </>
            )}
            {event.status === 'REGISTRATIONS_CLOSED' && (
              <button
                disabled={saving}
                onClick={() => handleStatusChange('PUBLISHED')}
                className="px-3.5 py-2 rounded-xl bg-emerald-600 text-white text-xs font-bold"
              >
                Reopen Registrations
              </button>
            )}
          </div>
        </div>

        {/* Navigation Tabs */}
        <div className="flex flex-wrap gap-2 pt-2 border-t border-slate-100">
          {[
            { id: 'overview', label: 'Overview & Analytics', icon: <BarChart3 className="w-4 h-4" /> },
            { id: 'landing', label: 'Landing Page Builder', icon: <Layout className="w-4 h-4" /> },
            { id: 'form', label: 'Registration Form', icon: <FileSpreadsheet className="w-4 h-4" /> },
            { id: 'tickets', label: 'Ticket Categories', icon: <Ticket className="w-4 h-4" /> },
            { id: 'participants', label: `Participants (${event.totalRegistrations})`, icon: <Users className="w-4 h-4" /> },
            { id: 'settings', label: 'Event Settings', icon: <Settings className="w-4 h-4" /> },
          ].map((item) => (
            <button
              key={item.id}
              onClick={() => setTab(item.id as TabKey)}
              className={`inline-flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-bold transition ${
                tab === item.id
                  ? 'bg-indigo-600 text-white shadow-sm'
                  : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
              }`}
            >
              {item.icon}
              {item.label}
            </button>
          ))}
        </div>
      </div>

      {/* Tab 1: Overview & Analytics */}
      {tab === 'overview' && (
        <div className="space-y-6">
          <div className="grid grid-cols-1 sm:grid-cols-4 gap-4">
            <div className="bg-white border border-slate-200 rounded-2xl p-5">
              <div className="text-xs font-semibold uppercase text-slate-500">Total Registrations</div>
              <div className="text-3xl font-extrabold text-slate-900 mt-1">{analytics?.totalRegistrations ?? event.totalRegistrations}</div>
            </div>
            <div className="bg-white border border-slate-200 rounded-2xl p-5">
              <div className="text-xs font-semibold uppercase text-slate-500">Seats Remaining</div>
              <div className="text-3xl font-extrabold text-emerald-600 mt-1">{analytics?.totalRemainingSeats ?? '—'}</div>
            </div>
            <div className="bg-white border border-slate-200 rounded-2xl p-5">
              <div className="text-xs font-semibold uppercase text-slate-500">Total Capacity</div>
              <div className="text-3xl font-extrabold text-slate-900 mt-1">{analytics?.totalCapacity ?? event.maxRegistrations ?? '—'}</div>
            </div>
            <div className="bg-white border border-slate-200 rounded-2xl p-5">
              <div className="text-xs font-semibold uppercase text-slate-500">Checked-In</div>
              <div className="text-3xl font-extrabold text-indigo-600 mt-1">{analytics?.checkedInCount ?? 0}</div>
            </div>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6">
            <div className="lg:col-span-7 bg-white border border-slate-200 rounded-2xl p-6 space-y-4">
              <h3 className="font-bold text-slate-900">Registrations Over Time (Bonus)</h3>
              <RegistrationsChart data={analytics?.registrationsOverTime || []} />
            </div>

            <div className="lg:col-span-5 bg-white border border-slate-200 rounded-2xl p-6 space-y-4">
              <h3 className="font-bold text-slate-900">Ticket Category Breakdown</h3>
              <div className="space-y-3">
                {event.ticketCategories.map((cat) => {
                  const pct = cat.capacity > 0 ? Math.min(100, Math.round((cat.registeredCount / cat.capacity) * 100)) : 0;
                  return (
                    <div key={cat.id || cat.name} className="space-y-1.5">
                      <div className="flex justify-between text-xs font-bold">
                        <span className="text-slate-800">{cat.name}</span>
                        <span className="text-slate-500">
                          {cat.registeredCount} / {cat.capacity} ({cat.remainingSeats} left)
                        </span>
                      </div>
                      <div className="w-full h-2.5 rounded-full bg-slate-100 overflow-hidden">
                        <div className="h-full bg-indigo-600 rounded-full" style={{ width: `${pct}%` }} />
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Tab 2: Landing Page Builder */}
      {tab === 'landing' && <LandingPageBuilder event={event} onSave={handleSaveLanding} saving={saving} />}

      {/* Tab 3: Dynamic Registration Form Builder */}
      {tab === 'form' && <DynamicFormBuilder fields={event.formFields} onSave={handleSaveForm} saving={saving} />}

      {/* Tab 4: Ticket Categories */}
      {tab === 'tickets' && (
        <div className="bg-white border border-slate-200 rounded-2xl p-6 space-y-5">
          <div className="flex items-center justify-between">
            <div>
              <h3 className="font-bold text-slate-900">Free Ticket Categories &amp; Seat Capacity</h3>
              <p className="text-xs text-slate-500">Registrations stop automatically when seats run out or deadline passes.</p>
            </div>
            <button
              type="button"
              onClick={() =>
                setTickets((prev) => [
                  ...prev,
                  { name: 'New Pass', description: '', capacity: 50, registeredCount: 0, remainingSeats: 50, sortOrder: prev.length, active: true },
                ])
              }
              className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl border border-slate-300 text-xs font-bold hover:bg-slate-50"
            >
              <Plus className="w-4 h-4" /> Add Ticket Category
            </button>
          </div>

          <div className="space-y-3">
            {tickets.map((cat, idx) => (
              <div key={cat.id ?? idx} className="p-4 rounded-2xl border border-slate-200 bg-slate-50/70 grid grid-cols-1 sm:grid-cols-12 gap-3 items-center">
                <div className="sm:col-span-4">
                  <label className="block text-[11px] font-bold text-slate-500 mb-1">Category Name</label>
                  <input
                    type="text"
                    value={cat.name}
                    onChange={(e) => setTickets(tickets.map((t, i) => (i === idx ? { ...t, name: e.target.value } : t)))}
                    className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white"
                  />
                </div>
                <div className="sm:col-span-4">
                  <label className="block text-[11px] font-bold text-slate-500 mb-1">Description / Perks</label>
                  <input
                    type="text"
                    value={cat.description || ''}
                    onChange={(e) => setTickets(tickets.map((t, i) => (i === idx ? { ...t, description: e.target.value } : t)))}
                    className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white"
                  />
                </div>
                <div className="sm:col-span-2">
                  <label className="block text-[11px] font-bold text-slate-500 mb-1">
                    Capacity (Used: {cat.registeredCount})
                  </label>
                  <input
                    type="number"
                    min={Math.max(1, cat.registeredCount)}
                    value={cat.capacity}
                    onChange={(e) =>
                      setTickets(tickets.map((t, i) => (i === idx ? { ...t, capacity: Number(e.target.value) } : t)))
                    }
                    className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white"
                  />
                </div>
                <div className="sm:col-span-2 flex items-center justify-end gap-2 pt-4">
                  <label className="inline-flex items-center gap-1.5 text-xs font-semibold">
                    <input
                      type="checkbox"
                      checked={cat.active}
                      onChange={(e) => setTickets(tickets.map((t, i) => (i === idx ? { ...t, active: e.target.checked } : t)))}
                    />
                    Active
                  </label>
                  <button
                    type="button"
                    disabled={tickets.length <= 1 || cat.registeredCount > 0}
                    onClick={() => setTickets(tickets.filter((_, i) => i !== idx))}
                    className="p-2 rounded-lg text-rose-600 hover:bg-rose-50 disabled:opacity-30"
                    title="Delete category"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>

          <div className="flex justify-end">
            <button
              type="button"
              disabled={saving}
              onClick={handleSaveTickets}
              className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-bold shadow-sm"
            >
              <Save className="w-4 h-4" />
              {saving ? 'Saving...' : 'Save Ticket Categories'}
            </button>
          </div>
        </div>
      )}

      {/* Tab 5: Participants & CSV Export */}
      {tab === 'participants' && (
        <div className="space-y-4">
          <div className="bg-white border border-slate-200 rounded-2xl p-4 flex flex-wrap items-end gap-3">
            <div className="flex-1 min-w-[200px]">
              <label className="block text-[11px] font-bold text-slate-500 mb-1">Search Name, Email, Phone, or Code</label>
              <div className="relative">
                <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" />
                <input
                  type="text"
                  value={search}
                  onChange={(e) => setSearch(e.target.value)}
                  onKeyDown={(e) => e.key === 'Enter' && loadParticipants()}
                  placeholder="Search participants..."
                  className="w-full pl-9 pr-3 py-2 rounded-xl border border-slate-300 text-sm"
                />
              </div>
            </div>

            <div>
              <label className="block text-[11px] font-bold text-slate-500 mb-1">Ticket Category</label>
              <select
                value={ticketFilter}
                onChange={(e) => setTicketFilter(e.target.value)}
                className="rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white"
              >
                <option value="">All Categories</option>
                {event.ticketCategories.map((c) => (
                  <option key={c.id} value={c.id}>{c.name}</option>
                ))}
              </select>
            </div>

            <div>
              <label className="block text-[11px] font-bold text-slate-500 mb-1">From Date</label>
              <input type="date" value={fromDate} onChange={(e) => setFromDate(e.target.value)} className="rounded-xl border border-slate-300 px-3 py-2 text-sm" />
            </div>
            <div>
              <label className="block text-[11px] font-bold text-slate-500 mb-1">To Date</label>
              <input type="date" value={toDate} onChange={(e) => setToDate(e.target.value)} className="rounded-xl border border-slate-300 px-3 py-2 text-sm" />
            </div>

            <button
              type="button"
              onClick={loadParticipants}
              className="px-4 py-2 rounded-xl bg-slate-900 text-white text-xs font-bold"
            >
              Apply
            </button>
            <button
              type="button"
              onClick={handleExportCsv}
              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold"
            >
              <Download className="w-4 h-4" />
              Export CSV
            </button>
          </div>

          <div className="bg-white border border-slate-200 rounded-2xl overflow-x-auto shadow-sm">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-5 py-3.5">Registration ID</th>
                  <th className="px-5 py-3.5">Attendee</th>
                  <th className="px-5 py-3.5">Ticket Category</th>
                  <th className="px-5 py-3.5">Registered</th>
                  <th className="px-5 py-3.5">Check-In</th>
                  <th className="px-5 py-3.5 text-right">Details</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {participants.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="px-5 py-10 text-center text-slate-500">
                      No participants match your current filters.
                    </td>
                  </tr>
                ) : (
                  participants.map((p) => (
                    <tr key={p.id} className="hover:bg-slate-50/70">
                      <td className="px-5 py-3.5 font-mono font-bold text-indigo-700">{p.registrationCode}</td>
                      <td className="px-5 py-3.5">
                        <div className="font-bold text-slate-900">{p.attendeeName}</div>
                        <div className="text-xs text-slate-500">{p.attendeeEmail} {p.attendeePhone ? `• ${p.attendeePhone}` : ''}</div>
                      </td>
                      <td className="px-5 py-3.5">
                        <span className="px-2.5 py-0.5 rounded-full bg-indigo-50 text-indigo-700 text-xs font-semibold">
                          {p.ticketCategoryName}
                        </span>
                      </td>
                      <td className="px-5 py-3.5 text-xs text-slate-500">{formatDateReadable(p.createdAt)}</td>
                      <td className="px-5 py-3.5">
                        <button
                          onClick={() => handleToggleCheckIn(p)}
                          className={`inline-flex items-center gap-1 px-2.5 py-1 rounded-lg text-xs font-bold border ${
                            p.checkedIn
                              ? 'bg-emerald-50 border-emerald-200 text-emerald-700'
                              : 'bg-white border-slate-200 text-slate-600 hover:bg-slate-50'
                          }`}
                        >
                          <CheckCircle2 className="w-3.5 h-3.5" />
                          {p.checkedIn ? 'Checked In' : 'Mark Checked In'}
                        </button>
                      </td>
                      <td className="px-5 py-3.5 text-right">
                        <button
                          onClick={() => setSelectedParticipant(p)}
                          className="inline-flex items-center gap-1 text-xs font-bold text-indigo-600 hover:underline"
                        >
                          <Eye className="w-3.5 h-3.5" /> View Full Form
                        </button>
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Tab 6: Event Settings */}
      {tab === 'settings' && detailsForm && (
        <form onSubmit={handleSaveDetails} className="bg-white border border-slate-200 rounded-2xl p-6 space-y-5">
          <h3 className="font-bold text-slate-900">Edit Event Details &amp; Danger Zone</h3>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <label className="block text-xs font-bold text-slate-700 mb-1">Event Title</label>
              <input
                type="text"
                required
                value={detailsForm.title}
                onChange={(e) => setDetailsForm({ ...detailsForm, title: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-bold text-slate-700 mb-1">Public Slug</label>
              <input
                type="text"
                required
                value={detailsForm.slug}
                onChange={(e) => setDetailsForm({ ...detailsForm, slug: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm font-mono"
              />
            </div>
            <div>
              <label className="block text-xs font-bold text-slate-700 mb-1">Event Date</label>
              <input
                type="date"
                required
                value={detailsForm.eventDate}
                onChange={(e) => setDetailsForm({ ...detailsForm, eventDate: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
            </div>
            <div>
              <label className="block text-xs font-bold text-slate-700 mb-1">Mode</label>
              <select
                value={detailsForm.mode}
                onChange={(e) => setDetailsForm({ ...detailsForm, mode: e.target.value as EventMode })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm bg-white"
              >
                <option value="OFFLINE">OFFLINE</option>
                <option value="ONLINE">ONLINE</option>
                <option value="HYBRID">HYBRID</option>
              </select>
            </div>
            <div className="sm:col-span-2">
              <label className="block text-xs font-bold text-slate-700 mb-1">Venue / Location</label>
              <input
                type="text"
                required
                value={detailsForm.venueLocation}
                onChange={(e) => setDetailsForm({ ...detailsForm, venueLocation: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
            </div>
            <div className="sm:col-span-2">
              <label className="block text-xs font-bold text-slate-700 mb-1">Description</label>
              <textarea
                rows={3}
                required
                value={detailsForm.description}
                onChange={(e) => setDetailsForm({ ...detailsForm, description: e.target.value })}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm"
              />
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3 pt-4 border-t border-slate-100">
            <div className="flex gap-2">
              <button
                type="button"
                onClick={() => handleStatusChange('CANCELLED')}
                className="px-4 py-2 rounded-xl border border-amber-300 text-amber-800 text-xs font-bold hover:bg-amber-50"
              >
                Cancel Event
              </button>
              <button
                type="button"
                onClick={handleDeleteEvent}
                className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl border border-rose-300 text-rose-700 text-xs font-bold hover:bg-rose-50"
              >
                <Trash2 className="w-4 h-4" /> Delete Event
              </button>
            </div>

            <button
              type="submit"
              disabled={saving}
              className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-bold"
            >
              <Save className="w-4 h-4" /> Save Changes
            </button>
          </div>
        </form>
      )}

      {/* Participant Detail Modal */}
      {selectedParticipant && (
        <div className="fixed inset-0 z-50 bg-slate-950/60 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-3xl max-w-lg w-full p-6 space-y-4 shadow-2xl max-h-[85vh] overflow-y-auto">
            <div className="flex items-center justify-between border-b border-slate-100 pb-3">
              <div>
                <div className="text-xs font-mono font-bold text-indigo-600">{selectedParticipant.registrationCode}</div>
                <h3 className="text-lg font-extrabold text-slate-900">{selectedParticipant.attendeeName}</h3>
              </div>
              <button onClick={() => setSelectedParticipant(null)} className="p-1 text-slate-400 hover:text-slate-700">
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="space-y-2.5 text-sm">
              <div className="flex justify-between py-1.5 border-b border-slate-100">
                <span className="text-slate-500">Ticket Category</span>
                <span className="font-bold text-slate-900">{selectedParticipant.ticketCategoryName}</span>
              </div>
              {Object.entries(selectedParticipant.answers || {}).map(([key, val]) => (
                <div key={key} className="flex justify-between gap-4 py-1.5 border-b border-slate-100">
                  <span className="text-slate-500 capitalize">{key.replace(/_/g, ' ')}</span>
                  <span className="font-medium text-slate-900 text-right break-all">
                    {Array.isArray(val) ? val.join(', ') : String(val || '—')}
                  </span>
                </div>
              ))}
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
