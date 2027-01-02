package net.sahmi.creditservice.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "credit-service",
        version = "1.0",
        description = "Demandes de crédit et liaison Telegram des clients E-Bank"),
        security = @SecurityRequirement(name = "keycloak"))
// Ajoute le bouton « Authorize » : on y colle un token Keycloak pour essayer l'API
@SecurityScheme(name = "keycloak", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
