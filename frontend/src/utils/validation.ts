import type { FormField } from '../types';

const EMAIL_RE = /^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
const PHONE_RE = /^[0-9+\-()\s]{7,20}$/;

export function validateDynamicAnswers(
  fields: FormField[],
  answers: Record<string, any>
): Record<string, string> {
  const errors: Record<string, string> = {};

  for (const field of fields) {
    const raw = answers[field.fieldKey];
    const isEmpty =
      raw === undefined ||
      raw === null ||
      (Array.isArray(raw) ? raw.length === 0 : String(raw).trim() === '');

    if (field.required && isEmpty) {
      errors[field.fieldKey] = `${field.label} is required`;
      continue;
    }

    if (isEmpty) continue;

    const str = Array.isArray(raw) ? raw.join(', ') : String(raw).trim();

    if (field.fieldType === 'EMAIL' && !EMAIL_RE.test(str)) {
      errors[field.fieldKey] = 'Please enter a valid email address';
    } else if (field.fieldType === 'PHONE' && !PHONE_RE.test(str)) {
      errors[field.fieldKey] = 'Please enter a valid phone number';
    } else if (field.fieldType === 'NUMBER') {
      const num = Number(str);
      if (Number.isNaN(num)) {
        errors[field.fieldKey] = `${field.label} must be a valid number`;
      } else {
        if (field.validationRules?.minValue !== undefined && num < field.validationRules.minValue) {
          errors[field.fieldKey] = `${field.label} must be at least ${field.validationRules.minValue}`;
        }
        if (field.validationRules?.maxValue !== undefined && num > field.validationRules.maxValue) {
          errors[field.fieldKey] = `${field.label} must be at most ${field.validationRules.maxValue}`;
        }
      }
    } else if (field.fieldType === 'SHORT_TEXT' || field.fieldType === 'LONG_TEXT') {
      if (field.validationRules?.minLength && str.length < field.validationRules.minLength) {
        errors[field.fieldKey] = `${field.label} must be at least ${field.validationRules.minLength} characters`;
      }
      if (field.validationRules?.maxLength && str.length > field.validationRules.maxLength) {
        errors[field.fieldKey] = `${field.label} must be under ${field.validationRules.maxLength} characters`;
      }
    }
  }

  return errors;
}

export function formatDateReadable(dateStr: string): string {
  try {
    const d = new Date(dateStr);
    if (Number.isNaN(d.getTime())) return dateStr;
    return d.toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
  } catch {
    return dateStr;
  }
}

export function sanitizeHref(url?: string | null): string | undefined {
  if (!url) return undefined;
  const trimmed = url.trim().toLowerCase();
  if (trimmed.startsWith('https://') || trimmed.startsWith('http://') || (trimmed.startsWith('/') && !trimmed.startsWith('//'))) {
    return url.trim();
  }
  return undefined;
}
