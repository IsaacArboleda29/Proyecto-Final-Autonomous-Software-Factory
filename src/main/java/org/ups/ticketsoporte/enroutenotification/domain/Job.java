package org.ups.ticketsoporte.enroutenotification.domain;

import java.util.UUID;

/**
 * Vista mínima de un Job, propiedad de esta feature (research.md §7): solo
 * los campos que el flujo de "voy en camino" necesita leer.
 */
public record Job(
        UUID id,
        JobStatus status,
        UUID technicianId,
        String technicianName,
        String customerPhone,
        NotificationChannel customerChannel,
        String businessName
) {

    public boolean hasCustomerPhone() {
        return customerPhone != null && !customerPhone.isBlank();
    }
}
