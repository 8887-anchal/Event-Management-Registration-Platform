import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ArrowLeft, ArrowRight, CheckCircle2, Upload } from 'lucide-react';
import { api, getErrorMessage, getFieldErrors } from '../api/client';
import { useToast } from '../context/ToastContext';
import type { EventDetail, EventMode } from '../types';

const CATEGORIES = [
  'Technology & Engineering',
  'Hackathon',
  'Workshop',
  'Business & Startup',
  'Design & Creative',
  'Cultural & Campus',
  'Community Meetup',
];

export const EventCreateWizard: React.FC = () => {
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [step, setStep] = useState(1);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [uploading, setUploading] = useState<'banner' | 'logo' | 'gallery' | null>(null);

  const defaultDate = new Date(Date.now() + 14 * 86400000).toISOString().slice(0, 10);
  const defaultRegStart = new Date().toISOString().slice(0, 16);
  const defaultRegEnd = new Date(Date.now() + 13 * 86400000).toISOString().slice(0, 16);

  const [form, setForm] = useState({
    title: '',
    slug: '',
    description: '',
    category: 'Technology & Engineering',
    eventDate: defaultDate,
    startTime: '10:00',
    endTime: '17:00',
    mode: 'OFFLINE' as EventMode,
    venueLocation: '',
    organizerName: '',
    contactEmail: '',
    contactPhone: '',
    bannerUrl: '',
    logoUrl: '',
    galleryUrls: [] as string[],
    promoVideoUrl: '',
    maxRegistrations: '200',
    registrationStart: defaultRegStart,
    registrationEnd: defaultRegEnd,
  });

  const handleUpload = async (kind: 'banner' | 'logo' | 'gallery', file: File | undefined) => {
    if (!file) return;
    setUploading(kind);
    try {
      const fd = new FormData();
      fd.append('file', file);
      const res = await api.post<{ url: string }>('/api/media/upload', fd);
      if (kind === 'banner') setForm((f) => ({ ...f, bannerUrl: res.data.url }));
      else if (kind === 'logo') setForm((f) => ({ ...f, logoUrl: res.data.url }));
      else setForm((f) => ({ ...f, galleryUrls: [...f.galleryUrls, res.data.url] }));
      showToast('Media uploaded successfully', 'success');
    } catch (err) {
      showToast(getErrorMessage(err, 'Failed to upload image'), 'error');
    } finally {
      setUploading(null);
    }
  };

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setFieldErrors({});
    setSubmitting(true);
    try {
      const payload = {
        ...form,
        maxRegistrations: form.maxRegistrations ? Number(form.maxRegistrations) : null,
        registrationStart: new Date(form.registrationStart).toISOString(),
        registrationEnd: new Date(form.registrationEnd).toISOString(),
      };
      const res = await api.post<EventDetail>('/api/events', payload);
      showToast('Event created! Customize your landing page, form fields, and tickets next.', 'success');
      navigate(`/events/${res.data.id}/manage`);
    } catch (err) {
      setError(getErrorMessage(err, 'Please verify your event details'));
      setFieldErrors(getFieldErrors(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="max-w-3xl mx-auto px-4 sm:px-6 py-10 space-y-6">
      <div className="space-y-2">
        <button
          onClick={() => navigate('/dashboard')}
          className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-500 hover:text-slate-900"
        >
          <ArrowLeft className="w-4 h-4" /> Back to Dashboard
        </button>
        <h1 className="text-3xl font-extrabold text-slate-900">Create New Event</h1>
        <p className="text-sm text-slate-500">Step {step} of 3 — Set up your core event details before opening the landing page builder.</p>
      </div>

      {/* Stepper */}
      <div className="grid grid-cols-3 gap-3">
        {[
          { num: 1, title: 'Basic Details & Date' },
          { num: 2, title: 'Venue & Organizer' },
          { num: 3, title: 'Media & Capacity' },
        ].map((s) => (
          <button
            key={s.num}
            type="button"
            onClick={() => setStep(s.num)}
            className={`p-3 rounded-2xl border text-left transition flex items-center gap-2.5 ${
              step === s.num
                ? 'border-indigo-600 bg-indigo-50 text-indigo-900'
                : step > s.num
                ? 'border-emerald-200 bg-emerald-50 text-emerald-800'
                : 'border-slate-200 bg-white text-slate-500'
            }`}
          >
            {step > s.num ? (
              <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0" />
            ) : (
              <span className="w-6 h-6 rounded-full bg-white border border-current text-xs font-bold flex items-center justify-center shrink-0">
                {s.num}
              </span>
            )}
            <span className="text-xs font-bold truncate">{s.title}</span>
          </button>
        ))}
      </div>

      {error && (
        <div className="rounded-xl bg-rose-50 border border-rose-200 px-4 py-3 text-sm font-medium text-rose-700">
          {error}
        </div>
      )}

      <form onSubmit={handleCreate} className="bg-white border border-slate-200 rounded-3xl p-6 sm:p-8 shadow-sm space-y-5">
        {step === 1 && (
          <div className="space-y-4">
            <div>
              <label className="block text-xs font-bold text-slate-700 mb-1">Event Name *</label>
              <input
                type="text"
                required
                value={form.title}
                onChange={(e) => setForm({ ...form, title: e.target.value })}
                placeholder="e.g. TechFest Global Summit 2027"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
              />
              {fieldErrors.title && <p className="text-xs text-rose-600 mt-1">{fieldErrors.title}</p>}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">Custom Public URL Slug (Optional)</label>
                <input
                  type="text"
                  value={form.slug}
                  onChange={(e) => setForm({ ...form, slug: e.target.value })}
                  placeholder="auto-generated-from-title"
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm font-mono"
                />
              </div>
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">Category *</label>
                <select
                  value={form.category}
                  onChange={(e) => setForm({ ...form, category: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm bg-white"
                >
                  {CATEGORIES.map((c) => (
                    <option key={c} value={c}>{c}</option>
                  ))}
                </select>
              </div>
            </div>

            <div>
              <label className="block text-xs font-bold text-slate-700 mb-1">Description *</label>
              <textarea
                rows={4}
                required
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
                placeholder="Describe what participants will learn, build, or experience..."
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
              />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">Event Date *</label>
                <input
                  type="date"
                  required
                  value={form.eventDate}
                  onChange={(e) => setForm({ ...form, eventDate: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">Start Time *</label>
                <input
                  type="time"
                  required
                  value={form.startTime}
                  onChange={(e) => setForm({ ...form, startTime: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">End Time *</label>
                <input
                  type="time"
                  required
                  value={form.endTime}
                  onChange={(e) => setForm({ ...form, endTime: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
                />
              </div>
            </div>
          </div>
        )}

        {step === 2 && (
          <div className="space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
              {(['OFFLINE', 'ONLINE', 'HYBRID'] as EventMode[]).map((m) => (
                <button
                  key={m}
                  type="button"
                  onClick={() => setForm({ ...form, mode: m })}
                  className={`py-2.5 px-4 rounded-xl border text-xs font-bold transition ${
                    form.mode === m ? 'border-indigo-600 bg-indigo-50 text-indigo-800' : 'border-slate-200 text-slate-600'
                  }`}
                >
                  {m}
                </button>
              ))}
            </div>

            <div>
              <label className="block text-xs font-bold text-slate-700 mb-1">
                {form.mode === 'ONLINE' ? 'Meeting / Stream Platform Details *' : 'Venue Address / Location *'}
              </label>
              <input
                type="text"
                required
                value={form.venueLocation}
                onChange={(e) => setForm({ ...form, venueLocation: e.target.value })}
                placeholder={form.mode === 'ONLINE' ? 'Zoom / Google Meet (link sent on registration)' : 'Auditorium B, Innovation Campus, Bengaluru'}
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
              />
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">Organizer Name *</label>
                <input
                  type="text"
                  required
                  value={form.organizerName}
                  onChange={(e) => setForm({ ...form, organizerName: e.target.value })}
                  placeholder="TechSpark Team"
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">Contact Email *</label>
                <input
                  type="email"
                  required
                  value={form.contactEmail}
                  onChange={(e) => setForm({ ...form, contactEmail: e.target.value })}
                  placeholder="events@org.com"
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">Contact Phone</label>
                <input
                  type="tel"
                  value={form.contactPhone}
                  onChange={(e) => setForm({ ...form, contactPhone: e.target.value })}
                  placeholder="+91 98765 43210"
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
                />
              </div>
            </div>
          </div>
        )}

        {step === 3 && (
          <div className="space-y-4">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">Event Banner Image</label>
                <label className="flex items-center justify-center gap-2 rounded-xl border-2 border-dashed border-slate-300 bg-slate-50 px-3 py-3 text-xs font-semibold cursor-pointer hover:bg-slate-100">
                  <Upload className="w-4 h-4 text-indigo-600" />
                  {uploading === 'banner' ? 'Uploading...' : form.bannerUrl ? 'Banner Uploaded (Replace)' : 'Upload Banner'}
                  <input type="file" accept="image/*" className="hidden" onChange={(e) => handleUpload('banner', e.target.files?.[0])} />
                </label>
              </div>
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">Event Logo</label>
                <label className="flex items-center justify-center gap-2 rounded-xl border-2 border-dashed border-slate-300 bg-slate-50 px-3 py-3 text-xs font-semibold cursor-pointer hover:bg-slate-100">
                  <Upload className="w-4 h-4 text-indigo-600" />
                  {uploading === 'logo' ? 'Uploading...' : form.logoUrl ? 'Logo Uploaded (Replace)' : 'Upload Logo'}
                  <input type="file" accept="image/*" className="hidden" onChange={(e) => handleUpload('logo', e.target.files?.[0])} />
                </label>
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">Promo Video URL (Bonus)</label>
                <input
                  type="url"
                  value={form.promoVideoUrl}
                  onChange={(e) => setForm({ ...form, promoVideoUrl: e.target.value })}
                  placeholder="https://youtube.com/watch?v=..."
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">Max Registration Limit (Event-wide)</label>
                <input
                  type="number"
                  min={1}
                  value={form.maxRegistrations}
                  onChange={(e) => setForm({ ...form, maxRegistrations: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
                />
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">Registration Opens *</label>
                <input
                  type="datetime-local"
                  required
                  value={form.registrationStart}
                  onChange={(e) => setForm({ ...form, registrationStart: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">Registration Closes *</label>
                <input
                  type="datetime-local"
                  required
                  value={form.registrationEnd}
                  onChange={(e) => setForm({ ...form, registrationEnd: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm"
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-bold text-slate-700 mb-1">
                Additional Gallery Images ({form.galleryUrls.length} added) — Bonus
              </label>
              <label className="inline-flex items-center gap-2 px-3.5 py-2 rounded-xl border border-slate-300 text-xs font-semibold cursor-pointer hover:bg-slate-50">
                <Upload className="w-4 h-4" />
                {uploading === 'gallery' ? 'Uploading...' : 'Add Gallery Image'}
                <input type="file" accept="image/*" className="hidden" onChange={(e) => handleUpload('gallery', e.target.files?.[0])} />
              </label>
            </div>
          </div>
        )}

        <div className="flex items-center justify-between pt-4 border-t border-slate-100">
          {step > 1 ? (
            <button
              type="button"
              onClick={() => setStep((s) => s - 1)}
              className="inline-flex items-center gap-1.5 px-4 py-2.5 rounded-xl border border-slate-300 text-sm font-semibold text-slate-700"
            >
              <ArrowLeft className="w-4 h-4" /> Back
            </button>
          ) : (
            <span />
          )}

          {step < 3 ? (
            <button
              type="button"
              onClick={() => setStep((s) => s + 1)}
              className="inline-flex items-center gap-1.5 px-5 py-2.5 rounded-xl bg-slate-900 hover:bg-slate-800 text-white text-sm font-bold"
            >
              Continue <ArrowRight className="w-4 h-4" />
            </button>
          ) : (
            <button
              type="submit"
              disabled={submitting}
              className="inline-flex items-center gap-2 px-6 py-2.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-bold shadow-sm disabled:opacity-60"
            >
              {submitting ? 'Creating Event...' : 'Create Event & Open Builder'}
            </button>
          )}
        </div>
      </form>
    </div>
  );
};
