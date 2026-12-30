package tn.tp.dev.client_service;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/**
 * Interface Spring Data JPA pour acceder aux commentaires dans "client_db".
 */
public interface CommentRepository extends JpaRepository<Comment, Long> {
    // Recupere les commentaires d'un artefact tries par ordre d'ajout (id croissant)
    List<Comment> findByArtifactIdOrderByIdAsc(String artifactId);
}
