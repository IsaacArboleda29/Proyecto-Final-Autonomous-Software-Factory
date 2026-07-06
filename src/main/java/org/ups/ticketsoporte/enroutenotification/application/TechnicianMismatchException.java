package org.ups.ticketsoporte.enroutenotification.application;

import java.util.UUID;

public class TechnicianMismatchException extends RuntimeException {

    public TechnicianMismatchException(UUID jobId, UUID expectedTechnicianId, UUID actualTechnicianId) {
        super("El trabajo " + jobId + " esta asignado al tecnico " + expectedTechnicianId
                + ", no a " + actualTechnicianId);
    }
}
