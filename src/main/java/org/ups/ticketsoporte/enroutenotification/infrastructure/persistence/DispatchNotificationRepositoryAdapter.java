package org.ups.ticketsoporte.enroutenotification.infrastructure.persistence;

import org.springframework.stereotype.Component;
import org.ups.ticketsoporte.enroutenotification.application.DispatchNotificationRepository;
import org.ups.ticketsoporte.enroutenotification.domain.DispatchNotification;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Component
public class DispatchNotificationRepositoryAdapter implements DispatchNotificationRepository {

    private final DispatchNotificationSpringDataRepository jpaRepository;

    public DispatchNotificationRepositoryAdapter(DispatchNotificationSpringDataRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public DispatchNotification save(DispatchNotification notification) {
        return toDomain(jpaRepository.save(toEntity(notification)));
    }

    @Override
    public Optional<DispatchNotification> findWithinWindow(UUID jobId, OffsetDateTime since) {
        return jpaRepository.findFirstByJobIdAndDispatchedAtGreaterThanEqualOrderByDispatchedAtDesc(jobId, since)
                .map(this::toDomain);
    }

    @Override
    public Optional<DispatchNotification> findLatestByJobId(UUID jobId) {
        return jpaRepository.findFirstByJobIdOrderByDispatchedAtDesc(jobId).map(this::toDomain);
    }

    private DispatchNotificationJpaEntity toEntity(DispatchNotification notification) {
        return new DispatchNotificationJpaEntity(
                notification.id(),
                notification.jobId(),
                notification.technicianName(),
                notification.estimatedArrivalTime(),
                notification.channel(),
                notification.templateVersionId(),
                notification.result(),
                notification.failureReason(),
                notification.dispatchedAt()
        );
    }

    private DispatchNotification toDomain(DispatchNotificationJpaEntity entity) {
        return new DispatchNotification(
                entity.getId(),
                entity.getJobId(),
                entity.getTechnicianName(),
                entity.getEstimatedArrivalTime(),
                entity.getChannel(),
                entity.getTemplateVersionId(),
                entity.getResult(),
                entity.getFailureReason(),
                entity.getDispatchedAt()
        );
    }
}
