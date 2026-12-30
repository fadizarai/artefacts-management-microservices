package tn.tp.dev.deliverable_service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * Controleur REST de deliverable-service (/deliverables).
 * Delegue toute la logique metier a DeliverableService.
 */
@RestController
@RequestMapping("/deliverables")
public class DeliverableController {
    // DTO pour creer un livrable avec un nom et une liste d'IDs d'artefacts
    public record Create(String name, List<String> artifactIds) {}

    private final DeliverableService service;

    public DeliverableController(DeliverableService service) {
        this.service = service;
    }

    // POST /deliverables -> Cree un livrable (retourne 201 Created)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Deliverable create(@RequestBody Create r) {
        return service.create(r);
    }

    // GET /deliverables -> Liste tous les livrables
    @GetMapping
    public List<Deliverable> all() {
        return service.all();
    }

    // GET /deliverables/{id} -> Recupere un livrable par son ID
    @GetMapping("/{id}")
    public Deliverable one(@PathVariable String id) {
        return service.one(id);
    }
}
