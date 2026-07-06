package org.ups.ticketsoporte.enroutenotification.infrastructure.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationChannelPort;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationMessage;

/**
 * Adapter de desarrollo/test: no llama a ningún proveedor real de
 * WhatsApp/SMS, solo registra el envío (research.md §1). El proveedor
 * concreto es una decisión de infraestructura fuera del alcance de esta
 * historia.
 */
@Component
public class LocalNotificationChannelAdapter implements NotificationChannelPort {

    private static final Logger log = LoggerFactory.getLogger(LocalNotificationChannelAdapter.class);

    @Override
    public void send(NotificationMessage message) {
        log.info("[{}] Mensaje simulado a {}: {}", message.channel(), message.recipientPhone(), message.text());
    }
}
