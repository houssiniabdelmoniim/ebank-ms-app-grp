package dev.anwarelouardini.ebankservice.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;
import java.util.Optional;

// Relie le sub Keycloak d'un utilisateur à l'id du client dans la banque
@ConfigurationProperties("ebank")
public record CustomerDirectory(Map<String, Long> customers) {

    public CustomerDirectory {
        customers = customers == null ? Map.of() : Map.copyOf(customers);
    }

    public Optional<Long> customerIdOf(String subject) {
        return Optional.ofNullable(customers.get(subject));
    }

}
