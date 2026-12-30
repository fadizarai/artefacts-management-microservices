package tn.tp.dev.contracts;

/**
 * Evenement Kafka envoye par client-service vers artifact-service
 * lorsqu'un client envoie une demande de modification ou de validation.
 */
public record ClientRequest(
        String artifactId, // Identifiant de l'artefact concerne
        String kind,       // Type de demande ("MODIFICATION" ou "VALIDATION")
        String message     // Texte de la demande ecrite par le client
) {}
