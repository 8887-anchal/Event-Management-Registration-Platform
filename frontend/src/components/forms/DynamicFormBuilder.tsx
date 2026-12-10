import React, { useState } from 'react';
import { ArrowDown, ArrowUp, Plus, Save, Trash2, Sparkles } from 'lucide-react';
import type { FieldType, FormField } from '../../types';

interface Props {
  fields: FormField[];
  onSave: (fields: FormField[]) => Promise<void>;
  saving?: boolean;
}

const FIELD_TYPES: { value: FieldType; label: string }[] = [
  { value: 'SHORT_TEXT', label: 'Short Text' },
  { value: 'LONG_TEXT', label: 'Long Text' },
  { value: 'EMAIL', label: 'Email' },
  { value: 'PHONE', label: 'Phone' },
  { value: 'NUMBER', label: 'Number' },
  { value: 'DROPDOWN', label: 'Dropdown' },
  { value: 'RADIO', label: 'Radio Buttons' },
  { value: 'CHECKBOX', label: 'Checkboxes' },
  { value: 'DATE', label: 'Date' },
  { value: 'FILE_UPLOAD', label: 'File Upload (Bonus)' },
];

const QUICK_PRESETS: Omit<FormField, 'sortOrder'>[] = [
  { fieldKey: 'college_university', label: 'College / University', fieldType: 'SHORT_TEXT', required: true, placeholder: 'Enter institution name', options: [], validationRules: {} },
  { fieldKey: 'course_branch', label: 'Course / Branch', fieldType: 'SHORT_TEXT', required: false, placeholder: 'B.Tech CSE', options: [], validationRules: {} },
  { fieldKey: 'year_of_study', label: 'Year of Study', fieldType: 'DROPDOWN', required: false, placeholder: 'Select year', options: ['1st Year', '2nd Year', '3rd Year', 'Final Year', 'Graduate'], validationRules: {} },
  { fieldKey: 'company', label: 'Company / Organization', fieldType: 'SHORT_TEXT', required: false, placeholder: 'Acme Corp', options: [], validationRules: {} },
  { fieldKey: 'designation', label: 'Designation / Role', fieldType: 'SHORT_TEXT', required: false, placeholder: 'Software Engineer', options: [], validationRules: {} },
  { fieldKey: 'age', label: 'Age', fieldType: 'NUMBER', required: false, placeholder: '21', options: [], validationRules: { minValue: 12, maxValue: 100 } },
  { fieldKey: 'gender', label: 'Gender', fieldType: 'RADIO', required: false, placeholder: '', options: ['Male', 'Female', 'Non-binary', 'Prefer not to say'], validationRules: {} },
  { fieldKey: 'address', label: 'City / Address', fieldType: 'LONG_TEXT', required: false, placeholder: 'Your city and state', options: [], validationRules: {} },
  { fieldKey: 'resume_id', label: 'Resume / Student ID', fieldType: 'FILE_UPLOAD', required: false, placeholder: '', options: [], validationRules: {} },
];

