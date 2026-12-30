package tn.tp.dev.client_service;

import jakarta.persistence.*;

/**
 * Entite JPA representant un commentaire laisse par le client dans PostgreSQL (client_db).
 */
@Entity
@Table(name = "comments") // Nom de la table en base de donnees
public class Comment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // ID auto-incremente par PostgreSQL (1, 2, 3...)
    public Long id;

    public String artifactId; // Identifiant de l'artefact commente

    @Column(columnDefinition = "TEXT")
    public String message;    // Contenu du commentaire

    // Constructeur vide obligatoire pour JPA
    public Comment() {}

    public Comment(String artifactId, String message) {
        this.artifactId = artifactId;
        this.message = message;
    }
}
