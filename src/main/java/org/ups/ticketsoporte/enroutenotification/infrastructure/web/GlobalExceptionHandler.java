package org.ups.ticketsoporte.enroutenotification.infrastructure.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.ups.ticketsoporte.enroutenotification.application.DispatchNotificationNotFoundException;
import org.ups.ticketsoporte.enroutenotification.application.JobNotFoundException;
import org.ups.ticketsoporte.enroutenotification.application.MessageTemplateNotFoundException;
import org.ups.ticketsoporte.enroutenotification.infrastructure.web.generated.model.ErrorResponse;

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler({JobNotFoundException.class, DispatchNotificationNotFoundException.class, MessageTemplateNotFoundException.class})
    ResponseEntity<ErrorResponse> handleNotFound(RuntimeException exception) {
        ErrorResponse body = new ErrorResponse();
        body.setMessage(exception.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }
}
