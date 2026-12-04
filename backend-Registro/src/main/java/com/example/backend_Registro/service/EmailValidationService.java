package com.example.backend_Registro.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.Locale;

@Service
public class EmailValidationService {

    private final RestClient restClient;
    private final String apiKey;
    private final String apiHost;

    public EmailValidationService(
            @Value("${rapidapi.email-validation.base-url}") String baseUrl,
            @Value("${rapidapi.email-validation.host}") String apiHost,
            @Value("${rapidapi.email-validation.key:}") String apiKey
    ) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(8));

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
        this.apiHost = apiHost;
        this.apiKey = apiKey;
    }

    public void validarCorreo(String email) {
        if (apiKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Configura RAPIDAPI_EMAIL_VALIDATION_KEY en el entorno del backend."
            );
        }

        ValidectResponse respuesta;
        try {
            respuesta = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v1/verify")
                            .queryParam("email", "{email}")
                            .build(email))
                    .header("X-RapidAPI-Key", apiKey)
                    .header("X-RapidAPI-Host", apiHost)
                    .retrieve()
                    .body(ValidectResponse.class);
        } catch (RestClientResponseException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "RapidAPI rechazó la validación del correo (HTTP "
                            + ex.getStatusCode().value() + "). Revisa la clave y el límite del plan.",
                    ex
            );
        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "No fue posible conectar con el servicio externo de validación de correo.",
                    ex
            );
        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No fue posible interpretar la respuesta del servicio externo de validación.",
                    ex
            );
        }

        if (respuesta == null || respuesta.status() == null || respuesta.status().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "El servicio externo devolvió una respuesta de validación vacía."
            );
        }

        switch (respuesta.status().toLowerCase(Locale.ROOT)) {
            case "valid" -> {
                return;
            }
            case "invalid" -> throw new IllegalArgumentException(
                    "El correo no pudo validarse. Revisa que la dirección esté escrita correctamente."
            );
            case "accept_all", "unknown" -> throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "No se pudo confirmar que el correo sea válido. Prueba con otra dirección."
            );
            default -> throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "El servicio externo devolvió un estado de validación desconocido."
            );
        }
    }

    private record ValidectResponse(String status, String reason) {
    }
}
