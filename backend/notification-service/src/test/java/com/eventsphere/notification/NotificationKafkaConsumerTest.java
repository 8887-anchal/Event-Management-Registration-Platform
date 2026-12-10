package com.eventsphere.notification;

import com.eventsphere.common.events.RegistrationConfirmedEvent;
import com.eventsphere.notification.repository.NotificationLogRepository;
import com.eventsphere.notification.service.NotificationKafkaConsumer;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
class NotificationKafkaConsumerTest {

    @Autowired
    private NotificationKafkaConsumer consumer;

    @Autowired
    private NotificationLogRepository logRepository;

    @MockBean
    private JavaMailSender mailSender;

    @Test
    void processesRegistrationEmailIdempotently() {
        when(mailSender.createMimeMessage()).thenReturn(new MimeMessage(Session.getDefaultInstance(new Properties())));

        RegistrationConfirmedEvent event = new RegistrationConfirmedEvent(
                "msg-unique-100", 1L, "REG-2026-ABC123", 10L, "TechFest 2027",
                "techfest-2027", "2027-01-20", "10:00 - 17:00", "HYBRID", "Hall B",
                2L, "TechSpark", "General Pass", "Rohan", "rohan@test.com",
                "http://localhost:5173/tickets/REG-2026-ABC123", Instant.now()
        );

        consumer.handleRegistrationConfirmed(event);
        consumer.handleRegistrationConfirmed(event); // Duplicate Kafka delivery

        verify(mailSender, times(1)).send(any(MimeMessage.class));
        assertThat(logRepository.existsByMessageId("msg-unique-100")).isTrue();
    }
}
