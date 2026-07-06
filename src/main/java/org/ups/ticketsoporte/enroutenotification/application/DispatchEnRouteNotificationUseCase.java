package org.ups.ticketsoporte.enroutenotification.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ups.ticketsoporte.enroutenotification.domain.DispatchNotification;
import org.ups.ticketsoporte.enroutenotification.domain.DispatchResult;
import org.ups.ticketsoporte.enroutenotification.domain.Job;
import org.ups.ticketsoporte.enroutenotification.domain.JobStatus;
import org.ups.ticketsoporte.enroutenotification.domain.MessageTemplateVersion;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationChannelException;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationChannelPort;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationMessage;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Orquesta el evento "voy en camino" (US-03): valida el estado del trabajo,
 * aplica la ventana deslizante de idempotencia (research.md §4, revisado),
 * resuelve la plantilla activa, envía el mensaje y registra el resultado -
 * nunca en silencio (FR-007, FR-008, FR-009).
 */
@Service
public class DispatchEnRouteNotificationUseCase {

    static final String TEMPLATE_KEY = "technician-en-route";
    private static final Duration IDEMPOTENCY_WINDOW = Duration.ofSeconds(60);

    private final JobRepository jobRepository;
    private final DispatchNotificationRepository dispatchNotificationRepository;
    private final MessageTemplateRepository messageTemplateRepository;
    private final NotificationChannelPort notificationChannelPort;
    private final Clock clock;

    public DispatchEnRouteNotificationUseCase(JobRepository jobRepository,
                                               DispatchNotificationRepository dispatchNotificationRepository,
                                               MessageTemplateRepository messageTemplateRepository,
                                               NotificationChannelPort notificationChannelPort,
                                               Clock clock) {
        this.jobRepository = jobRepository;
        this.dispatchNotificationRepository = dispatchNotificationRepository;
        this.messageTemplateRepository = messageTemplateRepository;
        this.notificationChannelPort = notificationChannelPort;
        this.clock = clock;
    }

    @Transactional
    public DispatchNotification dispatch(UUID jobId, UUID technicianId, OffsetDateTime estimatedArrivalTime) {
        Job job = jobRepository.findByIdForUpdate(jobId)
                .orElseThrow(() -> new JobNotFoundException(jobId));

        if (!job.technicianId().equals(technicianId)) {
            throw new TechnicianMismatchException(jobId, job.technicianId(), technicianId);
        }

        OffsetDateTime now = OffsetDateTime.now(clock);

        Optional<DispatchNotification> existing = dispatchNotificationRepository
                .findWithinWindow(jobId, now.minus(IDEMPOTENCY_WINDOW));
        if (existing.isPresent()) {
            return existing.get();
        }

        if (job.status() != JobStatus.SCHEDULED) {
            return dispatchNotificationRepository.save(DispatchNotification.rejectedInvalidState(
                    jobId, job.technicianName(), estimatedArrivalTime, job.customerChannel(), job.status(), now));
        }

        if (!job.hasCustomerPhone()) {
            return dispatchNotificationRepository.save(DispatchNotification.skippedNoPhone(
                    jobId, job.technicianName(), estimatedArrivalTime, job.customerChannel(), now));
        }

        MessageTemplateVersion template = messageTemplateRepository.findActive(TEMPLATE_KEY, now)
                .orElseThrow(() -> new MessageTemplateNotConfiguredException(TEMPLATE_KEY));

        String renderedText = template.render(job.technicianName(), estimatedArrivalTime, job.businessName());
        NotificationMessage message = new NotificationMessage(job.customerPhone(), job.customerChannel(), renderedText);

        DispatchNotification result;
        try {
            notificationChannelPort.send(message);
            result = DispatchNotification.sent(
                    jobId, job.technicianName(), estimatedArrivalTime, job.customerChannel(), template.id(), now);
        } catch (NotificationChannelException e) {
            result = DispatchNotification.failedChannel(
                    jobId, job.technicianName(), estimatedArrivalTime, job.customerChannel(), template.id(), now, e.getMessage());
        }

        DispatchNotification saved = dispatchNotificationRepository.save(result);

        if (saved.result() == DispatchResult.SENT) {
            jobRepository.updateStatus(jobId, JobStatus.EN_ROUTE);
        }

        return saved;
    }

    public Optional<DispatchNotification> getLatest(UUID jobId) {
        return dispatchNotificationRepository.findLatestByJobId(jobId);
    }
}
