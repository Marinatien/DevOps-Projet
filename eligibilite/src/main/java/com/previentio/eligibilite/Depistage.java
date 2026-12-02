package com.previentio.eligibilite;

import com.fasterxml.jackson.annotation.JsonProperty;

public record Depistage(
        String id,
        String nom,
        @JsonProperty("age_min") int ageMin,
        @JsonProperty("age_max") int ageMax,
        String sexe,
        @JsonProperty("frequence_mois") int frequenceMois,
        @JsonProperty("source_url") String sourceUrl) {
}
