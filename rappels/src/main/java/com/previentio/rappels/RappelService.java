package com.previentio.rappels;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
public class RappelService {

    private static final DateTimeFormatter ICS_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter ICS_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'");

    private final EligibiliteClient eligibilite;

    public RappelService(EligibiliteClient eligibilite) {
        this.eligibilite = eligibilite;
    }

    public RappelResponse generer(RappelRequest req) {
        if (req.depistageId() == null || req.depistageId().isBlank() || req.dateDernier() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "depistage_id et date_dernier (YYYY-MM-DD) sont obligatoires");
        }

        // 1. on demande la fréquence au service eligibilite
        DepistageDto depistage = eligibilite.getDepistage(req.depistageId());

        // 2. on calcule la prochaine date
        LocalDate prochain = req.dateDernier().plusMonths(depistage.frequenceMois());

        // 3. on génère le fichier .ics
        return new RappelResponse(prochain, construireIcs(depistage, prochain));
    }

    private String construireIcs(DepistageDto d, LocalDate date) {
        String stamp = LocalDateTime.now(ZoneOffset.UTC).format(ICS_STAMP);
        return String.join("\r\n",
                "BEGIN:VCALENDAR",
                "VERSION:2.0",
                "PRODID:-//Previentio//Rappels//FR",
                "BEGIN:VEVENT",
                "UID:" + UUID.randomUUID() + "@previentio",
                "DTSTAMP:" + stamp,
                "DTSTART;VALUE=DATE:" + date.format(ICS_DATE),
                "SUMMARY:" + echapper("Rappel : " + d.nom()),
                "DESCRIPTION:" + echapper("Pensez à prendre rendez-vous pour ce dépistage."),
                "END:VEVENT",
                "END:VCALENDAR",
                "");
    }

    // Dans un .ics, virgules, points-virgules et antislashs doivent être échappés
    private String echapper(String texte) {
        return texte.replace("\\", "\\\\").replace(",", "\\,").replace(";", "\\;");
    }
}
