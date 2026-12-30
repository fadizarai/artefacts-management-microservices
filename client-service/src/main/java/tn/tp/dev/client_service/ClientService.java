package tn.tp.dev.client_service;

import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.tp.dev.contracts.ClientRequest;
import tn.tp.dev.contracts.Topics;
import tn.tp.dev.contracts.grpc.ArtifactId;
import tn.tp.dev.contracts.grpc.ArtifactQueryGrpc;
import tn.tp.dev.contracts.grpc.ArtifactReply;
import tn.tp.dev.contracts.grpc.VersionInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Couche metier (@Service) de client-service.
 * Gere la consultation d'artefacts (via gRPC), les commentaires (via PostgreSQL)
 * et l'envoi de demandes client (via Kafka).
 */
@Service
public class ClientService {
    private final CommentRepository commentRepository;
    private final KafkaTemplate<String, Object> kafka;

    // Client gRPC synchrone vers artifact-service
    @GrpcClient("artifact")
    private ArtifactQueryGrpc.ArtifactQueryBlockingStub artifacts;

    public ClientService(CommentRepository commentRepository, KafkaTemplate<String, Object> kafka) {
        this.commentRepository = commentRepository;
        this.kafka = kafka;
    }

    /**
     * Consulte un artefact via gRPC et le transforme en ArtifactView pour le client.
     */
    public ClientController.ArtifactView view(String id) {
        ArtifactReply a = fetch(id);
        List<ClientController.VersionView> versions = new ArrayList<>();
        for (VersionInfo v : a.getVersionsList()) {
            versions.add(new ClientController.VersionView(v.getNumber(), v.getContent(), v.getCreator()));
        }
        return new ClientController.ArtifactView(a.getId(), a.getName(), a.getType(), a.getState(), versions);
    }

    /**
     * Verifie que l'artefact existe (via gRPC), enregistre le commentaire en base
     * puis retourne la liste complete des commentaires de cet artefact.
     */
    @Transactional
    public List<String> addComment(String id, String message) {
        fetch(id);
        commentRepository.save(new Comment(id, message));
        return getComments(id);
    }

    /** Retourne tous les commentaires d'un artefact (sous forme de liste de textes). */
    @Transactional(readOnly = true)
    public List<String> getComments(String id) {
        return commentRepository.findByArtifactIdOrderByIdAsc(id)
                .stream()
                .map(c -> c.message)
                .toList();
    }

    /**
     * Verifie l'etat actuel de l'artefact (via gRPC), puis envoie la demande sur Kafka ("client-requests") :
     * - VALIDATION : autorisee uniquement si l'artefact est en BROUILLON
     * - MODIFICATION : autorisee dans tous les etats sauf ARCHIVE
     */
    public void sendRequest(String id, String kind, String message) {
        String state = fetch(id).getState();
        boolean refused = kind.equals("VALIDATION")
                ? !state.equals("BROUILLON")
                : state.equals("ARCHIVE");
        if (refused) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Demande impossible depuis l'etat " + state);
        }
        // Publie la demande sur Kafka pour qu'artifact-service l'ajoute a l'artefact
        kafka.send(Topics.CLIENT_REQUESTS, id, new ClientRequest(id, kind, message));
    }

    /** Appelle artifact-service en gRPC pour recuperer les infos de l'artefact. */
    private ArtifactReply fetch(String id) {
        return artifacts.getArtifact(ArtifactId.newBuilder().setId(id).build());
    }
}
