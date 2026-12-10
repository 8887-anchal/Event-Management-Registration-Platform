import React, { useState } from 'react';
import { Upload, FileCheck2, Loader2 } from 'lucide-react';
import { api, getErrorMessage } from '../../api/client';
import type { FormField } from '../../types';

interface Props {
  fields: FormField[];
  answers: Record<string, any>;
  errors: Record<string, string>;
  onChange: (fieldKey: string, value: any) => void;
  disabled?: boolean;
}

export const DynamicFormRenderer: React.FC<Props> = ({
  fields,
  answers,
  errors,
  onChange,
  disabled = false,
}) => {
  const [uploadingKey, setUploadingKey] = useState<string | null>(null);
  const [uploadError, setUploadError] = useState<Record<string, string>>({});

  const handleFileUpload = async (fieldKey: string, file: File | undefined) => {
    if (!file) return;
    setUploadingKey(fieldKey);
    setUploadError((prev) => ({ ...prev, [fieldKey]: '' }));
    try {
      const formData = new FormData();
      formData.append('file', file);
      const res = await api.post<{ url: string }>('/api/public/registrations/upload', formData);
      onChange(fieldKey, res.data.url);
    } catch (err) {
      setUploadError((prev) => ({ ...prev, [fieldKey]: getErrorMessage(err, 'Upload failed') }));
    } finally {
      setUploadingKey(null);
    }
  };

  const toggleCheckboxOption = (fieldKey: string, option: string) => {
    const current: string[] = Array.isArray(answers[fieldKey]) ? answers[fieldKey] : [];
    if (current.includes(option)) {
      onChange(
        fieldKey,
        current.filter((item) => item !== option)
      );
    } else {
      onChange(fieldKey, [...current, option]);
    }
  };

  return (
    <div className="space-y-4">
      {fields.map((field) => {
        const val = answers[field.fieldKey] ?? '';
        const err = errors[field.fieldKey] || uploadError[field.fieldKey];
        const baseInput = `w-full rounded-xl border px-3.5 py-2.5 text-sm transition focus:outline-none focus:ring-2 ${
          err
            ? 'border-rose-400 focus:ring-rose-200 bg-rose-50/40'
            : 'border-slate-300 focus:border-indigo-500 focus:ring-indigo-100 bg-white'
        }`;

        return (
          <div key={field.fieldKey} className="space-y-1.5">
            <label className="block text-sm font-semibold text-slate-800">
              {field.label}
              {field.required && <span className="text-rose-500 ml-1">*</span>}
            </label>

            {field.fieldType === 'SHORT_TEXT' && (
              <input
                type="text"
                disabled={disabled}
                value={val}
                placeholder={field.placeholder || ''}
                onChange={(e) => onChange(field.fieldKey, e.target.value)}
                className={baseInput}
              />
            )}

            {field.fieldType === 'EMAIL' && (
              <input
                type="email"
                disabled={disabled}
                value={val}
                placeholder={field.placeholder || 'you@example.com'}
                onChange={(e) => onChange(field.fieldKey, e.target.value)}
                className={baseInput}
              />
            )}

            {field.fieldType === 'PHONE' && (
              <input
                type="tel"
                disabled={disabled}
                value={val}
                placeholder={field.placeholder || '+91 98765 43210'}
                onChange={(e) => onChange(field.fieldKey, e.target.value)}
                className={baseInput}
              />
            )}

            {field.fieldType === 'NUMBER' && (
              <input
                type="number"
                disabled={disabled}
                value={val}
                min={field.validationRules?.minValue}
                max={field.validationRules?.maxValue}
                placeholder={field.placeholder || ''}
                onChange={(e) => onChange(field.fieldKey, e.target.value)}
                className={baseInput}
              />
            )}

            {field.fieldType === 'DATE' && (
              <input
                type="date"
                disabled={disabled}
                value={val}
                onChange={(e) => onChange(field.fieldKey, e.target.value)}
                className={baseInput}
              />
            )}

            {field.fieldType === 'LONG_TEXT' && (
              <textarea
                rows={3}
                disabled={disabled}
                value={val}
                placeholder={field.placeholder || ''}
                onChange={(e) => onChange(field.fieldKey, e.target.value)}
                className={baseInput}
              />
            )}

            {field.fieldType === 'DROPDOWN' && (
              <select
                disabled={disabled}
                value={val}
                onChange={(e) => onChange(field.fieldKey, e.target.value)}
                className={baseInput}
              >
                <option value="">{field.placeholder || 'Select an option...'}</option>
                {(field.options || []).map((opt) => (
                  <option key={opt} value={opt}>
                    {opt}
                  </option>
                ))}
              </select>
            )}

            {field.fieldType === 'RADIO' && (
              <div className="flex flex-wrap gap-3 pt-1">
                {(field.options || []).map((opt) => (
                  <label
                    key={opt}
                    className={`inline-flex items-center gap-2 px-3.5 py-2 rounded-xl border text-sm cursor-pointer transition ${
                      val === opt
                        ? 'border-indigo-500 bg-indigo-50 text-indigo-900 font-medium'
                        : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
                    }`}
                  >
                    <input
                      type="radio"
                      name={field.fieldKey}
                      disabled={disabled}
                      checked={val === opt}
                      onChange={() => onChange(field.fieldKey, opt)}
                      className="text-indigo-600 focus:ring-indigo-500"
                    />
                    {opt}
                  </label>
                ))}
              </div>
            )}

            {field.fieldType === 'CHECKBOX' && (
              <div className="flex flex-wrap gap-2.5 pt-1">
                {(field.options || []).map((opt) => {
                  const checked = Array.isArray(val) && val.includes(opt);
                  return (
                    <label
                      key={opt}
                      className={`inline-flex items-center gap-2 px-3.5 py-2 rounded-xl border text-sm cursor-pointer transition ${
                        checked
                          ? 'border-indigo-500 bg-indigo-50 text-indigo-900 font-medium'
                          : 'border-slate-200 bg-white text-slate-700 hover:bg-slate-50'
                      }`}
                    >
                      <input
                        type="checkbox"
                        disabled={disabled}
                        checked={checked}
                        onChange={() => toggleCheckboxOption(field.fieldKey, opt)}
                        className="rounded text-indigo-600 focus:ring-indigo-500"
                      />
                      {opt}
                    </label>
                  );
                })}
              </div>
            )}

            {field.fieldType === 'FILE_UPLOAD' && (
              <div className="space-y-2">
                <label className="flex items-center justify-center gap-2 w-full rounded-xl border-2 border-dashed border-slate-300 bg-slate-50 hover:bg-slate-100 px-4 py-3 text-sm font-medium text-slate-700 cursor-pointer transition">
                  {uploadingKey === field.fieldKey ? (
                    <>
                      <Loader2 className="w-4 h-4 animate-spin text-indigo-600" />
                      Uploading file...
                    </>
                  ) : val ? (
                    <>
                      <FileCheck2 className="w-4 h-4 text-emerald-600" />
                      File uploaded — Click to replace
                    </>
                  ) : (
                    <>
                      <Upload className="w-4 h-4 text-indigo-600" />
                      Upload PDF or Image (max 10MB)
                    </>
                  )}
                  <input
                    type="file"
                    accept=".pdf,.png,.jpg,.jpeg,.webp"
                    disabled={disabled || uploadingKey === field.fieldKey}
                    className="hidden"
                    onChange={(e) => handleFileUpload(field.fieldKey, e.target.files?.[0])}
                  />
                </label>
              </div>
            )}

            {err && <p className="text-xs font-medium text-rose-600">{err}</p>}
          </div>
        );
      })}
    </div>
  );
};
