package tn.tp.dev.review_service;

import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.tp.dev.contracts.ArtifactSubmitted;
import tn.tp.dev.contracts.ReviewDecided;
import tn.tp.dev.contracts.Topics;
import tn.tp.dev.contracts.grpc.ArtifactId;
import tn.tp.dev.contracts.grpc.ArtifactQueryGrpc;

import java.util.List;

/**
 * Couche metier (@Service) de review-service.
 * Gere le cycle de vie des revues, les feedbacks, la regle P5 (DoD),
 * les appels gRPC vers artifact-service et les notifications Kafka.
 */
@Service
public class ReviewService {
    private final ReviewRepository repository;
    private final KafkaTemplate<String, Object> kafka;

    // Client gRPC synchrone vers artifact-service (configure dans application.properties)
    @GrpcClient("artifact")
    private ArtifactQueryGrpc.ArtifactQueryBlockingStub artifacts;

    public ReviewService(ReviewRepository repository, KafkaTemplate<String, Object> kafka) {
        this.repository = repository;
        this.kafka = kafka;
    }

    /**
     * Appele quand Kafka recoit "artifact-submitted" : cree une nouvelle revue EN_ATTENTE.
     */
    @Transactional
    public void createFromSubmission(ArtifactSubmitted e) {
        Review r = new Review();
        r.artifactId = e.artifactId();
        r.version = e.version();
        repository.save(r);
    }

    /** Retourne toutes les revues en base. */
    @Transactional(readOnly = true)
    public List<Review> all() {
        return repository.findAll();
    }

    /**
     * Demarre l'examen : appelle artifact-service en gRPC (StartReview)
     * pour passer l'artefact a EN_REVISION, puis passe la revue a EN_COURS.
     */
    @Transactional
    public Review start(String id) {
        Review r = find(id);
        check(r, "EN_ATTENTE"); // Verifie que la revue est bien en attente
        artifacts.startReview(ArtifactId.newBuilder().setId(r.artifactId).build());
        r.state = "EN_COURS";
        return repository.save(r);
    }

    /** Ajoute un feedback non traite a une revue en cours. */
    @Transactional
    public Review addFeedback(String id, String message) {
        Review r = find(id);
        check(r, "EN_COURS");
        r.feedbacks.add(new Review.Feedback(message));
        return repository.save(r);
    }

    /** Marque un feedback (identifie par son index) comme traite par le proprietaire. */
    @Transactional
    public Review treat(String id, int index) {
        Review r = find(id);
        if (index < 0 || index >= r.feedbacks.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Feedback introuvable");
        }
        r.feedbacks.get(index).treated = true;
        return repository.save(r);
    }

    /**
     * Rend la decision finale (DoD satisfaite ou non).
     * Regle P5 : impossible d'approuver s'il reste au moins un feedback non traite.
     * Publie ensuite l'evenement "review-decided" sur Kafka.
     */
    @Transactional
    public Review decide(String id, boolean dodSatisfied) {
        Review r = find(id);
        check(r, "EN_COURS");
        if (dodSatisfied && hasOpenFeedback(r.artifactId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Feedback non traite (regle P5)");
        }
        r.state = dodSatisfied ? "APPROUVE" : "REJETE";
        Review saved = repository.save(r);
        // Notifie artifact-service via Kafka
        kafka.send(Topics.DECIDED, saved.artifactId, new ReviewDecided(saved.artifactId, dodSatisfied));
        return saved;
    }

    /** Verifie si un artefact possede au moins un feedback non traite sur l'une de ses revues. */
    private boolean hasOpenFeedback(String artifactId) {
        for (Review r : repository.findByArtifactId(artifactId)) {
            for (Review.Feedback f : r.feedbacks) {
                if (!f.treated) return true;
            }
        }
        return false;
    }

    /** Recherche une revue par ID ou leve une 404. */
    private Review find(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review introuvable"));
    }

    /** Verifie que la revue est dans l'etat attendu, sinon leve une 409 CONFLICT. */
    private void check(Review r, String expected) {
        if (!r.state.equals(expected)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La review est " + r.state);
        }
    }
}
