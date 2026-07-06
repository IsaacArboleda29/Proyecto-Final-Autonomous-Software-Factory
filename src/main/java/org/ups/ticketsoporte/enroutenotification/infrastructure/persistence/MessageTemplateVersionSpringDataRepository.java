package org.ups.ticketsoporte.enroutenotification.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MessageTemplateVersionSpringDataRepository extends JpaRepository<MessageTemplateVersionJpaEntity, UUID> {

    List<MessageTemplateVersionJpaEntity> findByTemplateKeyOrderByVersionDesc(String templateKey);

    Optional<MessageTemplateVersionJpaEntity> findFirstByTemplateKeyAndActiveFromLessThanEqualOrderByVersionDesc(
            String templateKey, OffsetDateTime at);
}
