package org.ups.ticketsoporte.enroutenotification.domain;

/**
 * Puerto hacia el canal de mensajería (WhatsApp/SMS); el proveedor concreto
 * es un detalle de infraestructura (research.md §1).
 */
public interface NotificationChannelPort {

    /**
     * @throws NotificationChannelException si el canal rechaza o no puede completar el envío (FR-008)
     */
    void send(NotificationMessage message);
}
