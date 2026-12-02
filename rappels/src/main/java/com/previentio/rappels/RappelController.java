package com.previentio.rappels;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class RappelController {

    private final RappelService service;

    public RappelController(RappelService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok", "service", "rappels");
    }

    // POST /rappels  { "depistage_id": "mammographie", "date_dernier": "2026-10-15" }
    @PostMapping("/rappels")
    public RappelResponse creer(@RequestBody RappelRequest req) {
        return service.generer(req);
    }
}
