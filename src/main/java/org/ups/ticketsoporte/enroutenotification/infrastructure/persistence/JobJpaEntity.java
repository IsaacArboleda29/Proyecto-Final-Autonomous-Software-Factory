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
import org.ups.ticketsoporte.enroutenotification.domain.JobStatus;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationChannel;

import java.util.UUID;

@Entity
@Table(name = "job")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class JobJpaEntity {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    private JobStatus status;

    private UUID technicianId;

    private String technicianName;

    private String customerPhone;

    @Enumerated(EnumType.STRING)
    private NotificationChannel customerChannel;

    private String businessName;
}
