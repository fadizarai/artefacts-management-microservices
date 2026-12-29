package tn.tp.dev.artifact_service;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import org.springframework.web.server.ResponseStatusException;
import tn.tp.dev.contracts.grpc.*;
import java.util.function.Supplier;

@GrpcService
public class ArtifactGrpcService extends ArtifactQueryGrpc.ArtifactQueryImplBase {
    private final ArtifactStore store;

    public ArtifactGrpcService(ArtifactStore store) { this.store = store; }

    @Override
    public void getArtifact(ArtifactId req, StreamObserver<ArtifactReply> out) {
        reply(() -> store.get(req.getId()), out);
    }

    @Override
    public void startReview(ArtifactId req, StreamObserver<ArtifactReply> out) {
        reply(() -> store.move(req.getId(), State.EN_REVISION, State.SOUMIS), out);
    }

    private void reply(Supplier<Artifact> action, StreamObserver<ArtifactReply> out) {
        try {
            Artifact a = action.get();
            ArtifactReply.Builder b = ArtifactReply.newBuilder()
                    .setId(a.id).setName("" + a.name).setType("" + a.type).setState(a.state.name());
            for (Artifact.Version v : a.versions) {
                b.addVersions(VersionInfo.newBuilder().setNumber(v.number())
                        .setContent("" + v.content()).setCreator("" + v.creator()));
            }
            out.onNext(b.build());
            out.onCompleted();
        } catch (ResponseStatusException e) {
            Status s = e.getStatusCode().value() == 404 ? Status.NOT_FOUND : Status.FAILED_PRECONDITION;
            out.onError(s.withDescription(e.getReason()).asRuntimeException());
        }
    }
}
