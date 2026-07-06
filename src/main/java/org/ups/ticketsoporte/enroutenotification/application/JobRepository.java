package org.ups.ticketsoporte.enroutenotification.application;

import org.ups.ticketsoporte.enroutenotification.domain.Job;
import org.ups.ticketsoporte.enroutenotification.domain.JobStatus;

import java.util.Optional;
import java.util.UUID;

/**
 * Puerto mínimo, propiedad de esta feature, hacia el Job (research.md §7):
 * Job no existe como bounded context separado en el repositorio todavía.
 */
public interface JobRepository {

    /**
     * Busca el Job y adquiere un lock pesimista de fila, vigente hasta el
     * fin de la transacción actual (research.md §4, §7).
     */
    Optional<Job> findByIdForUpdate(UUID jobId);

    void updateStatus(UUID jobId, JobStatus newStatus);
}
