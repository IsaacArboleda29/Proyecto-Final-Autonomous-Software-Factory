package org.ups.ticketsoporte.enroutenotification.domain;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Versión de la plantilla de mensaje (FR-004, FR-005, FR-006; data-model.md).
 */
public record MessageTemplateVersion(
        UUID id,
        String templateKey,
        String content,
        int version,
        OffsetDateTime activeFrom,
        String createdBy
) {

    public String render(String technicianName, OffsetDateTime estimatedArrivalTime, String businessName) {
        return content
                .replace("{technicianName}", technicianName)
                .replace("{estimatedArrivalTime}", estimatedArrivalTime.toString())
                .replace("{businessName}", businessName);
    }
}
