package tn.tp.dev.review_service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import tn.tp.dev.contracts.*;
import tn.tp.dev.contracts.grpc.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/reviews")
public class ReviewController {
    public static class Feedback {
        public String message;
        public boolean treated;
    }
    public static class Review {
        public final String id = UUID.randomUUID().toString();
        public String artifactId;
        public int version;
        public String state = "EN_ATTENTE";
        public final List<Feedback> feedbacks = new ArrayList<>();
    }
    public record NewFeedback(String message) {}
    public record Decision(boolean dodSatisfied) {}

    private final Map<String, Review> reviews = new ConcurrentHashMap<>();
    private final KafkaTemplate<String, Object> kafka;

    @GrpcClient("artifact")
    private ArtifactQueryGrpc.ArtifactQueryBlockingStub artifacts;

    public ReviewController(KafkaTemplate<String, Object> kafka) { this.kafka = kafka; }

    @KafkaListener(topics = Topics.SUBMITTED)
    public void onSubmitted(ArtifactSubmitted e) {
        Review r = new Review();
        r.artifactId = e.artifactId();
        r.version = e.version();
        reviews.put(r.id, r);
    }

    @GetMapping
    public Collection<Review> all() { return reviews.values(); }

    @PostMapping("/{id}/start")
    public Review start(@PathVariable String id) {
        Review r = find(id);
        check(r, "EN_ATTENTE");
        artifacts.startReview(ArtifactId.newBuilder().setId(r.artifactId).build());
        r.state = "EN_COURS";
        return r;
    }

    @PostMapping("/{id}/feedbacks")
    public Review addFeedback(@PathVariable String id, @RequestBody NewFeedback body) {
        Review r = find(id);
        check(r, "EN_COURS");
        Feedback f = new Feedback();
        f.message = body.message();
        r.feedbacks.add(f);
        return r;
    }

    @PostMapping("/{id}/feedbacks/{index}/treat")
    public Review treat(@PathVariable String id, @PathVariable int index) {
        Review r = find(id);
        if (index < 0 || index >= r.feedbacks.size())
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Feedback introuvable");
        r.feedbacks.get(index).treated = true;
        return r;
    }

    @PostMapping("/{id}/decision")
    public Review decide(@PathVariable String id, @RequestBody Decision d) {
        Review r = find(id);
        check(r, "EN_COURS");
        if (d.dodSatisfied() && hasOpenFeedback(r.artifactId))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Feedback non traite (regle P5)");
        r.state = d.dodSatisfied() ? "APPROUVE" : "REJETE";
        kafka.send(Topics.DECIDED, r.artifactId, new ReviewDecided(r.artifactId, d.dodSatisfied()));
        return r;
    }

    private boolean hasOpenFeedback(String artifactId) {
        for (Review r : reviews.values()) {
            if (!r.artifactId.equals(artifactId)) continue;
            for (Feedback f : r.feedbacks) {
                if (!f.treated) return true;
            }
        }
        return false;
    }

    private Review find(String id) {
        Review r = reviews.get(id);
        if (r == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Review introuvable");
        return r;
    }

    private void check(Review r, String expected) {
        if (!r.state.equals(expected))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La review est " + r.state);
    }
}
