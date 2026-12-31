package tn.tp.dev.client_service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.springframework.kafka.core.KafkaTemplate;
import tn.tp.dev.contracts.*;
import tn.tp.dev.contracts.grpc.*;
import java.util.*;
import java.util.concurrent.*;

@RestController
@RequestMapping("/client/artifacts/{id}")
public class ClientController {
    public record Message(String message) {}
    public record VersionView(int number, String content, String creator) {}
    public record ArtifactView(String id, String name, String type, String state, List<VersionView> versions) {}

    private final Map<String, List<String>> comments = new ConcurrentHashMap<>();
    private final KafkaTemplate<String, Object> kafka;

    @GrpcClient("artifact")
    private ArtifactQueryGrpc.ArtifactQueryBlockingStub artifacts;

    public ClientController(KafkaTemplate<String, Object> kafka) { this.kafka = kafka; }

    @GetMapping
    public ArtifactView view(@PathVariable String id) {
        ArtifactReply a = fetch(id);
        List<VersionView> versions = new ArrayList<>();
        for (VersionInfo v : a.getVersionsList()) {
            versions.add(new VersionView(v.getNumber(), v.getContent(), v.getCreator()));
        }
        return new ArtifactView(a.getId(), a.getName(), a.getType(), a.getState(), versions);
    }

    @PostMapping("/comments")
    public List<String> comment(@PathVariable String id, @RequestBody Message m) {
        fetch(id);
        List<String> list = comments.computeIfAbsent(id, k -> new CopyOnWriteArrayList<>());
        list.add(m.message());
        return list;
    }

    @GetMapping("/comments")
    public List<String> comments(@PathVariable String id) {
        return comments.getOrDefault(id, List.of());
    }

    @PostMapping("/modification-requests")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void askModification(@PathVariable String id, @RequestBody Message m) {
        send(id, "MODIFICATION", m.message());
    }

    @PostMapping("/validation-requests")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void askValidation(@PathVariable String id, @RequestBody Message m) {
        send(id, "VALIDATION", m.message());
    }

    private void send(String id, String kind, String message) {
        String state = fetch(id).getState();
        boolean refused = kind.equals("VALIDATION")
                ? !state.equals("BROUILLON")
                : state.equals("ARCHIVE");
        if (refused)
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "Demande impossible depuis l'etat " + state);
        kafka.send(Topics.CLIENT_REQUESTS, id, new ClientRequest(id, kind, message));
    }

    private ArtifactReply fetch(String id) {
        return artifacts.getArtifact(ArtifactId.newBuilder().setId(id).build());
    }
}
