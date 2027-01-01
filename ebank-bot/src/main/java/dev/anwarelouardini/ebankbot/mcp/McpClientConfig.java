package dev.anwarelouardini.ebankbot.mcp;

import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

@Configuration
public class McpClientConfig {
    private static final String CLIENT_ID = "ebank-bot";

    // Les appels MCP n'ont pas de requête web associée, d'où ce gestionnaire plutôt que celui par défaut
    @Bean
    OAuth2AuthorizedClientManager mcpAuthorizedClientManager(ClientRegistrationRepository registrations, OAuth2AuthorizedClientService clients) {
        AuthorizedClientServiceOAuth2AuthorizedClientManager manager =
                new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, clients);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());
        return manager;
    }

    @Bean
    McpSyncHttpClientRequestCustomizer mcpTokenCustomizer(OAuth2AuthorizedClientManager mcpAuthorizedClientManager) {
        OAuth2AuthorizeRequest authorizeRequest = OAuth2AuthorizeRequest.withClientRegistrationId(CLIENT_ID)
                .principal(CLIENT_ID)
                .build();
        return (request, method, endpoint, body, context) -> {
            OAuth2AuthorizedClient client = mcpAuthorizedClientManager.authorize(authorizeRequest);
            if (client != null) {
                request.header("Authorization", "Bearer " + client.getAccessToken().getTokenValue());
            }
        };
    }
}
