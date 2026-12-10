import React, { useEffect, useState } from 'react';
import { AlertTriangle, Building2, Calendar, ShieldCheck, Users } from 'lucide-react';
import { api, getErrorMessage } from '../api/client';
import { useToast } from '../context/ToastContext';
import type { EventReport, EventSummary, Organization, PageResponse } from '../types';
import { StatusBadge } from '../components/common/StatusBadge';
import { PageLoader } from '../components/common/UiStates';

export const AdminPanelPage: React.FC = () => {
  const { showToast } = useToast();

  const [orgs, setOrgs] = useState<Organization[]>([]);
  const [events, setEvents] = useState<EventSummary[]>([]);
  const [reports, setReports] = useState<EventReport[]>([]);
  const [totalRegistrations, setTotalRegistrations] = useState(0);
  const [loading, setLoading] = useState(true);
  const [tab, setTab] = useState<'orgs' | 'events' | 'reports'>('orgs');

  const loadAll = async () => {
    setLoading(true);
    try {
      const [orgsRes, eventsRes, reportsRes, regSummary] = await Promise.all([
        api.get<PageResponse<Organization>>('/api/admin/orgs?size=50'),
        api.get<PageResponse<EventSummary>>('/api/admin/events?size=50'),
        api.get<EventReport[]>('/api/admin/events/reports'),
        api.get<{ totalRegistrations: number }>('/api/admin/registrations/summary'),
      ]);
      setOrgs(orgsRes.data.content || []);
      setEvents(eventsRes.data.content || []);
      setReports(reportsRes.data || []);
      setTotalRegistrations(regSummary.data.totalRegistrations || 0);
    } catch (err) {
      showToast(getErrorMessage(err, 'Failed to load admin console'), 'error');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const toggleOrgStatus = async (org: Organization) => {
    try {
      const res = await api.patch<Organization>(`/api/admin/orgs/${org.id}/status`, { active: !org.active });
      setOrgs((prev) => prev.map((o) => (o.id === org.id ? res.data : o)));
      showToast(`${org.name} ${res.data.active ? 'activated' : 'deactivated'}`, 'success');
    } catch (err) {
      showToast(getErrorMessage(err, 'Status update failed'), 'error');
    }
  };

  const toggleTakedown = async (ev: EventSummary) => {
    const takingDown = ev.status !== 'TAKEN_DOWN';
    try {
      const res = await api.patch<EventSummary>(`/api/admin/events/${ev.id}/takedown`, {
        takenDown: takingDown,
        reason: takingDown ? 'Taken down by platform admin during moderation review' : null,
      });
      setEvents((prev) => prev.map((item) => (item.id === ev.id ? res.data : item)));
      showToast(takingDown ? 'Event taken down' : 'Event restored to draft', 'info');
    } catch (err) {
      showToast(getErrorMessage(err, 'Action failed'), 'error');
    }
  };

  if (loading) return <PageLoader message="Loading platform admin console..." />;

  return (
    <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
      <div className="bg-slate-900 text-white rounded-3xl p-6 sm:p-8 flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <ShieldCheck className="w-9 h-9 text-cyan-400" />
          <div>
            <h1 className="text-2xl font-extrabold">Platform Owner Admin Panel</h1>
            <p className="text-sm text-slate-300">Governance, organization access control, and content moderation</p>
          </div>
        </div>
      </div>

      {/* Platform Stats */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-5">
        <div className="bg-white border border-slate-200 rounded-2xl p-5 flex items-center gap-4">
          <div className="w-12 h-12 rounded-2xl bg-indigo-50 text-indigo-600 flex items-center justify-center">
            <Building2 className="w-6 h-6" />
          </div>
          <div>
            <div className="text-xs font-semibold uppercase text-slate-500">Organizations</div>
            <div className="text-3xl font-extrabold text-slate-900">{orgs.length}</div>
          </div>
        </div>

        <div className="bg-white border border-slate-200 rounded-2xl p-5 flex items-center gap-4">
          <div className="w-12 h-12 rounded-2xl bg-emerald-50 text-emerald-600 flex items-center justify-center">
            <Calendar className="w-6 h-6" />
          </div>
          <div>
            <div className="text-xs font-semibold uppercase text-slate-500">Total Events</div>
            <div className="text-3xl font-extrabold text-slate-900">{events.length}</div>
          </div>
        </div>

        <div className="bg-white border border-slate-200 rounded-2xl p-5 flex items-center gap-4">
          <div className="w-12 h-12 rounded-2xl bg-cyan-50 text-cyan-600 flex items-center justify-center">
            <Users className="w-6 h-6" />
          </div>
          <div>
            <div className="text-xs font-semibold uppercase text-slate-500">Platform Registrations</div>
            <div className="text-3xl font-extrabold text-slate-900">{totalRegistrations}</div>
          </div>
        </div>
      </div>

      {/* Tabs */}
      <div className="inline-flex rounded-xl bg-slate-200/70 p-1">
        <button
          onClick={() => setTab('orgs')}
          className={`px-4 py-2 rounded-lg text-xs font-bold ${tab === 'orgs' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600'}`}
        >
          Organizations ({orgs.length})
        </button>
        <button
          onClick={() => setTab('events')}
          className={`px-4 py-2 rounded-lg text-xs font-bold ${tab === 'events' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600'}`}
        >
          All Events ({events.length})
        </button>
        <button
          onClick={() => setTab('reports')}
          className={`px-4 py-2 rounded-lg text-xs font-bold ${tab === 'reports' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-600'}`}
        >
          Event Reports ({reports.length})
        </button>
      </div>

      {tab === 'orgs' && (
        <div className="bg-white border border-slate-200 rounded-2xl overflow-x-auto shadow-sm">
          <table className="w-full text-sm text-left">
            <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-5 py-3.5">Organization</th>
                <th className="px-5 py-3.5">Email</th>
                <th className="px-5 py-3.5">Phone</th>
                <th className="px-5 py-3.5">Status</th>
                <th className="px-5 py-3.5 text-right">Action</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {orgs.map((org) => (
                <tr key={org.id} className="hover:bg-slate-50/70">
                  <td className="px-5 py-4 font-bold text-slate-900">{org.name}</td>
                  <td className="px-5 py-4 text-slate-600">{org.email}</td>
                  <td className="px-5 py-4 text-slate-600">{org.phone}</td>
                  <td className="px-5 py-4">
                    <span
                      className={`px-2.5 py-0.5 rounded-full text-xs font-bold ${
                        org.active ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700'
                      }`}
                    >
                      {org.active ? 'Active' : 'Deactivated'}
                    </span>
                  </td>
                  <td className="px-5 py-4 text-right">
                    <button
                      onClick={() => toggleOrgStatus(org)}
                      className={`px-3 py-1.5 rounded-lg text-xs font-bold border ${
                        org.active
                          ? 'border-rose-200 text-rose-700 hover:bg-rose-50'
                          : 'border-emerald-200 text-emerald-700 hover:bg-emerald-50'
                      }`}
                    >
                      {org.active ? 'Deactivate' : 'Activate'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {tab === 'events' && (
        <div className="bg-white border border-slate-200 rounded-2xl overflow-x-auto shadow-sm">
          <table className="w-full text-sm text-left">
            <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-5 py-3.5">Event</th>
                <th className="px-5 py-3.5">Organization</th>
                <th className="px-5 py-3.5">Registrations</th>
                <th className="px-5 py-3.5">Status</th>
                <th className="px-5 py-3.5 text-right">Moderation</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {events.map((ev) => (
                <tr key={ev.id} className="hover:bg-slate-50/70">
                  <td className="px-5 py-4">
                    <div className="font-bold text-slate-900">{ev.title}</div>
                    <div className="text-xs text-slate-400 font-mono">/event/{ev.slug}</div>
                  </td>
                  <td className="px-5 py-4 text-slate-600">{ev.organizationName}</td>
                  <td className="px-5 py-4 font-semibold">{ev.totalRegistrations}</td>
                  <td className="px-5 py-4">
                    <StatusBadge status={ev.status} />
                  </td>
                  <td className="px-5 py-4 text-right">
                    <button
                      onClick={() => toggleTakedown(ev)}
                      className={`px-3 py-1.5 rounded-lg text-xs font-bold border ${
                        ev.status === 'TAKEN_DOWN'
                          ? 'border-emerald-200 text-emerald-700 hover:bg-emerald-50'
                          : 'border-rose-200 text-rose-700 hover:bg-rose-50'
                      }`}
                    >
                      {ev.status === 'TAKEN_DOWN' ? 'Restore Event' : 'Take Down'}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {tab === 'reports' && (
        <div className="space-y-3">
          {reports.length === 0 ? (
            <div className="bg-white border border-slate-200 rounded-2xl p-8 text-center text-sm text-slate-500">
              No reported events at this time.
            </div>
          ) : (
            reports.map((rep) => (
              <div key={rep.id} className="bg-white border border-slate-200 rounded-2xl p-5 flex items-start gap-3">
                <AlertTriangle className="w-5 h-5 text-amber-500 shrink-0 mt-0.5" />
                <div className="space-y-1 flex-1">
                  <div className="font-bold text-slate-900">{rep.eventTitle}</div>
                  <p className="text-sm text-slate-600">{rep.reason}</p>
                  <div className="text-xs text-slate-400">Reported by {rep.reporterEmail}</div>
                </div>
              </div>
            ))
          )}
        </div>
      )}
    </div>
  );
};
