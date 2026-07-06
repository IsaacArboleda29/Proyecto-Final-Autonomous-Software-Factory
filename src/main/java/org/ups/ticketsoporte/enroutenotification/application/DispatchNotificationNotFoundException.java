package org.ups.ticketsoporte.enroutenotification.application;

import java.util.UUID;

public class DispatchNotificationNotFoundException extends RuntimeException {

    public DispatchNotificationNotFoundException(UUID jobId) {
        super("El trabajo " + jobId + " no existe o no tiene intentos de notificacion registrados");
    }
}
