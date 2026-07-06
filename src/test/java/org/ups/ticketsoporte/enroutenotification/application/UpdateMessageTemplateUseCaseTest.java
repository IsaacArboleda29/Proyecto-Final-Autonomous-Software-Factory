package org.ups.ticketsoporte.enroutenotification.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.ups.ticketsoporte.enroutenotification.domain.MessageTemplateVersion;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateMessageTemplateUseCaseTest {

    private static final String TEMPLATE_KEY = "technician-en-route";

    @Mock
    private MessageTemplateRepository messageTemplateRepository;

    private UpdateMessageTemplateUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new UpdateMessageTemplateUseCase(messageTemplateRepository);
    }

    @Test
    void createsTheFirstVersionWhenNoHistoryExists() {
        when(messageTemplateRepository.findHistory(TEMPLATE_KEY)).thenReturn(List.of());
        when(messageTemplateRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        MessageTemplateVersion result = useCase.update(TEMPLATE_KEY, "contenido", "po@example.com", OffsetDateTime.now());

        assertThat(result.version()).isEqualTo(1);
    }

    @Test
    void incrementsTheVersionWithoutOverwritingHistory() {
        MessageTemplateVersion existing = new MessageTemplateVersion(
                UUID.randomUUID(), TEMPLATE_KEY, "viejo", 3, OffsetDateTime.now().minusDays(1), "po@example.com");
        when(messageTemplateRepository.findHistory(TEMPLATE_KEY)).thenReturn(List.of(existing));
        when(messageTemplateRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        MessageTemplateVersion result = useCase.update(TEMPLATE_KEY, "nuevo", "gerente@example.com", OffsetDateTime.now());

        assertThat(result.version()).isEqualTo(4);
        assertThat(result.content()).isEqualTo("nuevo");
    }
}
