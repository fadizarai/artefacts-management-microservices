package tn.tp.dev.artifact_service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.kafka.core.KafkaTemplate;
import tn.tp.dev.contracts.*;
import java.util.*;

@RestController
@RequestMapping("/artifacts")
public class ArtifactController {
    public record Create(String name, String type, String description, String owner,
                         Map<String, String> characteristics, String content) {}
    public record Revise(String content, String creator) {}

    private final ArtifactStore store;
    private final KafkaTemplate<String, Object> kafka;

    public ArtifactController(ArtifactStore store, KafkaTemplate<String, Object> kafka) {
        this.store = store;
        this.kafka = kafka;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Artifact create(@RequestBody Create r) {
        if (blank(r.name()) || blank(r.owner()) || blank(r.content()) || blank(r.type())
                || !java.util.List.of("document", "diagramme", "prototype", "composant").contains(r.type().toLowerCase()))
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Nom, type valide, proprietaire et contenu sont obligatoires");
        Artifact a = new Artifact();
        a.name = r.name();
        a.type = r.type();
        a.description = r.description();
        a.owner = r.owner();
        a.characteristics = r.characteristics();
        a.versions.add(new Artifact.Version(1, r.content(), r.owner()));
        store.save(a);
        return a;
    }

    private static boolean blank(String s) { return s == null || s.isBlank(); }

    @GetMapping
    public Collection<Artifact> all() { return store.all(); }

    @GetMapping("/{id}")
    public Artifact one(@PathVariable String id) { return store.get(id); }

    @PutMapping("/{id}")
    public Artifact revise(@PathVariable String id, @RequestBody Revise r) {
        if (blank(r.content()))
            throw new org.springframework.web.server.ResponseStatusException(HttpStatus.BAD_REQUEST, "Contenu obligatoire");
        Artifact a = store.move(id, State.BROUILLON, State.BROUILLON, State.REJETE, State.SOUMIS, State.EN_REVISION, State.APPROUVE);
        String creator = blank(r.creator()) ? a.owner : r.creator();
        a.versions.add(new Artifact.Version(a.versions.size() + 1, r.content(), creator));
        return a;
    }

    @PostMapping("/{id}/submit")
    public Artifact submit(@PathVariable String id) {
        Artifact a = store.move(id, State.SOUMIS, State.BROUILLON);
        kafka.send(Topics.SUBMITTED, id, new ArtifactSubmitted(id, a.versions.size()));
        return a;
    }

    @PostMapping("/{id}/archive")
    public Artifact archive(@PathVariable String id) {
        return store.move(id, State.ARCHIVE, State.APPROUVE, State.REJETE);
    }
}
