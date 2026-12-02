package com.previentio.rappels;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record RappelRequest(
        @JsonProperty("depistage_id") String depistageId,
        @JsonProperty("date_dernier") LocalDate dateDernier) {
}
