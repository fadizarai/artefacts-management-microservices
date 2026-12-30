package tn.tp.dev.contracts;

/**
 * Evenement Kafka envoye par artifact-service vers review-service
 * lorsqu'un artefact passe a l'etat SOUMIS.
 */
public record ArtifactSubmitted(
        String artifactId, // Identifiant unique de l'artefact soumis
        int version        // Numero de la derniere version soumise
) {}
