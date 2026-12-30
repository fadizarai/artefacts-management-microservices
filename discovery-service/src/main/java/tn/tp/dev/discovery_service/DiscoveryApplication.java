package tn.tp.dev.discovery_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Point d'entree du serveur de decouverte Eureka (annuaire des microservices).
 * Tous les autres services s'enregistrent ici pour etre trouves par la Gateway.
 */
@SpringBootApplication
@EnableEurekaServer // Active le serveur Eureka sur le port 8761
public class DiscoveryApplication {
    public static void main(String[] args) {
        SpringApplication.run(DiscoveryApplication.class, args);
    }
}
