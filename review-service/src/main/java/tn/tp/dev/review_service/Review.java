package tn.tp.dev.review_service;

import jakarta.persistence.*;
import java.util.*;

/**
 * Entite JPA representant une revue d'artefact dans la base PostgreSQL (review_db).
 */
@Entity
@Table(name = "reviews") // Nom de la table principale
public class Review {

    /**
     * Classe imbriquee (@Embeddable) representant un feedback laisse par le reviewer.
     * Stockee dans la table secondaire "review_feedbacks".
     */
    @Embeddable
    public static class Feedback {
        @Column(columnDefinition = "TEXT")
        public String message; // Texte du feedback
        public boolean treated; // false = a traiter par le proprietaire, true = traite

        // Constructeur vide obligatoire pour JPA
        public Feedback() {}

        public Feedback(String message) {
            this.message = message;
            this.treated = false; // Par defaut, un nouveau feedback n'est pas encore traite
        }
    }

    @Id // Cle primaire UUID
    public String id = UUID.randomUUID().toString();
    public String artifactId; // ID de l'artefact associe (stocke dans artifact-service)
    public int version;       // Numero de la version examinee
    public String state = "EN_ATTENTE"; // Etat de la revue : EN_ATTENTE, EN_COURS, APPROUVE, REJETE

    // Liste ordonnee des feedbacks de cette revue
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "review_feedbacks", joinColumns = @JoinColumn(name = "review_id"))
    @OrderColumn(name = "feedback_index")
    public List<Feedback> feedbacks = new ArrayList<>();

    public Review() {}
}
