package org.ups.ticketsoporte.enroutenotification.functional;

import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Une el contexto Spring Boot a los escenarios de Cucumber; las clases de
 * step definitions autowirean {@code TestRestTemplate} directamente
 * ({@code @AutoConfigureTestRestTemplate} lo registra como bean).
 */
@CucumberContextConfiguration
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
public class CucumberSpringConfiguration {
}
