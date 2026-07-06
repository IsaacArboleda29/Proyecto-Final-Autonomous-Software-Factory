package org.ups.ticketsoporte.enroutenotification.domain;

/**
 * Señala que el canal (WhatsApp/SMS) rechazó o no pudo completar un envío
 * (FR-008); nunca debe resultar en un fallo silencioso.
 */
public class NotificationChannelException extends RuntimeException {

    public NotificationChannelException(String message) {
        super(message);
    }
}
