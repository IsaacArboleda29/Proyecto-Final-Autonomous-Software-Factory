package org.ups.ticketsoporte.enroutenotification.application;

import org.ups.ticketsoporte.enroutenotification.domain.MessageTemplateVersion;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface MessageTemplateRepository {

    /**
     * Versión con mayor {@code version} cuyo {@code activeFrom <= at}
     * (data-model.md).
     */
    Optional<MessageTemplateVersion> findActive(String templateKey, OffsetDateTime at);

    MessageTemplateVersion save(MessageTemplateVersion version);

    /** Historial completo, orden descendente por versión (FR-005, SC-005). */
    List<MessageTemplateVersion> findHistory(String templateKey);
}
