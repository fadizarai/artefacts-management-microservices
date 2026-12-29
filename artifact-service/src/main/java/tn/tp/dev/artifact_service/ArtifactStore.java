package tn.tp.dev.artifact_service;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Component;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class ArtifactStore {
    private final Map<String, Artifact> data = new ConcurrentHashMap<>();

    public void save(Artifact a) { data.put(a.id, a); }

    public Collection<Artifact> all() { return data.values(); }

    public Artifact get(String id) {
        Artifact a = data.get(id);
        if (a == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Artefact introuvable");
        return a;
    }

    /** Change l'etat seulement si l'etat actuel est autorise. */
    public synchronized Artifact move(String id, State target, State... allowed) {
        Artifact a = get(id);
        if (!List.of(allowed).contains(a.state))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Action impossible depuis l'etat " + a.state);
        a.state = target;
        return a;
    }
}
