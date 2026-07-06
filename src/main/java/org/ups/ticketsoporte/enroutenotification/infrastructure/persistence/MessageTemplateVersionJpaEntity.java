package org.ups.ticketsoporte.enroutenotification.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "message_template_version")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MessageTemplateVersionJpaEntity {

    @Id
    private UUID id;

    private String templateKey;

    private String content;

    private Integer version;

    private OffsetDateTime activeFrom;

    private String createdBy;
}
