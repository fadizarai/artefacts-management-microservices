package tn.tp.dev.artifact_service;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import org.springframework.web.server.ResponseStatusException;
import tn.tp.dev.contracts.grpc.*;
import java.util.function.Supplier;

/**
 * Serveur gRPC de artifact-service (port 9091).
 * Implemente le contrat defini dans contracts/src/main/proto/artifact.proto.
 */
@GrpcService
public class ArtifactGrpcService extends ArtifactQueryGrpc.ArtifactQueryImplBase {
    private final ArtifactService service;

    public ArtifactGrpcService(ArtifactService service) {
        this.service = service;
    }

    /** Appele par client-service et deliverable-service pour lire un artefact. */
    @Override
    public void getArtifact(ArtifactId req, StreamObserver<ArtifactReply> out) {
        reply(() -> service.get(req.getId()), out);
    }

    /** Appele par review-service pour passer l'artefact a EN_REVISION. */
    @Override
    public void startReview(ArtifactId req, StreamObserver<ArtifactReply> out) {
        reply(() -> service.startReview(req.getId()), out);
    }

    /**
     * Methode utilitaire qui execute l'action metier, convertit l'entite Artifact en message Protobuf
     * et transforme les exceptions HTTP (404/409) en codes d'erreur gRPC.
     */
    private void reply(Supplier<Artifact> action, StreamObserver<ArtifactReply> out) {
        try {
            Artifact a = action.get();
            // Construit la reponse Protobuf avec les champs principaux
            ArtifactReply.Builder b = ArtifactReply.newBuilder()
                    .setId(a.id).setName("" + a.name).setType("" + a.type).setState(a.state.name());
            // Ajoute chaque version dans la reponse gRPC
            for (Artifact.Version v : a.versions) {
                b.addVersions(VersionInfo.newBuilder().setNumber(v.number)
                        .setContent("" + v.content).setCreator("" + v.creator));
            }
            out.onNext(b.build()); // Envoie la reponse au client gRPC
            out.onCompleted();     // Termine l'appel gRPC
        } catch (ResponseStatusException e) {
            // Traduit 404 -> NOT_FOUND et 409 -> FAILED_PRECONDITION pour le client gRPC
            Status s = e.getStatusCode().value() == 404 ? Status.NOT_FOUND : Status.FAILED_PRECONDITION;
            out.onError(s.withDescription(e.getReason()).asRuntimeException());
        }
    }
}
