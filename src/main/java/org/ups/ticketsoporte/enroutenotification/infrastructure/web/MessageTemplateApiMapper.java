package org.ups.ticketsoporte.enroutenotification.infrastructure.web;

import org.ups.ticketsoporte.enroutenotification.infrastructure.web.generated.model.MessageTemplateVersion;

final class MessageTemplateApiMapper {

    private MessageTemplateApiMapper() {
    }

    static MessageTemplateVersion toApi(org.ups.ticketsoporte.enroutenotification.domain.MessageTemplateVersion domain) {
        MessageTemplateVersion api = new MessageTemplateVersion();
        api.setId(domain.id());
        api.setTemplateKey(domain.templateKey());
        api.setContent(domain.content());
        api.setVersion(domain.version());
        api.setActiveFrom(domain.activeFrom());
        api.setCreatedBy(domain.createdBy());
        return api;
    }
}
