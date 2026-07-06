package org.ups.ticketsoporte.enroutenotification.infrastructure.messaging;

import org.junit.jupiter.api.Test;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationChannel;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationMessage;

import static org.assertj.core.api.Assertions.assertThatCode;

class LocalNotificationChannelAdapterTest {

    @Test
    void logsTheMessageWithoutThrowing() {
        LocalNotificationChannelAdapter adapter = new LocalNotificationChannelAdapter();
        NotificationMessage message = new NotificationMessage("+50588887777", NotificationChannel.WHATSAPP, "hola");

        assertThatCode(() -> adapter.send(message)).doesNotThrowAnyException();
    }
}
