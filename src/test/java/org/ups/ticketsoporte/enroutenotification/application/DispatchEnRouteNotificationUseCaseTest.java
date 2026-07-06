package org.ups.ticketsoporte.enroutenotification.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.ups.ticketsoporte.enroutenotification.domain.DispatchNotification;
import org.ups.ticketsoporte.enroutenotification.domain.DispatchResult;
import org.ups.ticketsoporte.enroutenotification.domain.Job;
import org.ups.ticketsoporte.enroutenotification.domain.JobStatus;
import org.ups.ticketsoporte.enroutenotification.domain.MessageTemplateVersion;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationChannel;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationChannelPort;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationMessage;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DispatchEnRouteNotificationUseCaseTest {

    private static final UUID JOB_ID = UUID.randomUUID();
    private static final UUID TECHNICIAN_ID = UUID.randomUUID();
    private static final OffsetDateTime ETA = OffsetDateTime.parse("2026-07-05T15:30:00Z");

    @Mock
    private JobRepository jobRepository;
    @Mock
    private DispatchNotificationRepository dispatchNotificationRepository;
    @Mock
    private MessageTemplateRepository messageTemplateRepository;
    @Mock
    private NotificationChannelPort notificationChannelPort;

    private Clock clock;
    private DispatchEnRouteNotificationUseCase useCase;
    private Job scheduledJob;
    private MessageTemplateVersion activeTemplate;

    @BeforeEach
    void setUp() {
        clock = Clock.fixed(Instant.parse("2026-07-05T15:00:00Z"), ZoneOffset.UTC);
        useCase = new DispatchEnRouteNotificationUseCase(
                jobRepository, dispatchNotificationRepository, messageTemplateRepository, notificationChannelPort, clock);
        scheduledJob = new Job(JOB_ID, JobStatus.SCHEDULED, TECHNICIAN_ID, "Carlos Perez",
                "+50588887777", NotificationChannel.WHATSAPP, "Servicios Residenciales UPS");
        activeTemplate = new MessageTemplateVersion(UUID.randomUUID(), "technician-en-route",
                "{technicianName} va en camino. ETA: {estimatedArrivalTime}. {businessName}", 1,
                OffsetDateTime.now(clock).minusDays(1), "system-seed");
    }

    @Test
    void sendsMessageAndMarksJobEnRouteOnHappyPath() {
        when(jobRepository.findByIdForUpdate(JOB_ID)).thenReturn(Optional.of(scheduledJob));
        when(dispatchNotificationRepository.findWithinWindow(any(), any())).thenReturn(Optional.empty());
        when(messageTemplateRepository.findActive(any(), any())).thenReturn(Optional.of(activeTemplate));
        when(dispatchNotificationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        DispatchNotification result = useCase.dispatch(JOB_ID, TECHNICIAN_ID, ETA);

        assertThat(result.result()).isEqualTo(DispatchResult.SENT);
        verify(notificationChannelPort, times(1)).send(any(NotificationMessage.class));
        verify(jobRepository).updateStatus(JOB_ID, JobStatus.EN_ROUTE);
    }

    @Test
    void doesNotResendWhenAnAttemptAlreadyExistsWithinTheSlidingWindow() {
        DispatchNotification existing = DispatchNotification.sent(
                JOB_ID, "Carlos Perez", ETA, NotificationChannel.WHATSAPP, UUID.randomUUID(), OffsetDateTime.now(clock));

        when(jobRepository.findByIdForUpdate(JOB_ID)).thenReturn(Optional.of(scheduledJob));
        when(dispatchNotificationRepository.findWithinWindow(any(), any())).thenReturn(Optional.of(existing));

        DispatchNotification result = useCase.dispatch(JOB_ID, TECHNICIAN_ID, ETA);

        assertThat(result).isEqualTo(existing);
        verify(notificationChannelPort, never()).send(any());
        verify(dispatchNotificationRepository, never()).save(any());
    }

    @Test
    void queriesARelativeSlidingWindowNotAFixedClockBucket() {
        when(jobRepository.findByIdForUpdate(JOB_ID)).thenReturn(Optional.of(scheduledJob));
        when(dispatchNotificationRepository.findWithinWindow(any(), any())).thenReturn(Optional.empty());
        when(messageTemplateRepository.findActive(any(), any())).thenReturn(Optional.of(activeTemplate));
        when(dispatchNotificationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        useCase.dispatch(JOB_ID, TECHNICIAN_ID, ETA);

        ArgumentCaptor<OffsetDateTime> sinceCaptor = ArgumentCaptor.forClass(OffsetDateTime.class);
        verify(dispatchNotificationRepository).findWithinWindow(any(), sinceCaptor.capture());

        OffsetDateTime now = OffsetDateTime.now(clock);
        assertThat(Duration.between(sinceCaptor.getValue(), now)).isEqualTo(Duration.ofSeconds(60));
    }

    @Test
    void rejectsDispatchWhenJobIsNotScheduled() {
        Job completedJob = new Job(JOB_ID, JobStatus.COMPLETED, TECHNICIAN_ID, "Carlos Perez",
                "+50588887777", NotificationChannel.WHATSAPP, "Servicios Residenciales UPS");

        when(jobRepository.findByIdForUpdate(JOB_ID)).thenReturn(Optional.of(completedJob));
        when(dispatchNotificationRepository.findWithinWindow(any(), any())).thenReturn(Optional.empty());
        when(dispatchNotificationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        DispatchNotification result = useCase.dispatch(JOB_ID, TECHNICIAN_ID, ETA);

        assertThat(result.result()).isEqualTo(DispatchResult.REJECTED_INVALID_STATE);
        verify(notificationChannelPort, never()).send(any());
    }

    @Test
    void skipsSendingWhenCustomerPhoneIsMissing() {
        Job jobWithoutPhone = new Job(JOB_ID, JobStatus.SCHEDULED, TECHNICIAN_ID, "Carlos Perez",
                null, NotificationChannel.WHATSAPP, "Servicios Residenciales UPS");

        when(jobRepository.findByIdForUpdate(JOB_ID)).thenReturn(Optional.of(jobWithoutPhone));
        when(dispatchNotificationRepository.findWithinWindow(any(), any())).thenReturn(Optional.empty());
        when(dispatchNotificationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        DispatchNotification result = useCase.dispatch(JOB_ID, TECHNICIAN_ID, ETA);

        assertThat(result.result()).isEqualTo(DispatchResult.SKIPPED_NO_PHONE);
        assertThat(result.failureReason()).isNotBlank();
        verify(notificationChannelPort, never()).send(any());
    }

    @Test
    void recordsFailedChannelWhenNotificationChannelPortThrows() {
        when(jobRepository.findByIdForUpdate(JOB_ID)).thenReturn(Optional.of(scheduledJob));
        when(dispatchNotificationRepository.findWithinWindow(any(), any())).thenReturn(Optional.empty());
        when(messageTemplateRepository.findActive(any(), any())).thenReturn(Optional.of(activeTemplate));
        when(dispatchNotificationRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        org.mockito.Mockito.doThrow(new org.ups.ticketsoporte.enroutenotification.domain.NotificationChannelException("proveedor no disponible"))
                .when(notificationChannelPort).send(any());

        DispatchNotification result = useCase.dispatch(JOB_ID, TECHNICIAN_ID, ETA);

        assertThat(result.result()).isEqualTo(DispatchResult.FAILED_CHANNEL);
        assertThat(result.failureReason()).isEqualTo("proveedor no disponible");
        verify(jobRepository, never()).updateStatus(any(), any());
    }

    @Test
    void rejectsWhenTechnicianIdDoesNotMatchTheJob() {
        when(jobRepository.findByIdForUpdate(JOB_ID)).thenReturn(Optional.of(scheduledJob));

        UUID otherTechnician = UUID.randomUUID();

        org.junit.jupiter.api.Assertions.assertThrows(TechnicianMismatchException.class,
                () -> useCase.dispatch(JOB_ID, otherTechnician, ETA));
    }

    @Test
    void throwsWhenTheJobDoesNotExist() {
        when(jobRepository.findByIdForUpdate(JOB_ID)).thenReturn(Optional.empty());

        org.junit.jupiter.api.Assertions.assertThrows(JobNotFoundException.class,
                () -> useCase.dispatch(JOB_ID, TECHNICIAN_ID, ETA));
    }

    @Test
    void throwsWhenNoActiveTemplateIsConfigured() {
        when(jobRepository.findByIdForUpdate(JOB_ID)).thenReturn(Optional.of(scheduledJob));
        when(dispatchNotificationRepository.findWithinWindow(any(), any())).thenReturn(Optional.empty());
        when(messageTemplateRepository.findActive(any(), any())).thenReturn(Optional.empty());

        org.junit.jupiter.api.Assertions.assertThrows(MessageTemplateNotConfiguredException.class,
                () -> useCase.dispatch(JOB_ID, TECHNICIAN_ID, ETA));
    }
}
