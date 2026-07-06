package org.ups.ticketsoporte.enroutenotification.application;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.ups.ticketsoporte.enroutenotification.domain.MessageTemplateVersion;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Crea una nueva versión activa de una plantilla sin sobrescribir el
 * historial (FR-004, FR-005).
 */
@Service
public class UpdateMessageTemplateUseCase {

    private final MessageTemplateRepository messageTemplateRepository;

    public UpdateMessageTemplateUseCase(MessageTemplateRepository messageTemplateRepository) {
        this.messageTemplateRepository = messageTemplateRepository;
    }

    @Transactional
    public MessageTemplateVersion update(String templateKey, String content, String createdBy, OffsetDateTime activeFrom) {
        List<MessageTemplateVersion> history = messageTemplateRepository.findHistory(templateKey);
        int nextVersion = history.stream().mapToInt(MessageTemplateVersion::version).max().orElse(0) + 1;

        MessageTemplateVersion newVersion = new MessageTemplateVersion(
                UUID.randomUUID(), templateKey, content, nextVersion, activeFrom, createdBy);

        return messageTemplateRepository.save(newVersion);
    }
}
