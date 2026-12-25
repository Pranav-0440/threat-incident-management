package com.threatmgmt.service;

import com.threatmgmt.model.Notification;
import com.threatmgmt.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:notifications;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.properties.hibernate.format_sql=false",
        "spring.flyway.enabled=false",
        "jwt.secret=test-secret-test-secret-test-secret-test-secret"
})
@Import(NotificationService.class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class NotificationServiceIntegrationTest {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationService notificationService;

    private Notification unread(String username, String title) {
        return Notification.builder()
                .recipientUsername(username)
                .title(title)
                .message("message")
                .type("INCIDENT_ASSIGNED")
                .incidentId("incident-1")
                .read(false)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void markAllAsReadUpdatesOnlyTheRequestingUsersNotifications() {
        notificationRepository.save(unread("alice", "first"));
        notificationRepository.save(unread("alice", "second"));
        notificationRepository.save(unread("bob", "other"));

        notificationService.markAllAsRead("alice");

        List<Notification> aliceNotifications =
                notificationRepository.findByRecipientUsernameOrderByCreatedAtDesc("alice");
        assertEquals(2, aliceNotifications.size());
        assertTrue(aliceNotifications.stream().allMatch(Notification::isRead));
        assertEquals(0, notificationRepository.countByRecipientUsernameAndReadFalse("alice"));

        List<Notification> bobNotifications =
                notificationRepository.findByRecipientUsernameOrderByCreatedAtDesc("bob");
        assertEquals(1, bobNotifications.size());
        assertFalse(bobNotifications.get(0).isRead());
        assertEquals(1, notificationRepository.countByRecipientUsernameAndReadFalse("bob"));
    }
}
