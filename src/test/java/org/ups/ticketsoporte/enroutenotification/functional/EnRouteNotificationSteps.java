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

public class EnRouteNotificationSteps {

    private static final UUID TECHNICIAN_ID = UUID.fromString("99999999-9999-9999-9999-999999999999");
    private static final String TECHNICIAN_NAME = "Carlos Perez";
    private static final String BUSINESS_NAME = "Servicios Residenciales UPS";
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

    @Given("un trabajo agendado con teléfono de cliente cargado")
    public void unTrabajoAgendadoConTelefonoDeClienteCargado() {
        jobId = UUID.randomUUID();
        jobSpringDataRepository.save(new JobJpaEntity(jobId, JobStatus.SCHEDULED, TECHNICIAN_ID, TECHNICIAN_NAME,
                "+50588887777", NotificationChannel.WHATSAPP, BUSINESS_NAME));
    }

    @When("el técnico marca \"voy en camino\" con hora estimada de llegada")
    public void elTecnicoMarcaVoyEnCaminoConHoraEstimadaDeLlegada() {
        lastResponse = dispatch();
    }

    @When("el técnico marca \"voy en camino\" dos veces en menos de 60 segundos")
    public void elTecnicoMarcaVoyEnCaminoDosVecesEnMenosDe60Segundos() {
        lastResponse = dispatch();
        lastResponse = dispatch();
    }

    @Then("el cliente recibe un mensaje por el canal configurado")
    public void elClienteRecibeUnMensajePorElCanalConfigurado() {
        assertThat(lastResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(recordingAdapter.sentMessages()).hasSize(1);
    }

    @Then("el mensaje incluye el nombre del técnico, la hora estimada de llegada y el nombre del negocio")
    public void elMensajeIncluyeElNombreDelTecnicoLaHoraEstimadaDeLlegadaYElNombreDelNegocio() {
        String text = recordingAdapter.sentMessages().get(0).text();
        assertThat(text).contains(TECHNICIAN_NAME);
        assertThat(text).contains(ESTIMATED_ARRIVAL.toString());
        assertThat(text).contains(BUSINESS_NAME);
    }

    @Then("el cliente recibe un único mensaje")
    public void elClienteRecibeUnUnicoMensaje() {
        assertThat(recordingAdapter.sentMessages()).hasSize(1);
    }

    private ResponseEntity<DispatchNotification> dispatch() {
        DispatchEnRouteRequest request = new DispatchEnRouteRequest(TECHNICIAN_ID, ESTIMATED_ARRIVAL);
        String url = "http://localhost:" + port + "/api/jobs/" + jobId + "/dispatch-notifications";
        return restTemplate.postForEntity(url, request, DispatchNotification.class);
    }
}
