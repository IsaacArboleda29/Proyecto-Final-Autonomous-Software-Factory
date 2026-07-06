package org.ups.ticketsoporte.enroutenotification.domain;

/**
 * Mensaje ya renderizado, listo para entregar por un canal (research.md §1).
 */
public record NotificationMessage(
        String recipientPhone,
        NotificationChannel channel,
        String text
) {
}
