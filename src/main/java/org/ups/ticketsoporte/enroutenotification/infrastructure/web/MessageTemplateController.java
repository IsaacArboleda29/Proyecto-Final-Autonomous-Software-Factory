package org.ups.ticketsoporte.enroutenotification.infrastructure.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.ups.ticketsoporte.enroutenotification.application.MessageTemplateNotFoundException;
import org.ups.ticketsoporte.enroutenotification.application.MessageTemplateRepository;
import org.ups.ticketsoporte.enroutenotification.application.UpdateMessageTemplateUseCase;
import org.ups.ticketsoporte.enroutenotification.infrastructure.web.generated.api.MessageTemplatesApi;
import org.ups.ticketsoporte.enroutenotification.infrastructure.web.generated.model.MessageTemplateVersion;
import org.ups.ticketsoporte.enroutenotification.infrastructure.web.generated.model.UpdateMessageTemplateRequest;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@RestController
public class MessageTemplateController implements MessageTemplatesApi {

    private final MessageTemplateRepository messageTemplateRepository;
    private final UpdateMessageTemplateUseCase updateMessageTemplateUseCase;
    private final Clock clock;

    public MessageTemplateController(MessageTemplateRepository messageTemplateRepository,
                                      UpdateMessageTemplateUseCase updateMessageTemplateUseCase,
                                      Clock clock) {
        this.messageTemplateRepository = messageTemplateRepository;
        this.updateMessageTemplateUseCase = updateMessageTemplateUseCase;
        this.clock = clock;
    }

    @Override
    public ResponseEntity<MessageTemplateVersion> getActiveMessageTemplate(String templateKey) {
        return messageTemplateRepository.findActive(templateKey, OffsetDateTime.now(clock))
                .map(MessageTemplateApiMapper::toApi)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new MessageTemplateNotFoundException(templateKey));
    }

    @Override
    public ResponseEntity<MessageTemplateVersion> updateMessageTemplate(String templateKey, UpdateMessageTemplateRequest request) {
        OffsetDateTime activeFrom = request.getActiveFrom() != null ? request.getActiveFrom() : OffsetDateTime.now(clock);
        org.ups.ticketsoporte.enroutenotification.domain.MessageTemplateVersion created =
                updateMessageTemplateUseCase.update(templateKey, request.getContent(), request.getCreatedBy(), activeFrom);
        return ResponseEntity.status(HttpStatus.CREATED).body(MessageTemplateApiMapper.toApi(created));
    }

    @Override
    public ResponseEntity<List<MessageTemplateVersion>> listMessageTemplateVersions(String templateKey) {
        List<MessageTemplateVersion> versions = messageTemplateRepository.findHistory(templateKey).stream()
                .map(MessageTemplateApiMapper::toApi)
                .toList();
        return ResponseEntity.ok(versions);
    }
}
