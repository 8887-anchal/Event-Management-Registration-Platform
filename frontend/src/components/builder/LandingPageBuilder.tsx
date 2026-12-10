import React, { useState } from 'react';
import {
  ArrowDown,
  ArrowUp,
  Eye,
  EyeOff,
  GripVertical,
  Maximize2,
  Palette,
  Plus,
  Save,
  Trash2,
  Upload,
  X,
} from 'lucide-react';
import { api, getErrorMessage } from '../../api/client';
import { useToast } from '../../context/ToastContext';
import type { EventDetail, LandingConfig, LandingSection, LandingSectionType } from '../../types';
import { PublicLandingRenderer } from '../landing/PublicLandingRenderer';

interface Props {
  event: EventDetail;
  onSave: (config: LandingConfig) => Promise<void>;
  saving?: boolean;
}

const TEMPLATES = [
  { id: 'modern-summit', name: 'Modern Summit', desc: 'Bold gradient hero with structured sections' },
  { id: 'tech-minimal', name: 'Tech Minimal', desc: 'Clean editorial layout with crisp typography' },
  { id: 'vibrant-fest', name: 'Vibrant Fest', desc: 'High-energy gradient split showcase' },
];

const COLOR_PRESETS = [
  { name: 'Indigo Summit', primary: '#4f46e5', accent: '#06b6d4', bg: '#ffffff', text: '#0f172a' },
  { name: 'Emerald Tech', primary: '#059669', accent: '#0d9488', bg: '#ffffff', text: '#0f172a' },
  { name: 'Midnight Studio', primary: '#6366f1', accent: '#22d3ee', bg: '#0f172a', text: '#f8fafc' },
  { name: 'Warm Coral', primary: '#e11d48', accent: '#f59e0b', bg: '#fffbeb', text: '#1e293b' },
];

const AVAILABLE_SECTION_TYPES: { type: LandingSectionType; defaultTitle: string }[] = [
  { type: 'ABOUT', defaultTitle: 'About the Event' },
  { type: 'SCHEDULE', defaultTitle: 'Event Schedule' },
  { type: 'SPEAKERS', defaultTitle: 'Speakers & Guests' },
  { type: 'SPONSORS', defaultTitle: 'Sponsors' },
  { type: 'VENUE', defaultTitle: 'Venue Details' },
  { type: 'FAQS', defaultTitle: 'Frequently Asked Questions' },
  { type: 'CONTACT', defaultTitle: 'Contact Information' },
];

