package com.architecture;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Point d'entrée de l'application de location de véhicules.
 * <p>
 * Placée dans le package racine {@code com.architecture}, elle scanne tous les adapters
 * (controllers REST, providers MongoDB, listener, writer, scheduler) ainsi que les repositories
 * et documents Spring Data. Les services du domaine ne portent aucune annotation : ils sont
 * déclarés explicitement dans {@link com.architecture.application.config.DomainConfiguration}.
 */
@SpringBootApplication
public class LocationApplication {

    public static void main(String[] args) {
        SpringApplication.run(LocationApplication.class, args);
    }
}
