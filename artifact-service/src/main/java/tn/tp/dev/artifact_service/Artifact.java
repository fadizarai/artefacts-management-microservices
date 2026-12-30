package tn.tp.dev.artifact_service;

import jakarta.persistence.*;
import java.util.*;

/**
 * Entite JPA representant un artefact stocke dans la base PostgreSQL (artifact_db).
 */
@Entity
@Table(name = "artifacts") // Nom de la table principale en base de donnees
public class Artifact {

    /**
     * Classe imbriquee (@Embeddable) representant une version d'un artefact.
     * Stockee dans la table secondaire "artifact_versions".
     */
    @Embeddable
    public static class Version {
        public int number;    // Numero de version (1, 2, 3...)
        @Column(columnDefinition = "TEXT") // TEXT permet de stocker de longs contenus sans limite de 255 caracteres
        public String content; // Contenu de cette version
        public String creator; // Nom de l'auteur de cette version

        // Constructeur vide obligatoire pour JPA/Hibernate
        public Version() {}

        public Version(int number, String content, String creator) {
            this.number = number;
            this.content = content;
            this.creator = creator;
        }
    }

    @Id // Cle primaire : UUID genere automatiquement en Java
    public String id = UUID.randomUUID().toString();
    public String name;        // Nom de l'artefact
    public String type;        // Type : document, diagramme, prototype ou composant
    @Column(columnDefinition = "TEXT")
    public String description; // Description libre
    public String createdAt = java.time.LocalDate.now().toString(); // Date de creation (YYYY-MM-DD)
    public String owner;       // Nom du proprietaire

    // Map cle/valeur (ex: {"format": "PDF"}) stockee dans la table "artifact_characteristics"
    @ElementCollection(fetch = FetchType.EAGER) // EAGER charge la map immediatement avec l'artefact
    @CollectionTable(name = "artifact_characteristics", joinColumns = @JoinColumn(name = "artifact_id"))
    @MapKeyColumn(name = "char_key")
    @Column(name = "char_value")
    public Map<String, String> characteristics = new HashMap<>();

    // Etat actuel de l'artefact, enregistre en texte ("BROUILLON", etc.) dans la colonne state
    @Enumerated(EnumType.STRING)
    public State state = State.BROUILLON;

    // Liste ordonnee des versions de l'artefact, stockee dans "artifact_versions"
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "artifact_versions", joinColumns = @JoinColumn(name = "artifact_id"))
    @OrderColumn(name = "version_index") // Conserve l'ordre d'ajout des versions
    public List<Version> versions = new ArrayList<>();

    // Liste des demandes envoyees par le client via Kafka, stockee dans "artifact_requests"
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "artifact_requests", joinColumns = @JoinColumn(name = "artifact_id"))
    @OrderColumn(name = "request_index")
    @Column(name = "message", columnDefinition = "TEXT")
    public List<String> requests = new ArrayList<>();

    // Constructeur vide obligatoire pour JPA
    public Artifact() {}
}
