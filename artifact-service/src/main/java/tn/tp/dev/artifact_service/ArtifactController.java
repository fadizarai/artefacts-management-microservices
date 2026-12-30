package tn.tp.dev.artifact_service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.*;

/**
 * Controleur REST de artifact-service.
 * Recoit les requetes HTTP (via la Gateway) et delegue toute la logique a ArtifactService.
 */
@RestController
@RequestMapping("/artifacts") // Prefix commun pour toutes les routes de ce controleur
public class ArtifactController {
    // DTO (Data Transfer Object) pour la creation d'un artefact
    public record Create(String name, String type, String description, String owner,
                         Map<String, String> characteristics, String content) {}
    // DTO pour la modification / creation d'une nouvelle version
    public record Revise(String content, String creator) {}

    private final ArtifactService service;

    // Injection de dependance par constructeur
    public ArtifactController(ArtifactService service) {
        this.service = service;
    }

    // POST /artifacts -> Cree un artefact (retourne HTTP 201 Created)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Artifact create(@RequestBody Create r) {
        return service.create(r);
    }

    // GET /artifacts -> Retourne la liste de tous les artefacts
    @GetMapping
    public List<Artifact> all() {
        return service.all();
    }

    // GET /artifacts/{id} -> Retourne un artefact par son identifiant
    @GetMapping("/{id}")
    public Artifact one(@PathVariable String id) {
        return service.get(id);
    }

    // PUT /artifacts/{id} -> Modifie un artefact (ajoute une version et repasse en BROUILLON)
    @PutMapping("/{id}")
    public Artifact revise(@PathVariable String id, @RequestBody Revise r) {
        return service.revise(id, r);
    }

    // POST /artifacts/{id}/submit -> Soumet l'artefact pour revue
    @PostMapping("/{id}/submit")
    public Artifact submit(@PathVariable String id) {
        return service.submit(id);
    }

    // POST /artifacts/{id}/archive -> Archive un artefact approuve ou rejete
    @PostMapping("/{id}/archive")
    public Artifact archive(@PathVariable String id) {
        return service.archive(id);
    }
}
