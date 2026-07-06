package org.ups.ticketsoporte.enroutenotification.domain;

public enum DispatchResult {
    SENT,
    SKIPPED_NO_PHONE,
    FAILED_CHANNEL,
    REJECTED_INVALID_STATE
}
