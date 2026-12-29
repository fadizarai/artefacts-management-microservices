package tn.tp.dev.deliverable_service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import net.devh.boot.grpc.client.inject.GrpcClient;
import tn.tp.dev.contracts.grpc.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/deliverables")
public class DeliverableController {
    public record Create(String name, List<String> artifactIds) {}
    public record Deliverable(String id, String name, List<String> artifactIds) {}

    private final Map<String, Deliverable> data = new ConcurrentHashMap<>();

    @GrpcClient("artifact")
    private ArtifactQueryGrpc.ArtifactQueryBlockingStub artifacts;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Deliverable create(@RequestBody Create r) {
        if (r.name() == null || r.name().isBlank() || r.artifactIds() == null || r.artifactIds().isEmpty())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nom et au moins un artefact obligatoires");
        for (String artifactId : r.artifactIds()) {
            ArtifactReply a = artifacts.getArtifact(ArtifactId.newBuilder().setId(artifactId).build());
            if (!a.getState().equals("APPROUVE"))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Artefact non approuve : " + a.getName());
        }
        Deliverable d = new Deliverable(UUID.randomUUID().toString(), r.name(), r.artifactIds());
        data.put(d.id(), d);
        return d;
    }

    @GetMapping
    public Collection<Deliverable> all() { return data.values(); }

    @GetMapping("/{id}")
    public Deliverable one(@PathVariable String id) {
        Deliverable d = data.get(id);
        if (d == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Livrable introuvable");
        return d;
    }
}
