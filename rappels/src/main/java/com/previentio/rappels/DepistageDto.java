package com.previentio.rappels;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

// Ce que rappels a besoin de connaître d'un dépistage (le reste est ignoré)
@JsonIgnoreProperties(ignoreUnknown = true)
public record DepistageDto(
        String id,
        String nom,
        @JsonProperty("frequence_mois") int frequenceMois) {
}
