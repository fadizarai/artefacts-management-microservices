package tn.tp.dev.deliverable_service;

import jakarta.persistence.*;
import java.util.*;

/**
 * Entite JPA representant un livrable stocke dans PostgreSQL (deliverable_db).
 * Un livrable regroupe un ou plusieurs artefacts approuves.
 */
@Entity
@Table(name = "deliverables")
public class Deliverable {
    @Id // Cle primaire UUID
    public String id = UUID.randomUUID().toString();
    public String name; // Nom du livrable

    // Liste des IDs d'artefacts inclus dans ce livrable, stockee dans "deliverable_artifacts"
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "deliverable_artifacts", joinColumns = @JoinColumn(name = "deliverable_id"))
    @Column(name = "artifact_id")
    public List<String> artifactIds = new ArrayList<>();

    // Constructeur vide obligatoire pour JPA
    public Deliverable() {}

    public Deliverable(String name, List<String> artifactIds) {
        this.name = name;
        this.artifactIds = new ArrayList<>(artifactIds);
    }
}
