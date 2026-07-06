package org.ups.ticketsoporte.enroutenotification.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.ups.ticketsoporte.enroutenotification.domain.DispatchResult;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationChannel;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "dispatch_notification")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DispatchNotificationJpaEntity {

    @Id
    private UUID id;

    private UUID jobId;

    private String technicianName;

    private OffsetDateTime estimatedArrivalTime;

    @Enumerated(EnumType.STRING)
    private NotificationChannel channel;

    private UUID templateVersionId;

    @Enumerated(EnumType.STRING)
    private DispatchResult result;

    private String failureReason;

    private OffsetDateTime dispatchedAt;
}
