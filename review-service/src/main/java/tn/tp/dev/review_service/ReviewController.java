package tn.tp.dev.review_service;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.web.bind.annotation.*;
import tn.tp.dev.contracts.ArtifactSubmitted;
import tn.tp.dev.contracts.Topics;

import java.util.List;

/**
 * Controleur REST et consommateur Kafka de review-service.
 * Delegue toute la logique metier a ReviewService.
 */
@RestController
@RequestMapping("/reviews")
public class ReviewController {
    // DTO pour l'ajout d'un feedback
    public record NewFeedback(String message) {}
    // DTO pour la decision DoD (Definition of Done)
    public record Decision(boolean dodSatisfied) {}

    private final ReviewService service;

    public ReviewController(ReviewService service) {
        this.service = service;
    }

    // Ecoute le topic "artifact-submitted" et cree une revue EN_ATTENTE
    @KafkaListener(topics = Topics.SUBMITTED)
    public void onSubmitted(ArtifactSubmitted e) {
        service.createFromSubmission(e);
    }

    // GET /reviews -> Liste toutes les revues
    @GetMapping
    public List<Review> all() {
        return service.all();
    }

    // POST /reviews/{id}/start -> Demarre l'examen
    @PostMapping("/{id}/start")
    public Review start(@PathVariable String id) {
        return service.start(id);
    }

    // POST /reviews/{id}/feedbacks -> Ajoute un feedback
    @PostMapping("/{id}/feedbacks")
    public Review addFeedback(@PathVariable String id, @RequestBody NewFeedback body) {
        return service.addFeedback(id, body.message());
    }

    // POST /reviews/{id}/feedbacks/{index}/treat -> Marque un feedback comme traite
    @PostMapping("/{id}/feedbacks/{index}/treat")
    public Review treat(@PathVariable String id, @PathVariable int index) {
        return service.treat(id, index);
    }

    // POST /reviews/{id}/decision -> Valide (dodSatisfied=true) ou rejette (false)
    @PostMapping("/{id}/decision")
    public Review decide(@PathVariable String id, @RequestBody Decision d) {
        return service.decide(id, d.dodSatisfied());
    }
}
