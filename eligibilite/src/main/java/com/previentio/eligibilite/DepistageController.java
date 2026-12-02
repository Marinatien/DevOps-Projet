package com.previentio.eligibilite;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@RestController
public class DepistageController {

    private final DepistageService service;

    public DepistageController(DepistageService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "service", "eligibilite");
    }

    // GET /depistages?age=52&sexe=F
    @GetMapping("/depistages")
    public List<Depistage> lister(@RequestParam int age, @RequestParam String sexe) {
        String s = sexe.toUpperCase();
        if (!s.equals("F") && !s.equals("H")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "sexe doit valoir F ou H");
        }
        return service.pourProfil(age, s);
    }

    // GET /depistages/mammographie  (appelé plus tard par le service rappels)
    @GetMapping("/depistages/{id}")
    public Depistage get(@PathVariable String id) {
        return service.parId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Dépistage inconnu"));
    }
}
