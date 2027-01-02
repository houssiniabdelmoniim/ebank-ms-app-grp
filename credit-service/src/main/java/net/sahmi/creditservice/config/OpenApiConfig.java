package net.sahmi.creditservice.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "credit-service",
        version = "1.0",
        description = "Demandes de crédit et liaison Telegram des clients E-Bank"))
public class OpenApiConfig {
}
