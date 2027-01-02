package org.example.relevesservice.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;
import java.util.Optional;

/**
 * Fait le lien entre le sub Keycloak et le customerId des comptes.
 * Si le token contient un jour le customerId, seule cette classe est à remplacer.
 */
@ConfigurationProperties("releves")
public record CustomerDirectory(Map<String, Long> customers) {

    public CustomerDirectory {
        customers = customers == null ? Map.of() : Map.copyOf(customers);
    }

    public Optional<Long> customerIdOf(String subject) {
        return Optional.ofNullable(customers.get(subject));
    }
}
