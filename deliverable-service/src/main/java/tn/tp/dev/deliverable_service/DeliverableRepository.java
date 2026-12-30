package tn.tp.dev.deliverable_service;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Interface Spring Data JPA pour la table "deliverables".
 */
public interface DeliverableRepository extends JpaRepository<Deliverable, String> {
}
