package tn.tp.dev.artifact_service;

/**
 * Les 6 etats possibles dans le cycle de vie d'un artefact :
 * BROUILLON -> SOUMIS -> EN_REVISION -> APPROUVE ou REJETE -> ARCHIVE
 */
public enum State {
    BROUILLON,   // Etat initial lors de la creation ou apres modification
    SOUMIS,      // Envoye pour revue (declenche une revue dans review-service)
    EN_REVISION, // Un reviewer a commence l'examen
    APPROUVE,    // DoD satisfaite : pret pour etre integre dans un livrable
    REJETE,      // DoD non satisfaite : peut etre modifie ou archive
    ARCHIVE      // Etat final, aucune modification possible
}
