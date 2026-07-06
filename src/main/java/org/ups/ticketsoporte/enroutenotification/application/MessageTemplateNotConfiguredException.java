package org.ups.ticketsoporte.enroutenotification.application;

public class MessageTemplateNotConfiguredException extends RuntimeException {

    public MessageTemplateNotConfiguredException(String templateKey) {
        super("No hay una version activa configurada para la plantilla " + templateKey);
    }
}
