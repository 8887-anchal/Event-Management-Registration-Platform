import React, { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { X } from 'lucide-react';
import { api, getErrorMessage, getFieldErrors } from '../api/client';
import { useToast } from '../context/ToastContext';
import type { EventDetail, RegistrationRecord } from '../types';
import { PageLoader } from '../components/common/UiStates';
import { PublicLandingRenderer } from '../components/landing/PublicLandingRenderer';
import { validateDynamicAnswers } from '../utils/validation';

export const PublicEventPage: React.FC = () => {
  const { slug } = useParams<{ slug: string }>();
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [event, setEvent] = useState<EventDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [notFoundError, setNotFoundError] = useState('');

  const [selectedTicketId, setSelectedTicketId] = useState<number | null>(null);
  const [answers, setAnswers] = useState<Record<string, any>>({});
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({});
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState('');

  const [reportOpen, setReportOpen] = useState(false);
  const [reportForm, setReportForm] = useState({ reporterEmail: '', reason: '' });
  const [reporting, setReporting] = useState(false);

  useEffect(() => {
    const load = async () => {
      setLoading(true);
      try {
        const res = await api.get<EventDetail>(`/api/public/events/${slug}`);
        setEvent(res.data);
        const firstAvailable = res.data.ticketCategories.find((c) => c.active && c.remainingSeats > 0);
        setSelectedTicketId(firstAvailable?.id ?? null);
      } catch (err) {
        setNotFoundError(getErrorMessage(err, 'Event not found or not published yet'));
      } finally {
        setLoading(false);
      }
    };
    load();
  }, [slug]);

  const handleSubmitRegistration = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!event || !selectedTicketId) return;
    setSubmitError('');

    const clientErrors = validateDynamicAnswers(event.formFields, answers);
    if (Object.keys(clientErrors).length > 0) {
      setFieldErrors(clientErrors);
      setSubmitError('Please fix the highlighted fields before submitting.');
      return;
    }

    setFieldErrors({});
    setSubmitting(true);
    try {
      const res = await api.post<RegistrationRecord>(`/api/public/registrations/events/${event.id}`, {
        ticketCategoryId: selectedTicketId,
        answers,
      });
      showToast('Registration confirmed! Redirecting to your ticket pass...', 'success');
      navigate(`/tickets/${res.data.registrationCode}`, { state: { ticket: res.data } });
    } catch (err) {
      setSubmitError(getErrorMessage(err, 'Registration failed'));
      const serverFields = getFieldErrors(err);
      if (Object.keys(serverFields).length > 0) {
        setFieldErrors(serverFields);
      }
      // Refresh remaining seats on conflict
      try {
        const refreshed = await api.get<EventDetail>(`/api/public/events/${slug}`);
        setEvent(refreshed.data);
      } catch {
        // ignore
      }
    } finally {
      setSubmitting(false);
    }
  };

  const handleReportSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setReporting(true);
    try {
      await api.post(`/api/public/events/${slug}/report`, reportForm);
      showToast('Thank you. Your report has been submitted for admin review.', 'info');
      setReportOpen(false);
      setReportForm({ reporterEmail: '', reason: '' });
    } catch (err) {
      showToast(getErrorMessage(err, 'Failed to submit report'), 'error');
    } finally {
      setReporting(false);
    }
  };

  if (loading) return <PageLoader message="Loading event landing page..." />;
  if (notFoundError || !event) {
    return (
      <div className="min-h-[70vh] flex items-center justify-center px-4">
        <div className="max-w-md text-center bg-white border border-slate-200 rounded-3xl p-8 shadow-sm space-y-3">
          <h1 className="text-2xl font-extrabold text-slate-900">Event Unavailable</h1>
          <p className="text-sm text-slate-500">{notFoundError}</p>
        </div>
      </div>
    );
  }

  return (
    <>
      <PublicLandingRenderer
        event={event}
        selectedTicketId={selectedTicketId}
        onSelectTicket={setSelectedTicketId}
        answers={answers}
        fieldErrors={fieldErrors}
        onAnswerChange={(k, v) => {
          setAnswers((prev) => ({ ...prev, [k]: v }));
          if (fieldErrors[k]) {
            setFieldErrors((prev) => {
              const copy = { ...prev };
              delete copy[k];
              return copy;
            });
          }
        }}
        onSubmitRegistration={handleSubmitRegistration}
        submitting={submitting}
        submitError={submitError}
        onOpenReport={() => setReportOpen(true)}
      />

      {reportOpen && (
        <div className="fixed inset-0 z-50 bg-slate-950/60 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 space-y-4 shadow-xl">
            <div className="flex items-center justify-between">
              <h3 className="font-bold text-slate-900">Report Event</h3>
              <button onClick={() => setReportOpen(false)} className="p-1 text-slate-400 hover:text-slate-700">
                <X className="w-5 h-5" />
              </button>
            </div>
            <form onSubmit={handleReportSubmit} className="space-y-3">
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">Your Email *</label>
                <input
                  type="email"
                  required
                  value={reportForm.reporterEmail}
                  onChange={(e) => setReportForm({ ...reportForm, reporterEmail: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">Reason (min 10 chars) *</label>
                <textarea
                  rows={3}
                  required
                  minLength={10}
                  value={reportForm.reason}
                  onChange={(e) => setReportForm({ ...reportForm, reason: e.target.value })}
                  placeholder="Describe why this event violates guidelines..."
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <button
                type="submit"
                disabled={reporting}
                className="w-full py-2.5 rounded-xl bg-rose-600 hover:bg-rose-700 text-white text-sm font-bold"
              >
                {reporting ? 'Submitting...' : 'Submit Report'}
              </button>
            </form>
          </div>
        </div>
      )}
    </>
  );
};
