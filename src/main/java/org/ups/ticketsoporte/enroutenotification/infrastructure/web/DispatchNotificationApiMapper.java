package org.ups.ticketsoporte.enroutenotification.infrastructure.web;

import org.ups.ticketsoporte.enroutenotification.infrastructure.web.generated.model.DispatchNotification;

final class DispatchNotificationApiMapper {

    private DispatchNotificationApiMapper() {
    }

    static DispatchNotification toApi(org.ups.ticketsoporte.enroutenotification.domain.DispatchNotification domain) {
        DispatchNotification api = new DispatchNotification();
        api.setId(domain.id());
        api.setJobId(domain.jobId());
        api.setTechnicianName(domain.technicianName());
        api.setEstimatedArrivalTime(domain.estimatedArrivalTime());
        api.setChannel(DispatchNotification.ChannelEnum.valueOf(domain.channel().name()));
        api.setTemplateVersionId(domain.templateVersionId());
        api.setResult(DispatchNotification.ResultEnum.valueOf(domain.result().name()));
        api.setFailureReason(domain.failureReason());
        api.setDispatchedAt(domain.dispatchedAt());
        return api;
    }
}
