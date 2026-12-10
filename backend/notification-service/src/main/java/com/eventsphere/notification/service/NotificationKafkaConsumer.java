package com.eventsphere.notification.service;

import com.eventsphere.common.events.KafkaTopics;
import com.eventsphere.common.events.OrganizationStatusChangedEvent;
import com.eventsphere.common.events.RegistrationConfirmedEvent;
import com.eventsphere.notification.entity.NotificationLog;
import com.eventsphere.notification.repository.NotificationLogRepository;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

@Service
public class NotificationKafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationKafkaConsumer.class);

    private final JavaMailSender mailSender;
    private final NotificationLogRepository logRepository;
    private final String mailFrom;

    public NotificationKafkaConsumer(
            JavaMailSender mailSender,
            NotificationLogRepository logRepository,
            @Value("${app.mail-from:no-reply@eventsphere.local}") String mailFrom
    ) {
        this.mailSender = mailSender;
        this.logRepository = logRepository;
        this.mailFrom = mailFrom;
    }

    @KafkaListener(topics = KafkaTopics.REGISTRATION_CONFIRMED, groupId = "notification-service-group")
    @Transactional
    public void handleRegistrationConfirmed(RegistrationConfirmedEvent event) {
        if (event == null || event.messageId() == null) {
            return;
        }
        if (logRepository.existsByMessageId(event.messageId())) {
            log.debug("Skipping duplicate notification messageId={}", event.messageId());
            return;
        }

        String subject = "Registration Confirmed: " + event.eventTitle() + " [" + event.registrationCode() + "]";
        String htmlBody = buildRegistrationHtml(event);

        sendAndRecord(event.messageId(), "REGISTRATION_CONFIRMED", event.attendeeEmail(), subject, htmlBody);
    }

    @KafkaListener(topics = KafkaTopics.ORGANIZATION_STATUS_CHANGED, groupId = "notification-service-group")
    @Transactional
    public void handleOrgStatusChanged(OrganizationStatusChangedEvent event) {
        if (event == null || event.messageId() == null) {
            return;
        }
        if (logRepository.existsByMessageId(event.messageId())) {
            return;
        }

        String statusLabel = event.active() ? "Activated" : "Deactivated";
        String subject = "EventSphere Organization Account " + statusLabel;
        String body = """
                <div style="font-family:Arial,sans-serif;max-width:600px;margin:0 auto;padding:24px;color:#0f172a;">
                  <h2 style="color:#4f46e5;">Organization Status Update</h2>
                  <p>Hello %s,</p>
                  <p>Your organization account on <strong>EventSphere</strong> has been <strong>%s</strong> by platform administration.</p>
                </div>
                """.formatted(HtmlUtils.htmlEscape(event.organizationName()), statusLabel.toLowerCase());

        sendAndRecord(event.messageId(), "ORGANIZATION_STATUS_CHANGED", event.email(), subject, body);
    }

    private void sendAndRecord(String messageId, String eventType, String to, String subject, String htmlBody) {
        NotificationLog entry = new NotificationLog();
        entry.setMessageId(messageId);
        entry.setEventType(eventType);
        entry.setRecipientEmail(to);
        entry.setSubject(subject);

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailFrom);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);

            entry.setStatus("SENT");
            log.info("Sent email notification [{}] to {}", eventType, to);
        } catch (Exception ex) {
            entry.setStatus("FAILED");
            entry.setErrorMessage(ex.getMessage() != null && ex.getMessage().length() > 450
                    ? ex.getMessage().substring(0, 450)
                    : ex.getMessage());
            log.warn("Email delivery failed for {} (logged for audit): {}", to, ex.getMessage());
        }
        logRepository.save(entry);
    }

    private String buildRegistrationHtml(RegistrationConfirmedEvent e) {
        return """
                <div style="font-family:'Segoe UI',Arial,sans-serif;max-width:620px;margin:0 auto;background:#f8fafc;padding:24px;border-radius:12px;">
                  <div style="background:#ffffff;border-radius:12px;padding:32px;border:1px solid #e2e8f0;">
                    <div style="display:inline-block;background:#eef2ff;color:#4f46e5;padding:6px 12px;border-radius:999px;font-size:12px;font-weight:700;">
                      REGISTRATION CONFIRMED
                    </div>
                    <h1 style="margin:16px 0 8px;font-size:24px;color:#0f172a;">%s</h1>
                    <p style="margin:0 0 20px;color:#475569;">Hi %s, your complimentary spot is confirmed!</p>
                    <table style="width:100%%;border-collapse:collapse;background:#f8fafc;border-radius:8px;">
                      <tr><td style="padding:10px 14px;color:#64748b;font-size:13px;">Registration ID</td><td style="padding:10px 14px;font-weight:700;color:#0f172a;">%s</td></tr>
                      <tr><td style="padding:10px 14px;color:#64748b;font-size:13px;">Ticket Category</td><td style="padding:10px 14px;font-weight:600;color:#0f172a;">%s</td></tr>
                      <tr><td style="padding:10px 14px;color:#64748b;font-size:13px;">Date &amp; Time</td><td style="padding:10px 14px;color:#0f172a;">%s (%s)</td></tr>
                      <tr><td style="padding:10px 14px;color:#64748b;font-size:13px;">Location</td><td style="padding:10px 14px;color:#0f172a;">%s</td></tr>
                      <tr><td style="padding:10px 14px;color:#64748b;font-size:13px;">Organizer</td><td style="padding:10px 14px;color:#0f172a;">%s</td></tr>
                    </table>
                    <div style="margin-top:24px;text-align:center;">
                      <a href="%s" style="display:inline-block;background:#4f46e5;color:#ffffff;text-decoration:none;padding:12px 24px;border-radius:8px;font-weight:600;">
                        View &amp; Download QR Ticket
                      </a>
                    </div>
                  </div>
                </div>
                """.formatted(
                HtmlUtils.htmlEscape(e.eventTitle()),
                HtmlUtils.htmlEscape(e.attendeeName()),
                HtmlUtils.htmlEscape(e.registrationCode()),
                HtmlUtils.htmlEscape(e.ticketCategoryName()),
                HtmlUtils.htmlEscape(e.eventDate()),
                HtmlUtils.htmlEscape(e.eventTimeRange()),
                HtmlUtils.htmlEscape(e.venueOrLocation()),
                HtmlUtils.htmlEscape(e.organizationName()),
                HtmlUtils.htmlEscape(e.publicTicketUrl())
        );
    }
}
