package net.sahmi.creditservice.security;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        // Sans cette ligne, une erreur interne serait renvoyée comme un 401
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/actuator/health", "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/credits").hasRole("CLIENT")
                        .requestMatchers(HttpMethod.GET, "/credits/me").hasRole("CLIENT")
                        .requestMatchers(HttpMethod.GET, "/credits").hasRole("CONSEILLER")
                        .requestMatchers(HttpMethod.GET, "/credits/*").hasAnyRole("CLIENT", "CONSEILLER")
                        .requestMatchers(HttpMethod.PUT, "/credits/*/decision").hasRole("CONSEILLER")
                        .requestMatchers(HttpMethod.POST, "/telegram/code").hasRole("CLIENT")
                        .requestMatchers(HttpMethod.POST, "/telegram/link").hasRole("SERVICE")
                        .requestMatchers("/mcp/**").hasRole("SERVICE")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter())))
                .build();
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(new KeycloakRolesConverter());
        return converter;
    }

}
