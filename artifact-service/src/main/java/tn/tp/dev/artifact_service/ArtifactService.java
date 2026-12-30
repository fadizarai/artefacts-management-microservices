package tn.tp.dev.artifact_service;

import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.tp.dev.contracts.ArtifactSubmitted;
import tn.tp.dev.contracts.ClientRequest;
import tn.tp.dev.contracts.ReviewDecided;
import tn.tp.dev.contracts.Topics;

import java.util.HashMap;
import java.util.List;

/**
 * Couche metier (@Service) de artifact-service.
 * Contient toutes les regles de gestion, les transactions BDD et l'envoi d'evenements Kafka.
 */
@Service
public class ArtifactService {
    private final ArtifactRepository repository;   // Acces a PostgreSQL
    private final KafkaTemplate<String, Object> kafka; // Client Kafka pour publier des evenements

    public ArtifactService(ArtifactRepository repository, KafkaTemplate<String, Object> kafka) {
        this.repository = repository;
        this.kafka = kafka;
    }

    /**
     * Cree un nouvel artefact en etat BROUILLON avec sa version 1.
     */
    @Transactional // Execute toute la methode dans une transaction PostgreSQL
    public Artifact create(ArtifactController.Create r) {
        // Verifie que les champs obligatoires sont presents et que le type est valide
        if (blank(r.name()) || blank(r.owner()) || blank(r.content()) || blank(r.type())
                || !List.of("document", "diagramme", "prototype", "composant").contains(r.type().toLowerCase())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Nom, type valide, proprietaire et contenu sont obligatoires");
        }
        // Construit l'entite Artifact et ajoute la premiere version
        Artifact a = new Artifact();
        a.name = r.name();
        a.type = r.type();
        a.description = r.description();
        a.owner = r.owner();
        a.characteristics = r.characteristics() != null ? new HashMap<>(r.characteristics()) : new HashMap<>();
        a.versions.add(new Artifact.Version(1, r.content(), r.owner()));
        return repository.save(a); // Sauvegarde en base et retourne l'entite
    }

    /** Retourne tous les artefacts en base. */
    @Transactional(readOnly = true)
    public List<Artifact> all() {
        return repository.findAll();
    }

    /** Retourne un artefact par son ID, ou leve une erreur 404 s'il n'existe pas. */
    @Transactional(readOnly = true)
    public Artifact get(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Artefact introuvable"));
    }

    /**
     * Modifie un artefact existant (cree une nouvelle version et le repasse en BROUILLON).
     * Possible depuis tous les etats sauf ARCHIVE.
     */
    @Transactional
    public Artifact revise(String id, ArtifactController.Revise r) {
        if (blank(r.content())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Contenu obligatoire");
        }
        // Transition vers BROUILLON autorisee depuis ces 5 etats
        Artifact a = move(id, State.BROUILLON, State.BROUILLON, State.REJETE, State.SOUMIS, State.EN_REVISION, State.APPROUVE);
        // Si le createur n'est pas precise, on utilise le proprietaire d'origine
        String creator = blank(r.creator()) ? a.owner : r.creator();
        a.versions.add(new Artifact.Version(a.versions.size() + 1, r.content(), creator));
        return repository.save(a);
    }

    /**
     * Soumet un artefact pour revue (BROUILLON -> SOUMIS) et notifie review-service via Kafka.
     */
    @Transactional
    public Artifact submit(String id) {
        Artifact a = move(id, State.SOUMIS, State.BROUILLON);
        Artifact saved = repository.save(a);
        // Publie l'evenement sur le topic "artifact-submitted"
        kafka.send(Topics.SUBMITTED, id, new ArtifactSubmitted(id, saved.versions.size()));
        return saved;
    }

    /**
     * Appele via gRPC par review-service quand le reviewer demarre l'examen (SOUMIS -> EN_REVISION).
     */
    @Transactional
    public Artifact startReview(String id) {
        Artifact a = move(id, State.EN_REVISION, State.SOUMIS);
        return repository.save(a);
    }

    /**
     * Archive un artefact (possible uniquement s'il est APPROUVE ou REJETE).
     */
    @Transactional
    public Artifact archive(String id) {
        Artifact a = move(id, State.ARCHIVE, State.APPROUVE, State.REJETE);
        return repository.save(a);
    }

    /**
     * Appele par le listener Kafka "review-decided" : passe l'artefact a APPROUVE ou REJETE.
     */
    @Transactional
    public void applyDecision(ReviewDecided e) {
        State target = e.approved() ? State.APPROUVE : State.REJETE;
        Artifact a = move(e.artifactId(), target, State.EN_REVISION);
        repository.save(a);
    }

    /**
     * Appele par le listener Kafka "client-requests" : ajoute la demande client a l'artefact.
     */
    @Transactional
    public void addClientRequest(ClientRequest e) {
        Artifact a = get(e.artifactId());
        a.requests.add(e.kind() + " : " + e.message());
        repository.save(a);
    }

    /**
     * Verifie que l'etat actuel de l'artefact fait partie des etats autorises,
     * puis change son etat vers "target". Sinon leve une erreur 409 CONFLICT.
     */
    private Artifact move(String id, State target, State... allowed) {
        Artifact a = get(id);
        if (!List.of(allowed).contains(a.state)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Action impossible depuis l'etat " + a.state);
        }
        a.state = target;
        return a;
    }

    // Verifie si une chaine est nulle ou composee uniquement d'espaces
    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }
}
