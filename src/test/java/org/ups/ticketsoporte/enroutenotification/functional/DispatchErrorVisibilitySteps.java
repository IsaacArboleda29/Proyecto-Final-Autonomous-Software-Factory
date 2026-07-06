package org.ups.ticketsoporte.enroutenotification.functional;

import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.ups.ticketsoporte.enroutenotification.domain.JobStatus;
import org.ups.ticketsoporte.enroutenotification.domain.NotificationChannel;
import org.ups.ticketsoporte.enroutenotification.functional.support.RecordingNotificationChannelAdapter;
import org.ups.ticketsoporte.enroutenotification.infrastructure.persistence.JobJpaEntity;
import org.ups.ticketsoporte.enroutenotification.infrastructure.persistence.JobSpringDataRepository;
import org.ups.ticketsoporte.enroutenotification.infrastructure.web.generated.model.DispatchEnRouteRequest;
import org.ups.ticketsoporte.enroutenotification.infrastructure.web.generated.model.DispatchNotification;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

public class DispatchErrorVisibilitySteps {

    private static final UUID TECHNICIAN_ID = UUID.fromString("99999999-9999-9999-9999-999999999999");
    private static final OffsetDateTime ESTIMATED_ARRIVAL = OffsetDateTime.parse("2026-07-05T15:30:00Z");

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JobSpringDataRepository jobSpringDataRepository;

    @Autowired
    private RecordingNotificationChannelAdapter recordingAdapter;

    private UUID jobId;
    private ResponseEntity<DispatchNotification> lastResponse;

    @Before
    public void resetRecordedMessages() {
        recordingAdapter.clear();
    }

    @Given("un trabajo agendado sin teléfono de cliente cargado")
    public void unTrabajoAgendadoSinTelefonoDeClienteCargado() {
        jobId = UUID.randomUUID();
        jobSpringDataRepository.save(new JobJpaEntity(jobId, JobStatus.SCHEDULED, TECHNICIAN_ID, "Carlos Perez",
                null, NotificationChannel.WHATSAPP, "Servicios Residenciales UPS"));
    }

    @Given("un trabajo ya finalizado")
    public void unTrabajoYaFinalizado() {
        jobId = UUID.randomUUID();
        jobSpringDataRepository.save(new JobJpaEntity(jobId, JobStatus.COMPLETED, TECHNICIAN_ID, "Carlos Perez",
                "+50588887777", NotificationChannel.WHATSAPP, "Servicios Residenciales UPS"));
    }

    @When("el técnico marca \"voy en camino\"")
    public void elTecnicoMarcaVoyEnCamino() {
        DispatchEnRouteRequest request = new DispatchEnRouteRequest(TECHNICIAN_ID, ESTIMATED_ARRIVAL);
        String url = "http://localhost:" + port + "/api/jobs/" + jobId + "/dispatch-notifications";
        restTemplate.postForEntity(url, request, DispatchNotification.class);
    }

    @Then("el sistema no envía ningún mensaje")
    public void elSistemaNoEnviaNingunMensaje() {
        assertThat(recordingAdapter.sentMessages()).isEmpty();
    }

    @Then("el error queda visible al consultar el último intento del trabajo")
    public void elErrorQuedaVisibleAlConsultarElUltimoIntentoDelTrabajo() {
        String url = "http://localhost:" + port + "/api/jobs/" + jobId + "/dispatch-notifications/latest";
        ResponseEntity<DispatchNotification> response = restTemplate.getForEntity(url, DispatchNotification.class);

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getResult()).isNotEqualTo(DispatchNotification.ResultEnum.SENT);
        assertThat(response.getBody().getFailureReason()).isNotBlank();
    }

    @When("el gerente consulta el último intento de un trabajo inexistente")
    public void elGerenteConsultaElUltimoIntentoDeUnTrabajoInexistente() {
        UUID unknownJobId = UUID.randomUUID();
        String url = "http://localhost:" + port + "/api/jobs/" + unknownJobId + "/dispatch-notifications/latest";
        lastResponse = restTemplate.getForEntity(url, DispatchNotification.class);
    }

    @Then("la respuesta indica que no fue encontrado")
    public void laRespuestaIndicaQueNoFueEncontrado() {
        assertThat(lastResponse.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @When("el técnico marca \"voy en camino\" para un trabajo inexistente")
    public void elTecnicoMarcaVoyEnCaminoParaUnTrabajoInexistente() {
        UUID unknownJobId = UUID.randomUUID();
        DispatchEnRouteRequest request = new DispatchEnRouteRequest(TECHNICIAN_ID, ESTIMATED_ARRIVAL);
        String url = "http://localhost:" + port + "/api/jobs/" + unknownJobId + "/dispatch-notifications";
        lastResponse = restTemplate.postForEntity(url, request, DispatchNotification.class);
    }
}
