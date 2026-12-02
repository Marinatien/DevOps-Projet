package com.previentio.eligibilite;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Optional;

@Service
public class DepistageService {

    private final List<Depistage> depistages;

    // Pour l'instant les règles sont dans un fichier JSON.
    // Plus tard : on pourra les mettre en base (une base par service).
    public DepistageService(ObjectMapper mapper) throws IOException {
        try (InputStream in = new ClassPathResource("depistages.json").getInputStream()) {
            this.depistages = mapper.readValue(in, new TypeReference<List<Depistage>>() {});
        }
    }

    public List<Depistage> pourProfil(int age, String sexe) {
        return depistages.stream()
                .filter(d -> age >= d.ageMin() && age <= d.ageMax())
                .filter(d -> d.sexe().equals("TOUS") || d.sexe().equals(sexe))
                .toList();
    }

    public Optional<Depistage> parId(String id) {
        return depistages.stream().filter(d -> d.id().equals(id)).findFirst();
    }
}
