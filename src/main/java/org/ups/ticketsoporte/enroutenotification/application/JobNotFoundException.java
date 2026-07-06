package org.ups.ticketsoporte.enroutenotification.application;

import java.util.UUID;

public class JobNotFoundException extends RuntimeException {

    public JobNotFoundException(UUID jobId) {
        super("No existe un trabajo con id " + jobId);
    }
}