export const DynamicFormBuilder: React.FC<Props> = ({ fields: initialFields, onSave, saving = false }) => {
  const [fields, setFields] = useState<FormField[]>(() =>
    initialFields.map((f, idx) => ({ ...f, sortOrder: idx, options: f.options || [], validationRules: f.validationRules || {} }))
  );

  const addCustomField = () => {
    const idx = fields.length + 1;
    setFields((prev) => [
      ...prev,
      {
        fieldKey: `custom_field_${idx}`,
        label: `Custom Field ${idx}`,
        fieldType: 'SHORT_TEXT',
        required: false,
        placeholder: '',
        options: [],
        validationRules: {},
        sortOrder: prev.length,
      },
    ]);
  };

  const addPreset = (preset: Omit<FormField, 'sortOrder'>) => {
    if (fields.some((f) => f.fieldKey === preset.fieldKey)) return;
    setFields((prev) => [...prev, { ...preset, sortOrder: prev.length }]);
  };

  const updateField = (index: number, patch: Partial<FormField>) => {
    setFields((prev) =>
      prev.map((item, idx) => {
        if (idx !== index) return item;
        const updated = { ...item, ...patch };
        if (patch.label !== undefined && item.fieldKey.startsWith('custom_field_')) {
          updated.fieldKey = patch.label.toLowerCase().replace(/[^a-z0-9]+/g, '_').replace(/^_|_$/g, '') || item.fieldKey;
        }
        return updated;
      })
    );
  };

  const moveField = (index: number, delta: -1 | 1) => {
    const target = index + delta;
    if (target < 0 || target >= fields.length) return;
    const copy = [...fields];
    const [removed] = copy.splice(index, 1);
    copy.splice(target, 0, removed);
    setFields(copy.map((f, idx) => ({ ...f, sortOrder: idx })));
  };

  const removeField = (index: number) => {
    if (fields.length <= 1) return;
    setFields((prev) => prev.filter((_, idx) => idx !== index).map((f, idx) => ({ ...f, sortOrder: idx })));
  };

  const needsOptions = (t: FieldType) => t === 'DROPDOWN' || t === 'RADIO' || t === 'CHECKBOX';

  return (
    <div className="space-y-6">
      {/* Quick Presets */}
      <div className="bg-indigo-50/70 border border-indigo-100 rounded-2xl p-4">
        <div className="flex items-center gap-2 text-xs font-bold uppercase tracking-wider text-indigo-700 mb-3">
          <Sparkles className="w-4 h-4" />
          One-Click Participant Field Presets
        </div>
        <div className="flex flex-wrap gap-2">
          {QUICK_PRESETS.map((preset) => {
            const exists = fields.some((f) => f.fieldKey === preset.fieldKey);
            return (
              <button
                key={preset.fieldKey}
                type="button"
                disabled={exists}
                onClick={() => addPreset(preset)}
                className={`px-3 py-1.5 rounded-xl text-xs font-semibold border transition ${
                  exists
                    ? 'bg-white/60 text-slate-400 border-slate-200 cursor-not-allowed'
                    : 'bg-white text-indigo-700 border-indigo-200 hover:bg-indigo-600 hover:text-white'
                }`}
              >
                + {preset.label}
              </button>
            );
          })}
        </div>
      </div>

      {/* Field Cards */}
      <div className="space-y-4">
        {fields.map((field, index) => (
          <div key={`${field.fieldKey}-${index}`} className="bg-white border border-slate-200 rounded-2xl p-4 sm:p-5 shadow-sm space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div className="flex items-center gap-2">
                <span className="w-7 h-7 rounded-lg bg-slate-100 text-slate-700 text-xs font-bold flex items-center justify-center">
                  {index + 1}
                </span>
                <span className="text-sm font-bold text-slate-900">{field.label || 'Untitled Field'}</span>
                <span className="text-xs px-2 py-0.5 rounded-md bg-slate-100 text-slate-600 font-mono">{field.fieldKey}</span>
              </div>

              <div className="flex items-center gap-1.5">
                <button
                  type="button"
                  onClick={() => moveField(index, -1)}
                  disabled={index === 0}
                  className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-50 disabled:opacity-40"
                  title="Move Up"
                >
                  <ArrowUp className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => moveField(index, 1)}
                  disabled={index === fields.length - 1}
                  className="p-1.5 rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-50 disabled:opacity-40"
                  title="Move Down"
                >
                  <ArrowDown className="w-4 h-4" />
                </button>
                <button
                  type="button"
                  onClick={() => removeField(index)}
                  disabled={fields.length <= 1}
                  className="p-1.5 rounded-lg border border-rose-200 text-rose-600 hover:bg-rose-50 disabled:opacity-40"
                  title="Remove Field"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-4 gap-3">
              <div>
                <label className="block text-xs font-semibold text-slate-600 mb-1">Field Label</label>
                <input
                  type="text"
                  value={field.label}
                  onChange={(e) => updateField(index, { label: e.target.value })}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-600 mb-1">Field Type</label>
                <select
                  value={field.fieldType}
                  onChange={(e) => {
                    const nextType = e.target.value as FieldType;
                    updateField(index, {
                      fieldType: nextType,
                      options: needsOptions(nextType) && field.options.length === 0 ? ['Option 1', 'Option 2'] : field.options,
                    });
                  }}
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm bg-white"
                >
                  {FIELD_TYPES.map((t) => (
                    <option key={t.value} value={t.value}>
                      {t.label}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-xs font-semibold text-slate-600 mb-1">Placeholder</label>
                <input
                  type="text"
                  value={field.placeholder || ''}
                  onChange={(e) => updateField(index, { placeholder: e.target.value })}
                  placeholder="Optional hint text"
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>

              <div className="flex items-end pb-2">
                <label className="inline-flex items-center gap-2 cursor-pointer select-none">
                  <input
                    type="checkbox"
                    checked={field.required}
                    onChange={(e) => updateField(index, { required: e.target.checked })}
                    className="w-4 h-4 rounded text-indigo-600"
                  />
                  <span className="text-sm font-semibold text-slate-700">Mandatory Field</span>
                </label>
              </div>
            </div>

            {needsOptions(field.fieldType) && (
              <div>
                <label className="block text-xs font-semibold text-slate-600 mb-1">
                  Options (comma-separated)
                </label>
                <input
                  type="text"
                  value={field.options.join(', ')}
                  onChange={(e) =>
                    updateField(index, {
                      options: e.target.value
                        .split(',')
                        .map((s) => s.trim())
                        .filter(Boolean),
                    })
                  }
                  placeholder="Option A, Option B, Option C"
                  className="w-full rounded-xl border border-slate-300 px-3 py-2 text-sm"
                />
              </div>
            )}

            {(field.fieldType === 'SHORT_TEXT' || field.fieldType === 'LONG_TEXT') && (
              <div className="grid grid-cols-2 gap-3 max-w-md">
                <div>
                  <label className="block text-xs font-semibold text-slate-500 mb-1">Min Length (Bonus)</label>
                  <input
                    type="number"
                    min={0}
                    value={field.validationRules?.minLength ?? ''}
                    onChange={(e) =>
                      updateField(index, {
                        validationRules: {
                          ...field.validationRules,
                          minLength: e.target.value ? Number(e.target.value) : undefined,
                        },
                      })
                    }
                    className="w-full rounded-xl border border-slate-200 px-3 py-1.5 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-500 mb-1">Max Length (Bonus)</label>
                  <input
                    type="number"
                    min={1}
                    value={field.validationRules?.maxLength ?? ''}
                    onChange={(e) =>
                      updateField(index, {
                        validationRules: {
                          ...field.validationRules,
                          maxLength: e.target.value ? Number(e.target.value) : undefined,
                        },
                      })
                    }
                    className="w-full rounded-xl border border-slate-200 px-3 py-1.5 text-sm"
                  />
                </div>
              </div>
            )}

            {field.fieldType === 'NUMBER' && (
              <div className="grid grid-cols-2 gap-3 max-w-md">
                <div>
                  <label className="block text-xs font-semibold text-slate-500 mb-1">Min Value (Bonus)</label>
                  <input
                    type="number"
                    value={field.validationRules?.minValue ?? ''}
                    onChange={(e) =>
                      updateField(index, {
                        validationRules: {
                          ...field.validationRules,
                          minValue: e.target.value ? Number(e.target.value) : undefined,
                        },
                      })
                    }
                    className="w-full rounded-xl border border-slate-200 px-3 py-1.5 text-sm"
                  />
                </div>
                <div>
                  <label className="block text-xs font-semibold text-slate-500 mb-1">Max Value (Bonus)</label>
                  <input
                    type="number"
                    value={field.validationRules?.maxValue ?? ''}
                    onChange={(e) =>
                      updateField(index, {
                        validationRules: {
                          ...field.validationRules,
                          maxValue: e.target.value ? Number(e.target.value) : undefined,
                        },
                      })
                    }
                    className="w-full rounded-xl border border-slate-200 px-3 py-1.5 text-sm"
                  />
                </div>
              </div>
            )}
          </div>
        ))}
      </div>

      <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
        <button
          type="button"
          onClick={addCustomField}
          className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl border border-slate-300 bg-white text-sm font-semibold text-slate-700 hover:bg-slate-50"
        >
          <Plus className="w-4 h-4" />
          Add Custom Field
        </button>

        <button
          type="button"
          disabled={saving}
          onClick={() => onSave(fields)}
          className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white text-sm font-semibold shadow-sm disabled:opacity-60"
        >
          <Save className="w-4 h-4" />
          {saving ? 'Saving Form...' : 'Save Registration Form'}
        </button>
      </div>
    </div>
  );
};
