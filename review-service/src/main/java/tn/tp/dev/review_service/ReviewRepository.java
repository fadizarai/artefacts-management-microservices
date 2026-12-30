package tn.tp.dev.review_service;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/**
 * Interface Spring Data JPA pour la table "reviews".
 */
public interface ReviewRepository extends JpaRepository<Review, String> {
    // Requete derivee automatiquement par Spring Data : SELECT * FROM reviews WHERE artifact_id = ?
    List<Review> findByArtifactId(String artifactId);
}
