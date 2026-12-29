package tn.tp.dev.artifact_service;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tn.tp.dev.contracts.*;

@Component
public class ArtifactListeners {
    private final ArtifactStore store;

    public ArtifactListeners(ArtifactStore store) { this.store = store; }

    @KafkaListener(topics = Topics.DECIDED)
    public void onDecision(ReviewDecided e) {
        State target = e.approved() ? State.APPROUVE : State.REJETE;
        store.move(e.artifactId(), target, State.EN_REVISION);
    }

    @KafkaListener(topics = Topics.CLIENT_REQUESTS)
    public void onClientRequest(ClientRequest e) {
        store.get(e.artifactId()).requests.add(e.kind() + " : " + e.message());
    }
}
