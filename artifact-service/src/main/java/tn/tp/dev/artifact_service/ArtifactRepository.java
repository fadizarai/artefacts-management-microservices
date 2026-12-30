package tn.tp.dev.artifact_service;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Interface Spring Data JPA pour acceder a la table "artifacts" dans PostgreSQL.
 * Spring genere automatiquement save(), findById(), findAll(), delete(), etc.
 */
public interface ArtifactRepository extends JpaRepository<Artifact, String> {
}
