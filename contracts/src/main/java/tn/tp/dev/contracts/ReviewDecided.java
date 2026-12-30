package tn.tp.dev.contracts;

/**
 * Evenement Kafka envoye par review-service vers artifact-service
 * lorsqu'un reviewer approuve ou rejette un artefact.
 */
public record ReviewDecided(
        String artifactId, // Identifiant de l'artefact concerne par la revue
        boolean approved   // true = APPROUVE (DoD satisfaite), false = REJETE
) {}
