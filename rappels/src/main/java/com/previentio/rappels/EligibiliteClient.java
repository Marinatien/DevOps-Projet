package com.previentio.rappels;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

// C'est ici que rappels appelle le service eligibilite (le lien entre les 2 services)
@Component
public class EligibiliteClient {

    private final RestClient restClient;

    public EligibiliteClient(@Value("${eligibilite.url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    public DepistageDto getDepistage(String id) {
        try {
            return restClient.get()
                    .uri("/depistages/{id}", id)
                    .retrieve()
                    .body(DepistageDto.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Dépistage inconnu");
        } catch (ResourceAccessException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Service eligibilite injoignable");
        }
    }
}
