# Gestion des artefacts - microservices

Java 21, Spring Boot 3.4, Spring Cloud (Eureka, Gateway, LoadBalancer), Spring Data JPA, PostgreSQL 16, REST, gRPC, Apache Kafka, Nginx, Docker.

## Architecture

- **Microservices** : 4 services métier (`artifact`, `review`, `client`, `deliverable`) + `discovery-service` (Eureka) + `gateway-service` (API Gateway avec load balancing `lb://`).
- **Architecture en couches** dans chaque microservice : `Controller` (REST) → `@Service` (logique métier & `@Transactional`) → `Repository` (Spring Data JPA) → `Entity`.
- **Database per Service** : un conteneur PostgreSQL (`postgres:16-alpine`) hébergeant 4 bases de données logiques indépendantes (`artifact_db`, `review_db`, `client_db`, `deliverable_db`, créées par `init-db.sql`).

Navigateur -> frontend (nginx :3000) -> gateway (:8080, lb://) -> services (REST, trouvés via Eureka)

| Service | Port | Base de données | Rôle |
|---|---|---|---|
| discovery-service | 8761 | - | annuaire Eureka |
| gateway-service | 8080 | - | point d'entrée `/api/**` + Load Balancing |
| artifact-service | 8081, gRPC 9091 | `artifact_db` | artefacts, versions et demandes |
| review-service | 8082 | `review_db` | revues et feedbacks |
| client-service | 8083 | `client_db` | consultation, commentaires et demandes client |
| deliverable-service | 8084 | `deliverable_db` | livrables |

- **gRPC** : `review`, `client` et `deliverable` appellent `artifact-service` (`contracts/src/main/proto/artifact.proto`).
- **Kafka** : `artifact-submitted` (artifact -> review), `review-decided` (review -> artifact), `client-requests` (client -> artifact).

### Diagramme des communications
```mermaid
flowchart LR
    Nav["Navigateur"] -->|"HTTP :3000"| Nginx["Frontend (Nginx :3000)"]
    Nginx -->|"REST /api/** :8080"| GW["gateway-service (:8080)"]
    GW -.->|"Découverte & lb://"| Eureka["discovery-service (Eureka :8761)"]

    GW -->|"REST"| Art["artifact-service (:8081 / gRPC :9091)"]
    GW -->|"REST"| Rev["review-service (:8082)"]
    GW -->|"REST"| Cli["client-service (:8083)"]
    GW -->|"REST"| Del["deliverable-service (:8084)"]

    Art -->|"JPA"| DB1[("artifact_db")]
    Rev -->|"JPA"| DB2[("review_db")]
    Cli -->|"JPA"| DB3[("client_db")]
    Del -->|"JPA"| DB4[("deliverable_db")]

    Rev -->|"gRPC: StartReview"| Art
    Cli -->|"gRPC: GetArtifact"| Art
    Del -->|"gRPC: GetArtifact"| Art

    Art -->|"Kafka: artifact-submitted"| K["Apache Kafka (:9092)"]
    K -->|"artifact-submitted"| Rev
    Rev -->|"Kafka: review-decided"| K
    K -->|"review-decided"| Art
    Cli -->|"Kafka: client-requests"| K
    K -->|"client-requests"| Art
```

## Lancer avec Docker
Prérequis : Docker Desktop démarré.

```bash
docker compose up -d --build
powershell -ExecutionPolicy Bypass -File test.ps1
```

- Interfaces (`http://localhost:3000`) : `proprietaire.html`, `reviewer.html`, `client.html` (sans authentification).
- Eureka : `http://localhost:8761`
- PostgreSQL : `localhost:5432` (utilisateur `postgres`, mot de passe `postgrespassword`).

Le premier build télécharge les dépendances. Arrêt : `docker compose down` (les données PostgreSQL sont conservées dans le volume `postgres_data`).

## Lancer dans IntelliJ
1. `docker compose up -d kafka postgres`
2. Maven `clean install` à la racine, puis Reload.
3. Démarrer : Discovery, Artifact, Review, Client, Deliverable, Gateway.
4. `test.ps1` fonctionne (port 8080). Le frontend nginx est prévu pour Docker.

## Dépannage
- Erreur 503 au démarrage : attendre l'enregistrement Eureka (environ 1 minute).
- Logs : `docker compose logs -f artifact-service`
