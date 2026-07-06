package org.ups.ticketsoporte.enroutenotification.infrastructure.persistence;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.ups.ticketsoporte.enroutenotification.application.DispatchNotificationRepository;
import org.ups.ticketsoporte.enroutenotification.domain.DispatchNotification;
import org.ups.ticketsoporte.enroutenotification.domain.JobStatus;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationChannel;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class DispatchNotificationRepositoryIntegrationTest {

    @Autowired
    private DispatchNotificationSpringDataRepository jpaRepository;

    @Autowired
    private JobSpringDataRepository jobJpaRepository;

    private DispatchNotificationRepository repository;
    private UUID jobId;

    @BeforeEach
    void setUp() {
        repository = new DispatchNotificationRepositoryAdapter(jpaRepository);
        jobId = UUID.randomUUID();
        jobJpaRepository.save(new JobJpaEntity(jobId, JobStatus.SCHEDULED, UUID.randomUUID(), "Carlos Perez",
                "+50588887777", NotificationChannel.WHATSAPP, "Servicios Residenciales UPS"));
    }

    @Test
    void findsAnAttemptWithinTheSlidingWindow() {
        OffsetDateTime dispatchedAt = OffsetDateTime.now();
        repository.save(DispatchNotification.sent(jobId, "Carlos Perez", dispatchedAt.plusHours(2),
                NotificationChannel.WHATSAPP, UUID.randomUUID(), dispatchedAt));

        Optional<DispatchNotification> found = repository.findWithinWindow(jobId, dispatchedAt.minusSeconds(60));

        assertThat(found).isPresent();
    }

    @Test
    void doesNotFindAnAttemptOlderThanTheWindow() {
        OffsetDateTime dispatchedAt = OffsetDateTime.now().minusSeconds(120);
        repository.save(DispatchNotification.sent(jobId, "Carlos Perez", dispatchedAt.plusHours(2),
                NotificationChannel.WHATSAPP, UUID.randomUUID(), dispatchedAt));

        Optional<DispatchNotification> found = repository.findWithinWindow(jobId, OffsetDateTime.now().minusSeconds(60));

        assertThat(found).isEmpty();
    }

    @Test
    void detectsDuplicateAttemptsThatCrossAClockMinuteBoundary() {
        // Dos toques a 5s de distancia que cruzan un límite de minuto (research.md §4, revisado):
        // un índice único por bloque de tiempo fijo NO detectaría este caso como duplicado.
        OffsetDateTime firstAttempt = OffsetDateTime.parse("2026-07-05T15:00:58Z");
        OffsetDateTime secondAttempt = OffsetDateTime.parse("2026-07-05T15:01:03Z");

        repository.save(DispatchNotification.sent(jobId, "Carlos Perez", firstAttempt.plusHours(2),
                NotificationChannel.WHATSAPP, UUID.randomUUID(), firstAttempt));

        Optional<DispatchNotification> found = repository.findWithinWindow(jobId, secondAttempt.minusSeconds(60));

        assertThat(found).isPresent();
    }

    @Test
    void findsTheLatestAttemptByJobId() {
        OffsetDateTime now = OffsetDateTime.now();
        repository.save(DispatchNotification.skippedNoPhone(jobId, "Carlos Perez", now.plusHours(1),
                NotificationChannel.WHATSAPP, now.minusMinutes(10)));
        DispatchNotification latest = repository.save(DispatchNotification.sent(jobId, "Carlos Perez", now.plusHours(1),
                NotificationChannel.WHATSAPP, UUID.randomUUID(), now));

        Optional<DispatchNotification> found = repository.findLatestByJobId(jobId);

        assertThat(found).contains(latest);
    }
}
