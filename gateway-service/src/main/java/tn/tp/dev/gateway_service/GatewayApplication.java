package tn.tp.dev.gateway_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entree de l'API Gateway (Spring Cloud Gateway).
 * Toutes les requetes REST du frontend (/api/**) arrivent ici (port 8080)
 * puis sont redirigees vers le bon microservice via Eureka.
 */
@SpringBootApplication
public class GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
