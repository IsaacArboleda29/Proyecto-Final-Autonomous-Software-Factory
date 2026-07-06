package org.ups.ticketsoporte.enroutenotification.functional.support;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationChannelPort;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * Test double del canal de mensajería: reemplaza al adapter local en los
 * tests para poder verificar el contenido de los mensajes enviados
 * (FR-002), sin depender de un proveedor real.
 */
@Component
@Primary
public class RecordingNotificationChannelAdapter implements NotificationChannelPort {

    private final List<NotificationMessage> sentMessages = new ArrayList<>();

    @Override
    public void send(NotificationMessage message) {
        sentMessages.add(message);
    }

    public List<NotificationMessage> sentMessages() {
        return sentMessages;
    }

    public void clear() {
        sentMessages.clear();
    }
}
