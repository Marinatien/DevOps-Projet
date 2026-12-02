package com.previentio.rappels;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record RappelResponse(
        @JsonProperty("date_prochain") LocalDate dateProchain,
        String ics) {
}
