package org.ups.ticketsoporte.enroutenotification.functional;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.ups.ticketsoporte.enroutenotification.infrastructure.persistence.MessageTemplateVersionJpaEntity;
import org.ups.ticketsoporte.enroutenotification.infrastructure.persistence.MessageTemplateVersionSpringDataRepository;
import org.ups.ticketsoporte.enroutenotification.infrastructure.web.generated.model.MessageTemplateVersion;
import org.ups.ticketsoporte.enroutenotification.infrastructure.web.generated.model.UpdateMessageTemplateRequest;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class MessageTemplateSteps {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private MessageTemplateVersionSpringDataRepository jpaRepository;

    private String templateKey;
    private ResponseEntity<MessageTemplateVersion> lastResponse;

    @Given("una plantilla de mensaje activa")
    public void unaPlantillaDeMensajeActiva() {
        templateKey = "test-template-" + UUID.randomUUID();
        jpaRepository.save(new MessageTemplateVersionJpaEntity(UUID.randomUUID(), templateKey,
                "Texto original {technicianName}", 1, OffsetDateTime.now().minusDays(1), "po@example.com"));
    }

    @When("el PO o gerente edita su texto y guarda el cambio")
    public void elPoOGerenteEditaSuTextoYGuardaElCambio() {
        UpdateMessageTemplateRequest request = new UpdateMessageTemplateRequest("Texto nuevo {technicianName}", "po@example.com");
        String url = "http://localhost:" + port + "/api/message-templates/" + templateKey;
        restTemplate.exchange(url, HttpMethod.PUT, new HttpEntity<>(request), MessageTemplateVersion.class);
    }

    @Then("la siguiente consulta de la plantilla activa devuelve el texto actualizado")
    public void laSiguienteConsultaDeLaPlantillaActivaDevuelveElTextoActualizado() {
        String url = "http://localhost:" + port + "/api/message-templates/" + templateKey;
        ResponseEntity<MessageTemplateVersion> response = restTemplate.getForEntity(url, MessageTemplateVersion.class);

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getContent()).isEqualTo("Texto nuevo {technicianName}");
    }

    @Then("el historial de la plantilla muestra ambas versiones")
    public void elHistorialDeLaPlantillaMuestraAmbasVersiones() {
        String url = "http://localhost:" + port + "/api/message-templates/" + templateKey + "/versions";
        ResponseEntity<MessageTemplateVersion[]> response = restTemplate.getForEntity(url, MessageTemplateVersion[].class);

        List<MessageTemplateVersion> versions = List.of(response.getBody());
        assertThat(versions).hasSize(2);
        assertThat(versions).extracting(MessageTemplateVersion::getVersion).containsExactlyInAnyOrder(1, 2);
    }

    @When("se consulta una plantilla que nunca fue creada")
    public void seConsultaUnaPlantillaQueNuncaFueCreada() {
        String unknownKey = "unknown-template-" + UUID.randomUUID();
        String url = "http://localhost:" + port + "/api/message-templates/" + unknownKey;
        lastResponse = restTemplate.getForEntity(url, MessageTemplateVersion.class);
    }

    @Then("la respuesta indica que la plantilla no fue encontrada")
    public void laRespuestaIndicaQueLaPlantillaNoFueEncontrada() {
        assertThat(lastResponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }
}
