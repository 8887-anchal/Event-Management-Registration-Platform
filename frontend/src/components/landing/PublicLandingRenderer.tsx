import React, { useState } from 'react';
import {
  Calendar,
  Clock,
  MapPin,
  Users,
  CheckCircle2,
  Mail,
  Phone,
  Video,
  HelpCircle,
  ChevronDown,
  Ticket,
  Sparkles,
  Flag,
} from 'lucide-react';
import type { EventDetail, LandingConfig, LandingSection } from '../../types';
import { DynamicFormRenderer } from '../forms/DynamicFormRenderer';
import { formatDateReadable, sanitizeHref } from '../../utils/validation';

interface Props {
  event: EventDetail;
  landingOverride?: LandingConfig;
  previewMode?: boolean;
  selectedTicketId?: number | null;
  onSelectTicket?: (id: number) => void;
  answers?: Record<string, any>;
  fieldErrors?: Record<string, string>;
  onAnswerChange?: (key: string, val: any) => void;
  onSubmitRegistration?: (e: React.FormEvent) => void;
  submitting?: boolean;
  submitError?: string;
  onOpenReport?: () => void;
}

export const PublicLandingRenderer: React.FC<Props> = ({
  event,
  landingOverride,
  previewMode = false,
  selectedTicketId,
  onSelectTicket,
  answers = {},
  fieldErrors = {},
  onAnswerChange,
  onSubmitRegistration,
  submitting = false,
  submitError,
  onOpenReport,
}) => {
  const cfg = landingOverride || event.landingConfig;
  const [openFaqIdx, setOpenFaqIdx] = useState<number | null>(0);

  const template = cfg.templateId || 'modern-summit';
  const banner = cfg.customBannerUrl || event.bannerUrl;
  const orderedSections = [...(cfg.sections || [])]
    .filter((s) => s.visible)
    .sort((a, b) => a.orderIndex - b.orderIndex);

  const fontStyle: React.CSSProperties = {
    fontFamily: `'${cfg.fontFamily || 'Inter'}', system-ui, sans-serif`,
    backgroundColor: cfg.backgroundColor || '#ffffff',
    color: cfg.textColor || '#0f172a',
  };

  const renderHero = () => {
    if (template === 'tech-minimal') {
      return (
        <section className="border-b border-slate-200/80 py-14 sm:py-20 px-4 sm:px-8">
          <div className="max-w-5xl mx-auto">
            <div className="flex flex-wrap items-center gap-3 mb-5">
              {event.logoUrl && (
                <img src={event.logoUrl} alt={event.title} className="w-12 h-12 rounded-xl object-cover border border-slate-200" />
              )}
              <span
                className="px-3 py-1 rounded-full text-xs font-bold uppercase tracking-wider text-white"
                style={{ backgroundColor: cfg.primaryColor }}
              >
                {event.category}
              </span>
              <span className="text-xs font-semibold uppercase tracking-wider px-2.5 py-1 rounded-full bg-slate-100 text-slate-700">
                {event.mode}
              </span>
            </div>

            <h1 className="text-3xl sm:text-5xl font-extrabold tracking-tight leading-tight mb-4">
              {cfg.heroTitle || event.title}
            </h1>
            {cfg.heroSubtitle && (
              <p className="text-lg sm:text-xl opacity-80 max-w-3xl mb-6">{cfg.heroSubtitle}</p>
            )}

            <div className="flex flex-wrap gap-5 text-sm font-medium opacity-85 mb-8">
              <span className="inline-flex items-center gap-2">
                <Calendar className="w-4 h-4" style={{ color: cfg.primaryColor }} />
                {formatDateReadable(event.eventDate)}
              </span>
              <span className="inline-flex items-center gap-2">
                <Clock className="w-4 h-4" style={{ color: cfg.primaryColor }} />
                {event.startTime?.slice(0, 5)} – {event.endTime?.slice(0, 5)}
              </span>
              <span className="inline-flex items-center gap-2">
                <MapPin className="w-4 h-4" style={{ color: cfg.primaryColor }} />
                {event.venueLocation}
              </span>
            </div>

            {banner && (
              <img
                src={banner}
                alt={event.title}
                className="w-full h-64 sm:h-96 object-cover rounded-2xl border border-slate-200 shadow-sm mb-8"
              />
            )}

            <a
              href="#register-section"
              className="inline-flex items-center gap-2 px-6 py-3.5 rounded-xl font-semibold text-white shadow-md hover:opacity-95 transition"
              style={{ backgroundColor: cfg.primaryColor }}
            >
              <Ticket className="w-4 h-4" />
              Reserve Free Seat
            </a>
          </div>
        </section>
      );
    }

    if (template === 'vibrant-fest') {
      return (
        <section
          className="relative overflow-hidden py-16 sm:py-24 px-4 sm:px-8 text-white"
          style={{
            background: `linear-gradient(135deg, ${cfg.primaryColor} 0%, ${cfg.accentColor} 100%)`,
          }}
        >
          <div className="max-w-6xl mx-auto grid grid-cols-1 lg:grid-cols-12 gap-10 items-center relative z-10">
            <div className="lg:col-span-7 space-y-5">
              <div className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-white/15 backdrop-blur text-xs font-bold uppercase tracking-wider">
                <Sparkles className="w-3.5 h-3.5" />
                {event.organizationName} • {event.category}
              </div>
              <h1 className="text-4xl sm:text-5xl font-extrabold tracking-tight leading-tight">
                {cfg.heroTitle || event.title}
              </h1>
              <p className="text-lg text-white/90 max-w-2xl">{cfg.heroSubtitle || event.description}</p>
              <div className="flex flex-wrap gap-3 pt-2">
                <div className="px-3.5 py-2 rounded-xl bg-white/15 backdrop-blur text-sm font-medium flex items-center gap-2">
                  <Calendar className="w-4 h-4" />
                  {formatDateReadable(event.eventDate)}
                </div>
                <div className="px-3.5 py-2 rounded-xl bg-white/15 backdrop-blur text-sm font-medium flex items-center gap-2">
                  <MapPin className="w-4 h-4" />
                  {event.venueLocation}
                </div>
              </div>
              <div className="pt-2">
                <a
                  href="#register-section"
                  className="inline-flex items-center gap-2 px-7 py-3.5 rounded-2xl bg-white text-slate-900 font-bold shadow-xl hover:scale-[1.02] transition"
                >
                  Claim Your Free Pass
                </a>
              </div>
            </div>
            {banner && (
              <div className="lg:col-span-5">
                <img
                  src={banner}
                  alt={event.title}
                  className="w-full h-72 object-cover rounded-3xl shadow-2xl border-4 border-white/25"
                />
              </div>
            )}
          </div>
        </section>
      );
    }

    // Default: modern-summit
    return (
      <section className="relative overflow-hidden bg-slate-950 text-white">
        {banner && (
          <img
            src={banner}
            alt={event.title}
            className="absolute inset-0 w-full h-full object-cover opacity-30"
          />
        )}
        <div
          className="absolute inset-0 opacity-75"
          style={{
            background: `linear-gradient(120deg, ${cfg.primaryColor}ee 0%, #0f172aee 65%, ${cfg.accentColor}cc 100%)`,
          }}
        />
        <div className="relative z-10 max-w-6xl mx-auto px-4 sm:px-8 py-16 sm:py-24">
          <div className="flex flex-wrap items-center gap-3 mb-5">
            {event.logoUrl && (
              <img src={event.logoUrl} alt={event.title} className="w-12 h-12 rounded-xl object-cover bg-white p-0.5" />
            )}
            <span className="px-3 py-1 rounded-full bg-white/15 backdrop-blur text-xs font-bold uppercase tracking-wider">
              {event.category}
            </span>
            <span className="px-3 py-1 rounded-full bg-emerald-400/20 text-emerald-200 text-xs font-semibold">
              Free Registration
            </span>
          </div>

          <h1 className="text-3xl sm:text-5xl lg:text-6xl font-extrabold tracking-tight max-w-4xl leading-tight">
            {cfg.heroTitle || event.title}
          </h1>
          {cfg.heroSubtitle && (
            <p className="mt-4 text-lg sm:text-xl text-white/90 max-w-3xl">{cfg.heroSubtitle}</p>
          )}

          <div className="mt-8 grid grid-cols-1 sm:grid-cols-3 gap-4 max-w-3xl">
            <div className="rounded-2xl bg-white/10 backdrop-blur border border-white/15 p-3.5 flex items-center gap-3">
              <Calendar className="w-5 h-5 shrink-0 text-cyan-300" />
              <div className="text-sm">
                <div className="text-white/70 text-xs">Date</div>
                <div className="font-semibold">{formatDateReadable(event.eventDate)}</div>
              </div>
            </div>
            <div className="rounded-2xl bg-white/10 backdrop-blur border border-white/15 p-3.5 flex items-center gap-3">
              <Clock className="w-5 h-5 shrink-0 text-cyan-300" />
              <div className="text-sm">
                <div className="text-white/70 text-xs">Time</div>
                <div className="font-semibold">
                  {event.startTime?.slice(0, 5)} – {event.endTime?.slice(0, 5)}
                </div>
              </div>
            </div>
            <div className="rounded-2xl bg-white/10 backdrop-blur border border-white/15 p-3.5 flex items-center gap-3">
              <MapPin className="w-5 h-5 shrink-0 text-cyan-300" />
              <div className="text-sm min-w-0">
                <div className="text-white/70 text-xs">{event.mode}</div>
                <div className="font-semibold truncate">{event.venueLocation}</div>
              </div>
            </div>
          </div>

          <div className="mt-8 flex flex-wrap items-center gap-4">
            <a
              href="#register-section"
              className="inline-flex items-center gap-2 px-6 py-3.5 rounded-xl font-bold text-slate-950 bg-white hover:bg-slate-100 shadow-lg transition"
            >
              <Ticket className="w-4 h-4" style={{ color: cfg.primaryColor }} />
              Register Now
            </a>
            <span className="text-sm text-white/80">Organized by {event.organizationName}</span>
          </div>
        </div>
      </section>
    );
  };

  const renderSection = (sec: LandingSection) => {
    const content = sec.content || {};
    switch (sec.type) {
      case 'ABOUT':
        return (
          <div className="space-y-4">
            <p className="text-base leading-relaxed opacity-90 whitespace-pre-line">
              {content.body || cfg.heroDescription || event.description}
            </p>
            {cfg.highlights && cfg.highlights.length > 0 && (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 pt-2">
                {cfg.highlights.map((h, i) => (
                  <div key={i} className="flex items-start gap-2.5 p-3.5 rounded-xl bg-slate-50 border border-slate-200/80 text-slate-800">
                    <CheckCircle2 className="w-5 h-5 shrink-0 mt-0.5" style={{ color: cfg.primaryColor }} />
                    <span className="text-sm font-medium">{h}</span>
                  </div>
                ))}
              </div>
            )}
          </div>
        );

      case 'SCHEDULE': {
        const items: any[] = Array.isArray(content.items) ? content.items : [];
        if (items.length === 0) return <p className="text-sm opacity-65">Schedule details will be announced soon.</p>;
        return (
          <div className="space-y-3">
            {items.map((item, idx) => (
              <div key={idx} className="flex flex-col sm:flex-row gap-3 sm:gap-5 p-4 rounded-2xl border border-slate-200/80 bg-white/80 text-slate-900">
                <div
                  className="sm:w-32 shrink-0 text-xs font-bold uppercase tracking-wider px-3 py-1.5 rounded-lg h-fit text-center text-white"
                  style={{ backgroundColor: cfg.primaryColor }}
                >
                  {item.time || 'TBD'}
                </div>
                <div className="flex-1 space-y-1">
                  <h4 className="font-bold text-base">{item.title}</h4>
                  {item.speaker && <p className="text-xs font-semibold opacity-70">Speaker: {item.speaker}</p>}
                  {item.description && <p className="text-sm opacity-80">{item.description}</p>}
                </div>
              </div>
            ))}
          </div>
        );
      }

      case 'SPEAKERS': {
        const items: any[] = Array.isArray(content.items) ? content.items : [];
        if (items.length === 0) return <p className="text-sm opacity-65">Guest speakers will be announced soon.</p>;
        return (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5">
            {items.map((sp, idx) => (
              <div key={idx} className="rounded-2xl border border-slate-200/80 bg-white/90 text-slate-900 p-5 shadow-sm space-y-3">
                <div className="flex items-center gap-3">
                  {sp.photoUrl ? (
                    <img src={sp.photoUrl} alt={sp.name} className="w-12 h-12 rounded-full object-cover" />
                  ) : (
                    <div
                      className="w-12 h-12 rounded-full flex items-center justify-center font-bold text-white"
                      style={{ backgroundColor: cfg.primaryColor }}
                    >
                      {(sp.name || 'S').slice(0, 2).toUpperCase()}
                    </div>
                  )}
                  <div>
                    <h4 className="font-bold text-base">{sp.name}</h4>
                    <p className="text-xs font-medium opacity-75">{sp.role}</p>
                  </div>
                </div>
                {sp.bio && <p className="text-sm opacity-80">{sp.bio}</p>}
              </div>
            ))}
          </div>
        );
      }

      case 'SPONSORS': {
        const items: any[] = Array.isArray(content.items) ? content.items : [];
        if (items.length === 0) return <p className="text-sm opacity-65">Sponsorship partners to be announced.</p>;
        return (
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
            {items.map((sp, idx) => {
              const safeLink = sanitizeHref(sp.website);
              return (
                <div key={idx} className="rounded-2xl border border-slate-200/80 bg-white text-slate-900 p-4 text-center space-y-1.5 shadow-sm">
                  {sp.logoUrl && <img src={sp.logoUrl} alt={sp.name} className="h-10 mx-auto object-contain mb-2" />}
                  <div className="font-bold text-sm">{sp.name}</div>
                  {sp.tier && (
                    <span className="inline-block text-[11px] font-semibold px-2 py-0.5 rounded-full bg-slate-100 text-slate-600">
                      {sp.tier}
                    </span>
                  )}
                  {safeLink && (
                    <div>
                      <a href={safeLink} target="_blank" rel="noreferrer" className="text-xs font-medium underline" style={{ color: cfg.primaryColor }}>
                        Website
                      </a>
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        );
      }

      case 'VENUE':
        return (
          <div className="rounded-2xl border border-slate-200/80 bg-slate-50/90 text-slate-900 p-6 space-y-3">
            <div className="flex flex-wrap items-center gap-3">
              <MapPin className="w-5 h-5" style={{ color: cfg.primaryColor }} />
              <span className="font-bold text-base">{content.location || event.venueLocation}</span>
              <span className="px-2.5 py-0.5 rounded-full text-xs font-semibold bg-white border border-slate-200">
                {content.mode || event.mode}
              </span>
            </div>
            {content.instructions && <p className="text-sm text-slate-600">{content.instructions}</p>}
          </div>
        );

      case 'FAQS': {
        const items: any[] = Array.isArray(content.items) ? content.items : [];
        if (items.length === 0) return <p className="text-sm opacity-65">No FAQs added yet.</p>;
        return (
          <div className="space-y-2.5">
            {items.map((faq, idx) => {
              const isOpen = openFaqIdx === idx;
              return (
                <div key={idx} className="rounded-xl border border-slate-200/80 bg-white text-slate-900 overflow-hidden">
                  <button
                    type="button"
                    onClick={() => setOpenFaqIdx(isOpen ? null : idx)}
                    className="w-full px-4 py-3.5 flex items-center justify-between text-left font-semibold text-sm hover:bg-slate-50"
                  >
                    <span className="flex items-center gap-2">
                      <HelpCircle className="w-4 h-4 shrink-0" style={{ color: cfg.primaryColor }} />
                      {faq.question}
                    </span>
                    <ChevronDown className={`w-4 h-4 transition-transform ${isOpen ? 'rotate-180' : ''}`} />
                  </button>
                  {isOpen && <div className="px-4 pb-4 text-sm text-slate-600 border-t border-slate-100 pt-2.5">{faq.answer}</div>}
                </div>
              );
            })}
          </div>
        );
      }

      case 'CONTACT':
        return (
          <div className="rounded-2xl border border-slate-200/80 bg-white text-slate-900 p-6 flex flex-wrap gap-6">
            <div className="flex items-center gap-3">
              <Users className="w-5 h-5" style={{ color: cfg.primaryColor }} />
              <div>
                <div className="text-xs text-slate-500">Organizer</div>
                <div className="font-semibold text-sm">{content.organizer || event.organizerName}</div>
              </div>
            </div>
            <div className="flex items-center gap-3">
              <Mail className="w-5 h-5" style={{ color: cfg.primaryColor }} />
              <div>
                <div className="text-xs text-slate-500">Email</div>
                <div className="font-semibold text-sm">{content.email || event.contactEmail}</div>
              </div>
            </div>
            {(content.phone || event.contactPhone) && (
              <div className="flex items-center gap-3">
                <Phone className="w-5 h-5" style={{ color: cfg.primaryColor }} />
                <div>
                  <div className="text-xs text-slate-500">Phone</div>
                  <div className="font-semibold text-sm">{content.phone || event.contactPhone}</div>
                </div>
              </div>
            )}
          </div>
        );

      default:
        return null;
    }
  };

  const safePromoVideo = sanitizeHref(event.promoVideoUrl);

  return (
    <div style={fontStyle} className="min-h-screen">
      {renderHero()}

      <div className="max-w-6xl mx-auto px-4 sm:px-8 py-12 grid grid-cols-1 lg:grid-cols-12 gap-10">
        {/* Left: Ordered Sections + Gallery + Promo Video */}
        <div className="lg:col-span-7 space-y-10">
          {orderedSections.map((sec) => (
            <section key={sec.id} className="space-y-4">
              <div className="flex items-center gap-3">
                <span className="w-1.5 h-7 rounded-full" style={{ backgroundColor: cfg.primaryColor }} />
                <h2 className="text-2xl font-bold tracking-tight">{sec.title}</h2>
              </div>
              {renderSection(sec)}
            </section>
          ))}

          {/* Bonus: Gallery Images */}
          {event.galleryUrls && event.galleryUrls.length > 0 && (
            <section className="space-y-4">
              <div className="flex items-center gap-3">
                <span className="w-1.5 h-7 rounded-full" style={{ backgroundColor: cfg.accentColor }} />
                <h2 className="text-2xl font-bold tracking-tight">Event Gallery</h2>
              </div>
              <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                {event.galleryUrls.map((url, idx) => (
                  <img key={idx} src={url} alt={`Gallery ${idx + 1}`} className="h-36 w-full object-cover rounded-xl border border-slate-200" />
                ))}
              </div>
            </section>
          )}

          {/* Bonus: Promo Video Link */}
          {safePromoVideo && (
            <section className="rounded-2xl border border-slate-200 bg-slate-50 text-slate-900 p-5 flex items-center justify-between gap-4">
              <div className="flex items-center gap-3">
                <Video className="w-5 h-5" style={{ color: cfg.primaryColor }} />
                <div>
                  <div className="font-bold text-sm">Promotional Video</div>
                  <div className="text-xs text-slate-500">Watch the official event preview</div>
                </div>
              </div>
              <a
                href={safePromoVideo}
                target="_blank"
                rel="noreferrer"
                className="px-4 py-2 rounded-xl text-xs font-bold text-white"
                style={{ backgroundColor: cfg.primaryColor }}
              >
                Watch Video
              </a>
            </section>
          )}
        </div>

        {/* Right: Ticket Categories & Registration Form */}
        <aside id="register-section" className="lg:col-span-5">
          <div className="sticky top-20 rounded-3xl border border-slate-200 bg-white text-slate-900 shadow-xl p-6 space-y-6">
            <div className="flex items-center justify-between">
              <div>
                <h3 className="text-xl font-extrabold">Register for Free</h3>
                <p className="text-xs text-slate-500 mt-0.5">Instant confirmation &amp; QR pass</p>
              </div>
              <span
                className="px-3 py-1 rounded-full text-xs font-bold text-white"
                style={{ backgroundColor: cfg.primaryColor }}
              >
                Free Pass
              </span>
            </div>

            {!event.registrationOpen && !previewMode ? (
              <div className="rounded-2xl bg-amber-50 border border-amber-200 p-4 text-sm text-amber-900 font-medium">
                {event.registrationClosedReason || 'Registrations are currently closed.'}
              </div>
            ) : (
              <form onSubmit={onSubmitRegistration || ((e) => e.preventDefault())} className="space-y-5">
                {/* Ticket Category Picker */}
                <div className="space-y-2">
                  <label className="block text-sm font-bold text-slate-800">Select Ticket Category</label>
                  <div className="space-y-2.5">
                    {event.ticketCategories.filter((c) => c.active).map((cat) => {
                      const soldOut = cat.remainingSeats <= 0;
                      const isSelected = selectedTicketId === cat.id;
                      return (
                        <button
                          key={cat.id ?? cat.name}
                          type="button"
                          disabled={soldOut && !previewMode}
                          onClick={() => cat.id && onSelectTicket?.(cat.id)}
                          className={`w-full text-left p-3.5 rounded-2xl border transition flex items-start justify-between gap-3 ${
                            soldOut && !previewMode
                              ? 'opacity-50 cursor-not-allowed bg-slate-50 border-slate-200'
                              : isSelected
                              ? 'border-indigo-600 bg-indigo-50/70 ring-2 ring-indigo-200'
                              : 'border-slate-200 hover:border-slate-300 bg-white'
                          }`}
                        >
                          <div>
                            <div className="font-bold text-sm text-slate-900">{cat.name}</div>
                            {cat.description && <p className="text-xs text-slate-500 mt-0.5">{cat.description}</p>}
                          </div>
                          <div className="text-right shrink-0">
                            <span
                              className={`inline-block text-xs font-bold px-2.5 py-0.5 rounded-full ${
                                soldOut ? 'bg-rose-100 text-rose-700' : 'bg-emerald-100 text-emerald-800'
                              }`}
                            >
                              {soldOut ? 'Sold Out' : `${cat.remainingSeats} left`}
                            </span>
                            <div className="text-[11px] text-slate-400 mt-1">Free</div>
                          </div>
                        </button>
                      );
                    })}
                  </div>
                </div>

                <div className="border-t border-slate-100 pt-4">
                  <DynamicFormRenderer
                    fields={event.formFields}
                    answers={answers}
                    errors={fieldErrors}
                    onChange={(k, v) => onAnswerChange?.(k, v)}
                    disabled={previewMode || submitting}
                  />
                </div>

                {submitError && (
                  <div className="rounded-xl bg-rose-50 border border-rose-200 px-3.5 py-2.5 text-xs font-semibold text-rose-700">
                    {submitError}
                  </div>
                )}

                <button
                  type="submit"
                  disabled={previewMode || submitting || !selectedTicketId}
                  className="w-full py-3.5 rounded-xl font-bold text-white shadow-md hover:opacity-95 transition disabled:opacity-50"
                  style={{ backgroundColor: cfg.primaryColor }}
                >
                  {previewMode ? 'Preview Mode (Submit Disabled)' : submitting ? 'Completing Registration...' : 'Complete Free Registration'}
                </button>
              </form>
            )}

            {!previewMode && onOpenReport && (
              <div className="pt-2 border-t border-slate-100 text-center">
                <button
                  type="button"
                  onClick={onOpenReport}
                  className="inline-flex items-center gap-1.5 text-xs text-slate-400 hover:text-rose-600 transition"
                >
                  <Flag className="w-3.5 h-3.5" />
                  Report inappropriate event
                </button>
              </div>
            )}
          </div>
        </aside>
      </div>
    </div>
  );
};
