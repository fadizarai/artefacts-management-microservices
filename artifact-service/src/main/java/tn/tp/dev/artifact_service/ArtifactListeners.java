package tn.tp.dev.artifact_service;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tn.tp.dev.contracts.*;

/**
 * Consommateur Kafka de artifact-service.
 * Ecoute les evenements provenant de review-service et client-service.
 */
@Component
public class ArtifactListeners {
    private final ArtifactService service;

    public ArtifactListeners(ArtifactService service) {
        this.service = service;
    }

    /** Recoit la decision du reviewer ("review-decided") et met a jour l'etat de l'artefact. */
    @KafkaListener(topics = Topics.DECIDED)
    public void onDecision(ReviewDecided e) {
        service.applyDecision(e);
    }

    /** Recoit une demande du client ("client-requests") et l'ajoute a la liste des demandes. */
    @KafkaListener(topics = Topics.CLIENT_REQUESTS)
    public void onClientRequest(ClientRequest e) {
        service.addClientRequest(e);
    }
}
