package org.ups.ticketsoporte.enroutenotification.infrastructure.persistence;

import org.springframework.stereotype.Component;
import org.ups.ticketsoporte.enroutenotification.application.MessageTemplateRepository;
import org.ups.ticketsoporte.enroutenotification.domain.MessageTemplateVersion;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class MessageTemplateRepositoryAdapter implements MessageTemplateRepository {

    private final MessageTemplateVersionSpringDataRepository jpaRepository;

    public MessageTemplateRepositoryAdapter(MessageTemplateVersionSpringDataRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<MessageTemplateVersion> findActive(String templateKey, OffsetDateTime at) {
        return jpaRepository.findFirstByTemplateKeyAndActiveFromLessThanEqualOrderByVersionDesc(templateKey, at)
                .map(this::toDomain);
    }

    @Override
    public MessageTemplateVersion save(MessageTemplateVersion version) {
        return toDomain(jpaRepository.save(toEntity(version)));
    }

    @Override
    public List<MessageTemplateVersion> findHistory(String templateKey) {
        return jpaRepository.findByTemplateKeyOrderByVersionDesc(templateKey).stream()
                .map(this::toDomain)
                .toList();
    }

    private MessageTemplateVersionJpaEntity toEntity(MessageTemplateVersion version) {
        return new MessageTemplateVersionJpaEntity(
                version.id(),
                version.templateKey(),
                version.content(),
                version.version(),
                version.activeFrom(),
                version.createdBy()
        );
    }

    private MessageTemplateVersion toDomain(MessageTemplateVersionJpaEntity entity) {
        return new MessageTemplateVersion(
                entity.getId(),
                entity.getTemplateKey(),
                entity.getContent(),
                entity.getVersion(),
                entity.getActiveFrom(),
                entity.getCreatedBy()
        );
    }
}
