package org.ups.ticketsoporte.enroutenotification.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public interface DispatchNotificationSpringDataRepository extends JpaRepository<DispatchNotificationJpaEntity, UUID> {

    Optional<DispatchNotificationJpaEntity> findFirstByJobIdAndDispatchedAtGreaterThanEqualOrderByDispatchedAtDesc(
            UUID jobId, OffsetDateTime since);

    Optional<DispatchNotificationJpaEntity> findFirstByJobIdOrderByDispatchedAtDesc(UUID jobId);
}
