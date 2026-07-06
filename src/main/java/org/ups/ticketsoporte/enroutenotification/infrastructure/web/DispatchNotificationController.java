package org.ups.ticketsoporte.enroutenotification.infrastructure.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.ups.ticketsoporte.enroutenotification.application.DispatchEnRouteNotificationUseCase;
import org.ups.ticketsoporte.enroutenotification.application.DispatchNotificationNotFoundException;
import org.ups.ticketsoporte.enroutenotification.domain.DispatchResult;
import org.ups.ticketsoporte.enroutenotification.infrastructure.web.generated.api.DispatchNotificationsApi;
import org.ups.ticketsoporte.enroutenotification.infrastructure.web.generated.model.DispatchEnRouteRequest;
import org.ups.ticketsoporte.enroutenotification.infrastructure.web.generated.model.DispatchNotification;

import java.util.UUID;

@RestController
public class DispatchNotificationController implements DispatchNotificationsApi {

    private final DispatchEnRouteNotificationUseCase dispatchEnRouteNotificationUseCase;

    public DispatchNotificationController(DispatchEnRouteNotificationUseCase dispatchEnRouteNotificationUseCase) {
        this.dispatchEnRouteNotificationUseCase = dispatchEnRouteNotificationUseCase;
    }

    @Override
    public ResponseEntity<DispatchNotification> dispatchEnRouteNotification(UUID jobId, DispatchEnRouteRequest dispatchEnRouteRequest) {
        org.ups.ticketsoporte.enroutenotification.domain.DispatchNotification result = dispatchEnRouteNotificationUseCase.dispatch(
                jobId, dispatchEnRouteRequest.getTechnicianId(), dispatchEnRouteRequest.getEstimatedArrivalTime());

        HttpStatus status = result.result() == DispatchResult.SENT ? HttpStatus.CREATED : HttpStatus.CONFLICT;
        return ResponseEntity.status(status).body(DispatchNotificationApiMapper.toApi(result));
    }

    @Override
    public ResponseEntity<DispatchNotification> getLatestDispatchNotification(UUID jobId) {
        return dispatchEnRouteNotificationUseCase.getLatest(jobId)
                .map(DispatchNotificationApiMapper::toApi)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new DispatchNotificationNotFoundException(jobId));
    }
}
