package org.ups.ticketsoporte.enroutenotification.infrastructure.persistence;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.ups.ticketsoporte.enroutenotification.application.MessageTemplateRepository;
import org.ups.ticketsoporte.enroutenotification.domain.MessageTemplateVersion;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class MessageTemplateRepositoryIntegrationTest {

    @Autowired
    private MessageTemplateVersionSpringDataRepository jpaRepository;

    private MessageTemplateRepository repository;
    private String templateKey;

    @BeforeEach
    void setUp() {
        repository = new MessageTemplateRepositoryAdapter(jpaRepository);
        templateKey = "test-template-" + UUID.randomUUID();
    }

    @Test
    void resolvesTheHighestVersionThatIsAlreadyActive() {
        OffsetDateTime now = OffsetDateTime.now();
        repository.save(new MessageTemplateVersion(UUID.randomUUID(), templateKey, "v1", 1, now.minusDays(2), "po"));
        repository.save(new MessageTemplateVersion(UUID.randomUUID(), templateKey, "v2", 2, now.minusDays(1), "po"));
        repository.save(new MessageTemplateVersion(UUID.randomUUID(), templateKey, "v3-future", 3, now.plusDays(1), "po"));

        Optional<MessageTemplateVersion> active = repository.findActive(templateKey, now);

        assertThat(active).isPresent();
        assertThat(active.get().version()).isEqualTo(2);
    }

    @Test
    void keepsFullHistoryOrderedByVersionDescending() {
        OffsetDateTime now = OffsetDateTime.now();
        repository.save(new MessageTemplateVersion(UUID.randomUUID(), templateKey, "v1", 1, now.minusDays(2), "po"));
        repository.save(new MessageTemplateVersion(UUID.randomUUID(), templateKey, "v2", 2, now.minusDays(1), "po"));

        List<MessageTemplateVersion> history = repository.findHistory(templateKey);

        assertThat(history).extracting(MessageTemplateVersion::version).containsExactly(2, 1);
    }
}
