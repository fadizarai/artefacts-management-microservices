# Gestion des artefacts - microservices

Java 21, Spring Boot 3.4, Spring Cloud (Eureka, Gateway), REST, gRPC, Kafka, Docker.

## Architecture
Navigateur -> frontend (nginx :3000) -> gateway (:8080) -> services (REST, trouves via Eureka)

| Service | Port | Role |
|---|---|---|
| discovery-service | 8761 | annuaire Eureka |
| gateway-service | 8080 | point d'entree /api/** |
| artifact-service | 8081, gRPC 9091 | artefacts et versions |
| review-service | 8082 | revues et feedbacks |
| client-service | 8083 | consultation et demandes client |
| deliverable-service | 8084 | livrables |

- **gRPC** : review, client et deliverable appellent artifact-service (`contracts/src/main/proto/artifact.proto`).
- **Kafka** : `artifact-submitted` (artifact -> review), `review-decided` (review -> artifact), `client-requests` (client -> artifact).

## Lancer avec Docker
Prerequis : Docker Desktop demarre.

    docker compose up -d --build
    powershell -ExecutionPolicy Bypass -File test.ps1

Interfaces (http://localhost:3000) : `proprietaire.html`, `reviewer.html`, `client.html` (sans authentification).
 Eureka : http://localhost:8761
Le premier build telecharge les dependances. Arret : `docker compose down`.

## Lancer dans IntelliJ
1. `docker compose up -d kafka`
2. Maven `clean install` a la racine, puis Reload.
3. Demarrer : Discovery, Artifact, Review, Client, Deliverable, Gateway.
4. `test.ps1` fonctionne (port 8080). Le frontend nginx est prevu pour Docker.

## Depannage
- Erreur 503 au demarrage : attendre l'enregistrement Eureka (environ 1 minute).
- Logs : `docker compose logs -f artifact-service`

Les donnees sont en memoire (perdues au redemarrage).