export const LandingPageBuilder: React.FC<Props> = ({ event, onSave, saving = false }) => {
  const { showToast } = useToast();
  const [config, setConfig] = useState<LandingConfig>(() => ({
    ...event.landingConfig,
    highlights: event.landingConfig.highlights || [],
    sections: [...(event.landingConfig.sections || [])].sort((a, b) => a.orderIndex - b.orderIndex),
  }));
  const [showSplitPreview, setShowSplitPreview] = useState(true);
  const [fullPreview, setFullPreview] = useState(false);
  const [dragIndex, setDragIndex] = useState<number | null>(null);
  const [uploadingBanner, setUploadingBanner] = useState(false);

  const updateConfig = (patch: Partial<LandingConfig>) => {
    setConfig((prev) => ({ ...prev, ...patch }));
  };

  const handleBannerUpload = async (file: File | undefined) => {
    if (!file) return;
    setUploadingBanner(true);
    try {
      const fd = new FormData();
      fd.append('file', file);
      const res = await api.post<{ url: string }>('/api/media/upload', fd);
      updateConfig({ customBannerUrl: res.data.url });
      showToast('Banner image uploaded', 'success');
    } catch (err) {
      showToast(getErrorMessage(err, 'Banner upload failed'), 'error');
    } finally {
      setUploadingBanner(false);
    }
  };

  const reorderSections = (fromIdx: number, toIdx: number) => {
    if (fromIdx === toIdx || toIdx < 0 || toIdx >= config.sections.length) return;
    const copy = [...config.sections];
    const [moved] = copy.splice(fromIdx, 1);
    copy.splice(toIdx, 0, moved);
    updateConfig({
      sections: copy.map((sec, idx) => ({ ...sec, orderIndex: idx })),
    });
  };

  const addSection = (type: LandingSectionType, defaultTitle: string) => {
    const newSec: LandingSection = {
      id: `sec-${type.toLowerCase()}-${Date.now()}`,
      type,
      title: defaultTitle,
      visible: true,
      orderIndex: config.sections.length,
      content: type === 'ABOUT' ? { body: event.description } : type === 'VENUE' ? { location: event.venueLocation, mode: event.mode, instructions: '' } : type === 'CONTACT' ? { email: event.contactEmail, phone: event.contactPhone || '', organizer: event.organizerName } : { items: [] },
    };
    updateConfig({ sections: [...config.sections, newSec] });
  };

  const updateSection = (idx: number, patch: Partial<LandingSection>) => {
    updateConfig({
      sections: config.sections.map((s, i) => (i === idx ? { ...s, ...patch } : s)),
    });
  };

  const removeSection = (idx: number) => {
    updateConfig({
      sections: config.sections
        .filter((_, i) => i !== idx)
        .map((s, i) => ({ ...s, orderIndex: i })),
    });
  };

  const renderSectionEditor = (sec: LandingSection, idx: number) => {
    const content = sec.content || {};
    const updateContent = (nextContent: Record<string, any>) => {
      updateSection(idx, { content: { ...content, ...nextContent } });
    };

    if (sec.type === 'ABOUT') {
      return (
        <textarea
          rows={3}
          value={content.body || ''}
          onChange={(e) => updateContent({ body: e.target.value })}
          placeholder="Tell attendees why they should join..."
          className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
        />
      );
    }

    if (sec.type === 'VENUE') {
      return (
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
          <input
            type="text"
            value={content.location || ''}
            onChange={(e) => updateContent({ location: e.target.value })}
            placeholder="Venue address or link"
            className="rounded-xl border border-slate-300 px-3 py-2 text-sm"
          />
          <input
            type="text"
            value={content.instructions || ''}
            onChange={(e) => updateContent({ instructions: e.target.value })}
            placeholder="Arrival / parking / stream instructions"
            className="rounded-xl border border-slate-300 px-3 py-2 text-sm"
          />
        </div>
      );
    }

    if (sec.type === 'CONTACT') {
      return (
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
          <input
            type="text"
            value={content.organizer || ''}
            onChange={(e) => updateContent({ organizer: e.target.value })}
            placeholder="Organizer name"
            className="rounded-xl border border-slate-300 px-3 py-2 text-sm"
          />
          <input
            type="email"
            value={content.email || ''}
            onChange={(e) => updateContent({ email: e.target.value })}
            placeholder="Contact email"
            className="rounded-xl border border-slate-300 px-3 py-2 text-sm"
          />
          <input
            type="text"
            value={content.phone || ''}
            onChange={(e) => updateContent({ phone: e.target.value })}
            placeholder="Contact phone"
            className="rounded-xl border border-slate-300 px-3 py-2 text-sm"
          />
        </div>
      );
    }

    // List-based sections: SCHEDULE, SPEAKERS, SPONSORS, FAQS
    const items: any[] = Array.isArray(content.items) ? content.items : [];
    const setItems = (next: any[]) => updateContent({ items: next });

    return (
      <div className="space-y-2.5">
        {items.map((item, itemIdx) => (
          <div key={itemIdx} className="p-3 rounded-xl bg-slate-50 border border-slate-200 space-y-2">
            <div className="flex justify-between items-center">
              <span className="text-xs font-bold text-slate-500">Item #{itemIdx + 1}</span>
              <button
                type="button"
                onClick={() => setItems(items.filter((_, i) => i !== itemIdx))}
                className="text-xs text-rose-600 hover:underline"
              >
                Remove
              </button>
            </div>
            {sec.type === 'SCHEDULE' && (
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                <input
                  type="text"
                  value={item.time || ''}
                  onChange={(e) => setItems(items.map((x, i) => (i === itemIdx ? { ...x, time: e.target.value } : x)))}
                  placeholder="10:00 AM"
                  className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs bg-white"
                />
                <input
                  type="text"
                  value={item.title || ''}
                  onChange={(e) => setItems(items.map((x, i) => (i === itemIdx ? { ...x, title: e.target.value } : x)))}
                  placeholder="Session title"
                  className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs bg-white sm:col-span-2"
                />
                <input
                  type="text"
                  value={item.speaker || ''}
                  onChange={(e) => setItems(items.map((x, i) => (i === itemIdx ? { ...x, speaker: e.target.value } : x)))}
                  placeholder="Speaker name"
                  className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs bg-white"
                />
                <input
                  type="text"
                  value={item.description || ''}
                  onChange={(e) => setItems(items.map((x, i) => (i === itemIdx ? { ...x, description: e.target.value } : x)))}
                  placeholder="Short description"
                  className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs bg-white sm:col-span-2"
                />
              </div>
            )}
            {sec.type === 'SPEAKERS' && (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                <input
                  type="text"
                  value={item.name || ''}
                  onChange={(e) => setItems(items.map((x, i) => (i === itemIdx ? { ...x, name: e.target.value } : x)))}
                  placeholder="Speaker name"
                  className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs bg-white"
                />
                <input
                  type="text"
                  value={item.role || ''}
                  onChange={(e) => setItems(items.map((x, i) => (i === itemIdx ? { ...x, role: e.target.value } : x)))}
                  placeholder="Role & Company"
                  className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs bg-white"
                />
                <input
                  type="text"
                  value={item.bio || ''}
                  onChange={(e) => setItems(items.map((x, i) => (i === itemIdx ? { ...x, bio: e.target.value } : x)))}
                  placeholder="Short bio"
                  className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs bg-white sm:col-span-2"
                />
              </div>
            )}
            {sec.type === 'SPONSORS' && (
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2">
                <input
                  type="text"
                  value={item.name || ''}
                  onChange={(e) => setItems(items.map((x, i) => (i === itemIdx ? { ...x, name: e.target.value } : x)))}
                  placeholder="Sponsor name"
                  className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs bg-white"
                />
                <input
                  type="text"
                  value={item.tier || ''}
                  onChange={(e) => setItems(items.map((x, i) => (i === itemIdx ? { ...x, tier: e.target.value } : x)))}
                  placeholder="Gold / Platinum"
                  className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs bg-white"
                />
                <input
                  type="url"
                  value={item.website || ''}
                  onChange={(e) => setItems(items.map((x, i) => (i === itemIdx ? { ...x, website: e.target.value } : x)))}
                  placeholder="https://sponsor.com"
                  className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs bg-white"
                />
              </div>
            )}
            {sec.type === 'FAQS' && (
              <div className="space-y-2">
                <input
                  type="text"
                  value={item.question || ''}
                  onChange={(e) => setItems(items.map((x, i) => (i === itemIdx ? { ...x, question: e.target.value } : x)))}
                  placeholder="Question"
                  className="w-full rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs bg-white"
                />
                <input
                  type="text"
                  value={item.answer || ''}
                  onChange={(e) => setItems(items.map((x, i) => (i === itemIdx ? { ...x, answer: e.target.value } : x)))}
                  placeholder="Answer"
                  className="w-full rounded-lg border border-slate-300 px-2.5 py-1.5 text-xs bg-white"
                />
              </div>
            )}
          </div>
        ))}
        <button
          type="button"
          onClick={() => {
            const blank =
              sec.type === 'SCHEDULE'
                ? { time: '11:00 AM', title: '', speaker: '', description: '' }
                : sec.type === 'SPEAKERS'
                ? { name: '', role: '', bio: '' }
                : sec.type === 'SPONSORS'
                ? { name: '', tier: 'Gold', website: '' }
                : { question: '', answer: '' };
            setItems([...items, blank]);
          }}
          className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-dashed border-indigo-300 text-xs font-semibold text-indigo-700 hover:bg-indigo-50"
        >
          <Plus className="w-3.5 h-3.5" />
          Add {sec.type === 'FAQS' ? 'FAQ' : sec.type === 'SCHEDULE' ? 'Session' : 'Entry'}
        </button>
      </div>
    );
  };

  return (
    <div className="space-y-5">
      {/* Builder Toolbar */}
      <div className="flex flex-wrap items-center justify-between gap-3 bg-white border border-slate-200 rounded-2xl p-4 shadow-sm">
        <div>
          <h3 className="font-bold text-slate-900">No-Code Landing Page Builder</h3>
          <p className="text-xs text-slate-500">Drag-and-drop sections, choose templates, customize colors &amp; preview live.</p>
        </div>
        <div className="flex flex-wrap items-center gap-2.5">
          <button
            type="button"
            onClick={() => setShowSplitPreview((v) => !v)}
            className="hidden xl:inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl border border-slate-300 text-xs font-semibold text-slate-700 hover:bg-slate-50"
          >
            <Eye className="w-4 h-4" />
            {showSplitPreview ? 'Hide Split Preview' : 'Show Split Preview'}
          </button>
          <button
            type="button"
            onClick={() => setFullPreview(true)}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl border border-indigo-200 bg-indigo-50 text-xs font-semibold text-indigo-700 hover:bg-indigo-100"
          >
            <Maximize2 className="w-4 h-4" />
            Full Preview
          </button>
          <button
            type="button"
            disabled={saving}
            onClick={() => onSave(config)}
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold shadow-sm disabled:opacity-60"
          >
            <Save className="w-4 h-4" />
            {saving ? 'Saving...' : 'Save Landing Page'}
          </button>
        </div>
      </div>

      <div className={`grid grid-cols-1 ${showSplitPreview ? 'xl:grid-cols-12' : ''} gap-6`}>
        {/* Editor Column */}
        <div className={`${showSplitPreview ? 'xl:col-span-6' : ''} space-y-5`}>
          {/* Template & Theme Card */}
          <div className="bg-white border border-slate-200 rounded-2xl p-5 space-y-5">
            <div className="flex items-center gap-2 font-bold text-slate-900 text-sm">
              <Palette className="w-4 h-4 text-indigo-600" />
              1. Template, Colors &amp; Typography
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
              {TEMPLATES.map((tpl) => (
                <button
                  key={tpl.id}
                  type="button"
                  onClick={() => updateConfig({ templateId: tpl.id })}
                  className={`p-3 rounded-xl border text-left transition ${
                    config.templateId === tpl.id
                      ? 'border-indigo-600 bg-indigo-50 ring-2 ring-indigo-200'
                      : 'border-slate-200 hover:border-slate-300'
                  }`}
                >
                  <div className="font-bold text-xs text-slate-900">{tpl.name}</div>
                  <div className="text-[11px] text-slate-500 mt-0.5">{tpl.desc}</div>
                </button>
              ))}
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <span className="text-xs font-semibold text-slate-500 mr-1">Quick Themes:</span>
              {COLOR_PRESETS.map((p) => (
                <button
                  key={p.name}
                  type="button"
                  onClick={() =>
                    updateConfig({
                      primaryColor: p.primary,
                      accentColor: p.accent,
                      backgroundColor: p.bg,
                      textColor: p.text,
                    })
                  }
                  className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full border border-slate-200 text-xs font-medium hover:bg-slate-50"
                >
                  <span className="w-3 h-3 rounded-full" style={{ backgroundColor: p.primary }} />
                  {p.name}
                </button>
              ))}
            </div>

            <div className="grid grid-cols-2 sm:grid-cols-5 gap-3">
              <label className="text-xs font-semibold text-slate-600 space-y-1">
                <span>Primary</span>
                <input
                  type="color"
                  value={config.primaryColor}
                  onChange={(e) => updateConfig({ primaryColor: e.target.value })}
                  className="block w-full h-9 rounded-lg border border-slate-200 cursor-pointer"
                />
              </label>
              <label className="text-xs font-semibold text-slate-600 space-y-1">
                <span>Accent</span>
                <input
                  type="color"
                  value={config.accentColor}
                  onChange={(e) => updateConfig({ accentColor: e.target.value })}
                  className="block w-full h-9 rounded-lg border border-slate-200 cursor-pointer"
                />
              </label>
              <label className="text-xs font-semibold text-slate-600 space-y-1">
                <span>Background</span>
                <input
                  type="color"
                  value={config.backgroundColor}
                  onChange={(e) => updateConfig({ backgroundColor: e.target.value })}
                  className="block w-full h-9 rounded-lg border border-slate-200 cursor-pointer"
                />
              </label>
              <label className="text-xs font-semibold text-slate-600 space-y-1">
                <span>Text</span>
                <input
                  type="color"
                  value={config.textColor}
                  onChange={(e) => updateConfig({ textColor: e.target.value })}
                  className="block w-full h-9 rounded-lg border border-slate-200 cursor-pointer"
                />
              </label>
              <label className="text-xs font-semibold text-slate-600 space-y-1 col-span-2 sm:col-span-1">
                <span>Font</span>
                <select
                  value={config.fontFamily}
                  onChange={(e) => updateConfig({ fontFamily: e.target.value })}
                  className="w-full h-9 rounded-lg border border-slate-300 px-2 text-xs bg-white"
                >
                  <option value="Inter">Inter</option>
                  <option value="Plus Jakarta Sans">Plus Jakarta</option>
                  <option value="Space Grotesk">Space Grotesk</option>
                  <option value="Playfair Display">Playfair Serif</option>
                </select>
              </label>
            </div>
          </div>

          {/* Hero Content & Highlights */}
          <div className="bg-white border border-slate-200 rounded-2xl p-5 space-y-4">
            <h4 className="font-bold text-slate-900 text-sm">2. Hero Heading, Banner &amp; Highlights</h4>
            <div className="space-y-3">
              <div>
                <label className="block text-xs font-semibold text-slate-600 mb-1">Hero Heading</label>
                <input
                  type="text"
                  value={config.heroTitle}
                  onChange={(e) => updateConfig({ heroTitle: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-600 mb-1">Subtitle / Tagline</label>
                <input
                  type="text"
                  value={config.heroSubtitle || ''}
                  onChange={(e) => updateConfig({ heroSubtitle: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-600 mb-1">Custom Hero Banner Image</label>
                <div className="flex gap-2">
                  <input
                    type="text"
                    value={config.customBannerUrl || ''}
                    onChange={(e) => updateConfig({ customBannerUrl: e.target.value })}
                    placeholder="https://... or upload image"
                    className="flex-1 rounded-xl border border-slate-300 px-3 py-2 text-sm"
                  />
                  <label className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl border border-slate-300 text-xs font-semibold cursor-pointer hover:bg-slate-50">
                    <Upload className="w-4 h-4" />
                    {uploadingBanner ? 'Uploading...' : 'Upload'}
                    <input
                      type="file"
                      accept="image/png,image/jpeg,image/webp"
                      className="hidden"
                      onChange={(e) => handleBannerUpload(e.target.files?.[0])}
                    />
                  </label>
                </div>
              </div>
              <div>
                <label className="block text-xs font-semibold text-slate-600 mb-1">Key Event Highlights</label>
                <div className="space-y-2">
                  {(config.highlights || []).map((hl, i) => (
                    <div key={i} className="flex gap-2">
                      <input
                        type="text"
                        value={hl}
                        onChange={(e) =>
                          updateConfig({
                            highlights: config.highlights.map((x, idx) => (idx === i ? e.target.value : x)),
                          })
                        }
                        className="flex-1 rounded-xl border border-slate-300 px-3 py-1.5 text-sm"
                      />
                      <button
                        type="button"
                        onClick={() =>
                          updateConfig({ highlights: config.highlights.filter((_, idx) => idx !== i) })
                        }
                        className="p-2 text-rose-600 hover:bg-rose-50 rounded-lg"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  ))}
                  <button
                    type="button"
                    onClick={() => updateConfig({ highlights: [...(config.highlights || []), ''] })}
                    className="inline-flex items-center gap-1 text-xs font-semibold text-indigo-600 hover:underline"
                  >
                    <Plus className="w-3.5 h-3.5" /> Add Highlight
                  </button>
                </div>
              </div>
            </div>
          </div>

          {/* Drag-and-Drop Sections */}
          <div className="bg-white border border-slate-200 rounded-2xl p-5 space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h4 className="font-bold text-slate-900 text-sm">3. Page Sections (Drag &amp; Drop to Reorder)</h4>
            </div>

            <div className="flex flex-wrap gap-1.5">
              {AVAILABLE_SECTION_TYPES.map((st) => (
                <button
                  key={st.type}
                  type="button"
                  onClick={() => addSection(st.type, st.defaultTitle)}
                  className="px-2.5 py-1 rounded-lg border border-slate-200 text-xs font-semibold text-slate-700 hover:bg-indigo-50 hover:text-indigo-700"
                >
                  + {st.type}
                </button>
              ))}
            </div>

            <div className="space-y-3">
              {config.sections.map((sec, idx) => (
                <div
                  key={sec.id}
                  draggable
                  onDragStart={() => setDragIndex(idx)}
                  onDragOver={(e) => e.preventDefault()}
                  onDrop={() => {
                    if (dragIndex !== null) reorderSections(dragIndex, idx);
                    setDragIndex(null);
                  }}
                  className={`rounded-2xl border p-4 space-y-3 transition ${
                    dragIndex === idx ? 'border-indigo-500 bg-indigo-50/40' : 'border-slate-200 bg-white'
                  }`}
                >
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <div className="flex items-center gap-2 flex-1 min-w-[200px]">
                      <GripVertical className="w-4 h-4 text-slate-400 cursor-grab shrink-0" />
                      <span className="text-[11px] font-bold px-2 py-0.5 rounded bg-slate-100 text-slate-600">
                        {sec.type}
                      </span>
                      <input
                        type="text"
                        value={sec.title}
                        onChange={(e) => updateSection(idx, { title: e.target.value })}
                        className="font-bold text-sm text-slate-900 border-b border-transparent focus:border-indigo-400 focus:outline-none flex-1"
                      />
                    </div>
                    <div className="flex items-center gap-1">
                      <button
                        type="button"
                        onClick={() => updateSection(idx, { visible: !sec.visible })}
                        className="p-1.5 rounded-lg hover:bg-slate-100 text-slate-600"
                        title={sec.visible ? 'Hide section' : 'Show section'}
                      >
                        {sec.visible ? <Eye className="w-4 h-4 text-emerald-600" /> : <EyeOff className="w-4 h-4 text-slate-400" />}
                      </button>
                      <button
                        type="button"
                        onClick={() => reorderSections(idx, idx - 1)}
                        disabled={idx === 0}
                        className="p-1.5 rounded-lg hover:bg-slate-100 text-slate-600 disabled:opacity-30"
                      >
                        <ArrowUp className="w-4 h-4" />
                      </button>
                      <button
                        type="button"
                        onClick={() => reorderSections(idx, idx + 1)}
                        disabled={idx === config.sections.length - 1}
                        className="p-1.5 rounded-lg hover:bg-slate-100 text-slate-600 disabled:opacity-30"
                      >
                        <ArrowDown className="w-4 h-4" />
                      </button>
                      <button
                        type="button"
                        onClick={() => removeSection(idx)}
                        className="p-1.5 rounded-lg hover:bg-rose-50 text-rose-600"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  </div>
                  {renderSectionEditor(sec, idx)}
                </div>
              ))}
            </div>
          </div>
        </div>

        {/* Live Split Preview */}
        {showSplitPreview && (
          <div className="xl:col-span-6 hidden xl:block">
            <div className="sticky top-20 rounded-2xl border border-slate-300 bg-white overflow-hidden shadow-lg">
              <div className="px-4 py-2.5 bg-slate-900 text-white text-xs font-semibold flex items-center justify-between">
                <span>Live Preview — /event/{event.slug}</span>
                <span className="text-slate-400">{config.templateId}</span>
              </div>
              <div className="max-h-[78vh] overflow-y-auto custom-scrollbar">
                <PublicLandingRenderer event={event} landingOverride={config} previewMode />
              </div>
            </div>
          </div>
        )}
      </div>

      {/* Fullscreen Preview Modal */}
      {fullPreview && (
        <div className="fixed inset-0 z-50 bg-slate-950/80 backdrop-blur-sm flex flex-col">
          <div className="bg-slate-900 text-white px-6 py-3 flex items-center justify-between border-b border-slate-800">
            <span className="text-sm font-bold">Landing Page Preview — {config.heroTitle}</span>
            <button
              type="button"
              onClick={() => setFullPreview(false)}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs font-semibold"
            >
              <X className="w-4 h-4" /> Close Preview
            </button>
          </div>
          <div className="flex-1 overflow-y-auto bg-white">
            <PublicLandingRenderer event={event} landingOverride={config} previewMode />
          </div>
        </div>
      )}
    </div>
  );
};
