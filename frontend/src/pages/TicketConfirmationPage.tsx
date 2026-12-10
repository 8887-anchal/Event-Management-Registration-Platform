import React, { useEffect, useState } from 'react';
import { Link, useLocation, useParams } from 'react-router-dom';
import QRCode from 'qrcode';
import { Calendar, CheckCircle2, Download, Mail, MapPin, Printer, Ticket } from 'lucide-react';
import { api, getErrorMessage } from '../api/client';
import type { RegistrationRecord } from '../types';
import { PageLoader } from '../components/common/UiStates';
import { formatDateReadable } from '../utils/validation';

export const TicketConfirmationPage: React.FC = () => {
  const { registrationCode } = useParams<{ registrationCode: string }>();
  const location = useLocation();
  const stateTicket = (location.state as any)?.ticket as RegistrationRecord | undefined;

  const [ticket, setTicket] = useState<RegistrationRecord | null>(stateTicket || null);
  const [qrDataUrl, setQrDataUrl] = useState<string>('');
  const [loading, setLoading] = useState(!stateTicket);
  const [error, setError] = useState('');

  useEffect(() => {
    const load = async () => {
      if (stateTicket) return;
      setLoading(true);
      try {
        const res = await api.get<RegistrationRecord>(`/api/tickets/${registrationCode}`);
        setTicket(res.data);
      } catch (err) {
        setError(getErrorMessage(err, 'Ticket not found'));
      } finally {
        setLoading(false);
      }
    };
    load();
  }, [registrationCode]);

  useEffect(() => {
    if (!ticket) return;
    QRCode.toDataURL(ticket.qrPayload || ticket.registrationCode, {
      width: 280,
      margin: 2,
      color: { dark: '#0f172a', light: '#ffffff' },
    }).then(setQrDataUrl);
  }, [ticket]);

  const handleDownloadQrTicket = () => {
    if (!ticket || !qrDataUrl) return;
    const link = document.createElement('a');
    link.href = qrDataUrl;
    link.download = `EventSphere-Ticket-${ticket.registrationCode}.png`;
    link.click();
  };

  if (loading) return <PageLoader message="Generating your confirmation pass..." />;
  if (error || !ticket) {
    return (
      <div className="min-h-[60vh] flex items-center justify-center px-4">
        <div className="bg-white border border-slate-200 rounded-3xl p-8 text-center max-w-md space-y-3">
          <h1 className="text-xl font-bold text-slate-900">Ticket Not Found</h1>
          <p className="text-sm text-slate-500">{error}</p>
          <Link to="/" className="inline-block px-4 py-2 rounded-xl bg-indigo-600 text-white text-sm font-semibold">
            Back to Events
          </Link>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-[calc(100vh-4rem)] bg-slate-100 py-12 px-4">
      <div className="max-w-2xl mx-auto space-y-6">
        <div className="bg-emerald-50 border border-emerald-200 rounded-2xl p-4 flex items-center gap-3 text-emerald-900">
          <CheckCircle2 className="w-6 h-6 text-emerald-600 shrink-0" />
          <div className="text-sm">
            <span className="font-bold">Registration Confirmed!</span> A confirmation email has been queued for{' '}
            <span className="font-semibold">{ticket.attendeeEmail}</span>.
          </div>
        </div>

        {/* Printable Ticket Pass */}
        <div className="bg-white rounded-3xl border border-slate-200 shadow-xl overflow-hidden print:shadow-none">
          <div className="bg-gradient-to-r from-indigo-600 to-cyan-600 text-white p-6 sm:p-8 flex flex-wrap items-center justify-between gap-4">
            <div className="space-y-1">
              <span className="inline-flex items-center gap-1.5 text-xs font-bold uppercase tracking-wider bg-white/20 px-3 py-1 rounded-full">
                <Ticket className="w-3.5 h-3.5" />
                {ticket.ticketCategoryName}
              </span>
              <h1 className="text-2xl sm:text-3xl font-extrabold">{ticket.eventTitle}</h1>
              <p className="text-sm text-white/85">Organized by {ticket.organizationName}</p>
            </div>
            <div className="text-right">
              <div className="text-xs text-white/75 uppercase">Registration ID</div>
              <div className="font-mono font-extrabold text-lg tracking-wide">{ticket.registrationCode}</div>
            </div>
          </div>

          <div className="p-6 sm:p-8 grid grid-cols-1 sm:grid-cols-12 gap-6 items-center">
            <div className="sm:col-span-7 space-y-4">
              <div>
                <div className="text-xs font-semibold text-slate-400 uppercase">Attendee</div>
                <div className="text-lg font-bold text-slate-900">{ticket.attendeeName}</div>
                <div className="text-sm text-slate-600 flex items-center gap-1.5 mt-0.5">
                  <Mail className="w-3.5 h-3.5 text-slate-400" />
                  {ticket.attendeeEmail}
                </div>
              </div>

              <div className="grid grid-cols-1 gap-2 text-sm text-slate-700 pt-2 border-t border-slate-100">
                <div className="flex items-center gap-2">
                  <Calendar className="w-4 h-4 text-indigo-600" />
                  <span>{formatDateReadable(ticket.eventDate)} • {ticket.eventTimeRange}</span>
                </div>
                <div className="flex items-center gap-2">
                  <MapPin className="w-4 h-4 text-indigo-600" />
                  <span>{ticket.venueLocation}</span>
                </div>
              </div>
            </div>

            <div className="sm:col-span-5 flex flex-col items-center justify-center bg-slate-50 rounded-2xl p-4 border border-slate-200">
              {qrDataUrl && <img src={qrDataUrl} alt="Ticket QR Code" className="w-44 h-44 rounded-lg" />}
              <span className="text-[11px] font-mono text-slate-500 mt-2">Scan at event check-in</span>
            </div>
          </div>

          <div className="bg-slate-50 border-t border-slate-200 px-6 py-4 flex flex-wrap items-center justify-between gap-3 print:hidden">
            <div className="flex flex-wrap gap-2.5">
              <button
                type="button"
                onClick={handleDownloadQrTicket}
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold shadow-sm"
              >
                <Download className="w-4 h-4" />
                Download QR Pass (PNG)
              </button>
              <button
                type="button"
                onClick={() => window.print()}
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl border border-slate-300 bg-white hover:bg-slate-100 text-slate-700 text-xs font-bold"
              >
                <Printer className="w-4 h-4" />
                Print Ticket
              </button>
            </div>
            <Link to={`/event/${ticket.eventSlug}`} className="text-xs font-semibold text-indigo-600 hover:underline">
              Back to Event Page
            </Link>
          </div>
        </div>
      </div>
    </div>
  );
};
