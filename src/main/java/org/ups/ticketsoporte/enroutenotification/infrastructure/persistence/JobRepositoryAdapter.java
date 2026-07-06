package org.ups.ticketsoporte.enroutenotification.infrastructure.persistence;

import org.springframework.stereotype.Component;
import org.ups.ticketsoporte.enroutenotification.application.JobNotFoundException;
import org.ups.ticketsoporte.enroutenotification.application.JobRepository;
import org.ups.ticketsoporte.enroutenotification.domain.Job;
import org.ups.ticketsoporte.enroutenotification.domain.JobStatus;

import java.util.Optional;
import java.util.UUID;

@Component
public class JobRepositoryAdapter implements JobRepository {

    private final JobSpringDataRepository jpaRepository;

    public JobRepositoryAdapter(JobSpringDataRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<Job> findByIdForUpdate(UUID jobId) {
        return jpaRepository.findByIdForUpdate(jobId).map(this::toDomain);
    }

    @Override
    public void updateStatus(UUID jobId, JobStatus newStatus) {
        JobJpaEntity entity = jpaRepository.findById(jobId)
                .orElseThrow(() -> new JobNotFoundException(jobId));
        entity.setStatus(newStatus);
        jpaRepository.save(entity);
    }

    private Job toDomain(JobJpaEntity entity) {
        return new Job(
                entity.getId(),
                entity.getStatus(),
                entity.getTechnicianId(),
                entity.getTechnicianName(),
                entity.getCustomerPhone(),
                entity.getCustomerChannel(),
                entity.getBusinessName()
        );
    }
}
