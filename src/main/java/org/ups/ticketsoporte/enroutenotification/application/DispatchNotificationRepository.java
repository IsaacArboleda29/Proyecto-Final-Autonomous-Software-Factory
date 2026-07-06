package org.ups.ticketsoporte.enroutenotification.application;

import org.ups.ticketsoporte.enroutenotification.domain.DispatchNotification;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

public interface DispatchNotificationRepository {

    DispatchNotification save(DispatchNotification notification);

    /**
     * Busca el intento más reciente de un job con {@code dispatchedAt >= since}
     * (ventana deslizante de idempotencia, research.md §4, revisado).
     */
    Optional<DispatchNotification> findWithinWindow(UUID jobId, OffsetDateTime since);

    Optional<DispatchNotification> findLatestByJobId(UUID jobId);
}
