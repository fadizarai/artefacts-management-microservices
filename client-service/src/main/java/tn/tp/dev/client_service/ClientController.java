package tn.tp.dev.client_service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * Controleur REST de client-service.
 * Expose les routes /client/artifacts/{id}/... et delegue la logique a ClientService.
 */
@RestController
@RequestMapping("/client/artifacts/{id}")
public class ClientController {
    // DTO pour recevoir un commentaire ou une demande
    public record Message(String message) {}
    // DTO representant une version dans la vue client
    public record VersionView(int number, String content, String creator) {}
    // DTO representant un artefact dans la vue client
    public record ArtifactView(String id, String name, String type, String state, List<VersionView> versions) {}

    private final ClientService service;

    public ClientController(ClientService service) {
        this.service = service;
    }

    // GET /client/artifacts/{id} -> Consulte un artefact et ses versions
    @GetMapping
    public ArtifactView view(@PathVariable String id) {
        return service.view(id);
    }

    // POST /client/artifacts/{id}/comments -> Ajoute un commentaire
    @PostMapping("/comments")
    public List<String> comment(@PathVariable String id, @RequestBody Message m) {
        return service.addComment(id, m.message());
    }

    // GET /client/artifacts/{id}/comments -> Liste les commentaires d'un artefact
    @GetMapping("/comments")
    public List<String> comments(@PathVariable String id) {
        return service.getComments(id);
    }

    // POST /client/artifacts/{id}/modification-requests -> Envoie une demande de modification (202 Accepted)
    @PostMapping("/modification-requests")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void askModification(@PathVariable String id, @RequestBody Message m) {
        service.sendRequest(id, "MODIFICATION", m.message());
    }

    // POST /client/artifacts/{id}/validation-requests -> Envoie une demande de validation (202 Accepted)
    @PostMapping("/validation-requests")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void askValidation(@PathVariable String id, @RequestBody Message m) {
        service.sendRequest(id, "VALIDATION", m.message());
    }
}
