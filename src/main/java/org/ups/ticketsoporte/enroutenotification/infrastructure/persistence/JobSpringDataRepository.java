package org.ups.ticketsoporte.enroutenotification.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface JobSpringDataRepository extends JpaRepository<JobJpaEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select j from JobJpaEntity j where j.id = :id")
    Optional<JobJpaEntity> findByIdForUpdate(@Param("id") UUID id);
}
