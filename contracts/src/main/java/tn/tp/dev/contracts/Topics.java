package tn.tp.dev.contracts;

/**
 * Classe utilitaire regroupant les noms des topics Kafka partages entre les microservices.
 */
public final class Topics {
    // Topic publie par artifact-service quand un artefact est soumis pour revue
    public static final String SUBMITTED = "artifact-submitted";
    // Topic publie par review-service quand une decision (APPROUVE/REJETE) est prise
    public static final String DECIDED = "review-decided";
    // Topic publie par client-service quand un client envoie une demande de modification ou validation
    public static final String CLIENT_REQUESTS = "client-requests";

    // Constructeur prive pour empecher l'instanciation de cette classe de constantes
    private Topics() {}
}
