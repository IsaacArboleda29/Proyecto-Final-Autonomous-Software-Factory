package org.ups.ticketsoporte.enroutenotification.domain;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Registro de un intento de aviso "voy en camino" para un trabajo
 * (FR-003, FR-007, FR-008; data-model.md).
 */
public record DispatchNotification(
        UUID id,
        UUID jobId,
        String technicianName,
        OffsetDateTime estimatedArrivalTime,
        NotificationChannel channel,
        UUID templateVersionId,
        DispatchResult result,
        String failureReason,
        OffsetDateTime dispatchedAt
) {

    public static DispatchNotification sent(UUID jobId, String technicianName, OffsetDateTime estimatedArrivalTime,
                                             NotificationChannel channel, UUID templateVersionId, OffsetDateTime dispatchedAt) {
        return new DispatchNotification(UUID.randomUUID(), jobId, technicianName, estimatedArrivalTime, channel,
                templateVersionId, DispatchResult.SENT, null, dispatchedAt);
    }

    public static DispatchNotification skippedNoPhone(UUID jobId, String technicianName, OffsetDateTime estimatedArrivalTime,
                                                        NotificationChannel channel, OffsetDateTime dispatchedAt) {
        return new DispatchNotification(UUID.randomUUID(), jobId, technicianName, estimatedArrivalTime, channel,
                null, DispatchResult.SKIPPED_NO_PHONE, "El trabajo no tiene un telefono de cliente cargado", dispatchedAt);
    }

    public static DispatchNotification failedChannel(UUID jobId, String technicianName, OffsetDateTime estimatedArrivalTime,
                                                       NotificationChannel channel, UUID templateVersionId,
                                                       OffsetDateTime dispatchedAt, String failureReason) {
        return new DispatchNotification(UUID.randomUUID(), jobId, technicianName, estimatedArrivalTime, channel,
                templateVersionId, DispatchResult.FAILED_CHANNEL, failureReason, dispatchedAt);
    }

    public static DispatchNotification rejectedInvalidState(UUID jobId, String technicianName, OffsetDateTime estimatedArrivalTime,
                                                              NotificationChannel channel, JobStatus currentStatus,
                                                              OffsetDateTime dispatchedAt) {
        return new DispatchNotification(UUID.randomUUID(), jobId, technicianName, estimatedArrivalTime, channel,
                null, DispatchResult.REJECTED_INVALID_STATE,
                "El trabajo esta en estado " + currentStatus + ", no en SCHEDULED", dispatchedAt);
    }
}
