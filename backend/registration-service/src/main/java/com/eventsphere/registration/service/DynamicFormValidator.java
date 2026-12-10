package com.eventsphere.registration.service;

import com.eventsphere.registration.dto.RegistrationDtos.FormFieldSchema;
import com.eventsphere.registration.exception.GlobalExceptionHandler.DynamicValidationException;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Validates participant registration submissions on the server against the event's dynamic form schema.
 */
@Component
public class DynamicFormValidator {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern FILE_REFERENCE_PATTERN = Pattern.compile(
            "^/api/public/registrations/files/[0-9a-f-]{36}\\.(pdf|png|jpg|jpeg|webp)$");
    private static final int MAX_ANSWER_LENGTH = 5000;
    private static final int MAX_NAME_LENGTH = 150;
    private static final int MAX_EMAIL_LENGTH = 180;
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9+\\-()\\s]{7,20}$");

    public ValidatedParticipant validateAndExtract(List<FormFieldSchema> fields, Map<String, Object> answers) {
        Map<String, String> errors = new LinkedHashMap<>();
        Map<String, Object> safeAnswers = new LinkedHashMap<>();

        String extractedName = null;
        String extractedEmail = null;
        String extractedPhone = null;

        for (FormFieldSchema field : fields) {
            Object raw = answers == null ? null : answers.get(field.fieldKey());
            String strVal = raw == null ? "" : stringifyValue(raw).trim();

            if (field.required() && isEmptyValue(raw)) {
                errors.put(field.fieldKey(), field.label() + " is required");
                continue;
            }

            if (isEmptyValue(raw)) {
                safeAnswers.put(field.fieldKey(), "");
                continue;
            }

            if (strVal.length() > MAX_ANSWER_LENGTH) {
                errors.put(field.fieldKey(), field.label() + " is too long");
                continue;
            }

            switch (field.fieldType()) {
                case "EMAIL" -> {
                    if (strVal.length() > MAX_EMAIL_LENGTH || !EMAIL_PATTERN.matcher(strVal).matches()) {
                        errors.put(field.fieldKey(), "Please enter a valid email address");
                    } else if (extractedEmail == null) {
                        extractedEmail = strVal.toLowerCase();
                    }
                }
                case "PHONE" -> {
                    if (!PHONE_PATTERN.matcher(strVal).matches()) {
                        errors.put(field.fieldKey(), "Please enter a valid phone number");
                    } else if (extractedPhone == null) {
                        extractedPhone = strVal;
                    }
                }
                case "NUMBER" -> validateNumber(field, strVal, errors);
                case "DATE" -> {
                    try {
                        LocalDate.parse(strVal);
                    } catch (Exception ex) {
                        errors.put(field.fieldKey(), "Please enter a valid date (YYYY-MM-DD)");
                    }
                }
                case "DROPDOWN", "RADIO" -> {
                    if (field.options() != null && !field.options().isEmpty() && !field.options().contains(strVal)) {
                        errors.put(field.fieldKey(), "Selected option is invalid");
                    }
                }
                case "CHECKBOX" -> validateCheckbox(field, raw, errors);
                case "SHORT_TEXT", "LONG_TEXT" -> validateTextLengthAndPattern(field, strVal, errors);
                case "FILE_UPLOAD" -> {
                    if (!FILE_REFERENCE_PATTERN.matcher(strVal).matches()) {
                        errors.put(field.fieldKey(), "Invalid uploaded file reference");
                    }
                }
                default -> {
                    // unsupported custom type treated as plain text
                }
            }

            if (extractedName == null && (field.fieldKey().contains("name") || "SHORT_TEXT".equals(field.fieldType()))) {
                extractedName = strVal.length() > MAX_NAME_LENGTH ? strVal.substring(0, MAX_NAME_LENGTH) : strVal;
            }
            if (extractedEmail == null && field.fieldKey().contains("email") && EMAIL_PATTERN.matcher(strVal).matches()) {
                extractedEmail = strVal.toLowerCase();
            }
            if (extractedPhone == null && field.fieldKey().contains("phone") && PHONE_PATTERN.matcher(strVal).matches()) {
                extractedPhone = strVal;
            }

            safeAnswers.put(field.fieldKey(), raw instanceof Collection<?> ? raw : strVal);
        }

        if (!errors.isEmpty()) {
            throw new DynamicValidationException("Please correct the form validation errors", errors);
        }

        return new ValidatedParticipant(
                extractedName != null && !extractedName.isBlank() ? extractedName : "Participant",
                extractedEmail != null && !extractedEmail.isBlank() ? extractedEmail : "attendee@eventsphere.local",
                extractedPhone,
                safeAnswers
        );
    }

    private void validateNumber(FormFieldSchema field, String strVal, Map<String, String> errors) {
        try {
            double num = Double.parseDouble(strVal);
            if (!Double.isFinite(num)) {
                throw new NumberFormatException(strVal);
            }
            Map<String, Object> rules = field.validationRules();
            if (rules != null) {
                if (rules.get("minValue") instanceof Number min && num < min.doubleValue()) {
                    errors.put(field.fieldKey(), field.label() + " must be at least " + min);
                }
                if (rules.get("maxValue") instanceof Number max && num > max.doubleValue()) {
                    errors.put(field.fieldKey(), field.label() + " must be at most " + max);
                }
            }
        } catch (NumberFormatException ex) {
            errors.put(field.fieldKey(), field.label() + " must be a valid number");
        }
    }

    private void validateCheckbox(FormFieldSchema field, Object raw, Map<String, String> errors) {
        if (field.options() == null || field.options().isEmpty()) {
            return;
        }
        List<String> selected;
        if (raw instanceof Collection<?> col) {
            selected = col.stream().map(Object::toString).toList();
        } else {
            selected = Arrays.stream(raw.toString().split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
        }
        if (field.required() && selected.isEmpty()) {
            errors.put(field.fieldKey(), field.label() + " requires at least one selection");
            return;
        }
        for (String item : selected) {
            if (!field.options().contains(item)) {
                errors.put(field.fieldKey(), "Invalid option selected: " + item);
                break;
            }
        }
    }

    private void validateTextLengthAndPattern(FormFieldSchema field, String strVal, Map<String, String> errors) {
        Map<String, Object> rules = field.validationRules();
        if (rules == null) return;
        if (rules.get("minLength") instanceof Number min && strVal.length() < min.intValue()) {
            errors.put(field.fieldKey(), field.label() + " must be at least " + min.intValue() + " characters");
        }
        if (rules.get("maxLength") instanceof Number max && strVal.length() > max.intValue()) {
            errors.put(field.fieldKey(), field.label() + " must be under " + max.intValue() + " characters");
        }
    }

    private boolean isEmptyValue(Object raw) {
        if (raw == null) return true;
        if (raw instanceof Collection<?> col) return col.isEmpty();
        return raw.toString().trim().isEmpty();
    }

    private String stringifyValue(Object raw) {
        if (raw instanceof Collection<?> col) {
            return String.join(", ", col.stream().map(Object::toString).toList());
        }
        return raw.toString();
    }

    public record ValidatedParticipant(
            String attendeeName,
            String attendeeEmail,
            String attendeePhone,
            Map<String, Object> sanitizedAnswers
    ) {
    }
}
