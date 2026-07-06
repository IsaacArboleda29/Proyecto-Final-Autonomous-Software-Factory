package org.ups.ticketsoporte.enroutenotification.application;

public class MessageTemplateNotFoundException extends RuntimeException {

    public MessageTemplateNotFoundException(String templateKey) {
        super("No hay una version activa para la plantilla " + templateKey);
    }
}
