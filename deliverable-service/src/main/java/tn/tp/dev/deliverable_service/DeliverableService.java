package tn.tp.dev.deliverable_service;

import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.tp.dev.contracts.grpc.ArtifactId;
import tn.tp.dev.contracts.grpc.ArtifactQueryGrpc;
import tn.tp.dev.contracts.grpc.ArtifactReply;

import java.util.List;

/**
 * Couche metier (@Service) de deliverable-service.
 * Verifie via gRPC que tous les artefacts selectionnes sont APPROUVE avant de creer un livrable.
 */
@Service
public class DeliverableService {
    private final DeliverableRepository repository;

    // Client gRPC synchrone vers artifact-service
    @GrpcClient("artifact")
    private ArtifactQueryGrpc.ArtifactQueryBlockingStub artifacts;

    public DeliverableService(DeliverableRepository repository) {
        this.repository = repository;
    }

    /**
     * Cree un livrable apres avoir verifie via gRPC que chaque artefact est bien dans l'etat APPROUVE.
     */
    @Transactional
    public Deliverable create(DeliverableController.Create r) {
        if (r.name() == null || r.name().isBlank() || r.artifactIds() == null || r.artifactIds().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nom et au moins un artefact obligatoires");
        }
        // Verifie l'etat de chaque artefact aupres de artifact-service via gRPC
        for (String artifactId : r.artifactIds()) {
            ArtifactReply a = artifacts.getArtifact(ArtifactId.newBuilder().setId(artifactId).build());
            if (!a.getState().equals("APPROUVE")) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Artefact non approuve : " + a.getName());
            }
        }
        return repository.save(new Deliverable(r.name(), r.artifactIds()));
    }

    /** Retourne tous les livrables en base. */
    @Transactional(readOnly = true)
    public List<Deliverable> all() {
        return repository.findAll();
    }

    /** Retourne un livrable par son ID ou leve une erreur 404. */
    @Transactional(readOnly = true)
    public Deliverable one(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Livrable introuvable"));
    }
}
