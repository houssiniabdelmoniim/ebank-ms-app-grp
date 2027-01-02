package dev.anwarelouardini.ebankbot.credit;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ProblemDetail;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class McpCreditClient implements CreditClient {
    private static final String CLIENT_ID = "ebank-bot";
    // Nom de la connexion dans spring.ai.mcp.client.streamable-http.connections
    private static final String CONNECTION = "credit";

    private final ObjectProvider<List<McpSyncClient>> mcpClients;
    private final OAuth2AuthorizedClientManager tokens;
    private final JsonMapper jsonMapper;
    private final RestClient restClient;

    public McpCreditClient(ObjectProvider<List<McpSyncClient>> mcpClients, OAuth2AuthorizedClientManager tokens,
                           JsonMapper jsonMapper, @Value("${ebank.credit-service-url}") String creditServiceUrl) {
        this.mcpClients = mcpClients;
        this.tokens = tokens;
        this.jsonMapper = jsonMapper;
        // Sans limite, un credit-service bloqué arrêterait le bot pour tout le monde
        SimpleClientHttpRequestFactory requests = new SimpleClientHttpRequestFactory();
        requests.setConnectTimeout(Duration.ofSeconds(2));
        requests.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().baseUrl(creditServiceUrl).requestFactory(requests).build();
    }

    @Override
    public void link(String code, long chatId) {
        try {
            restClient.post().uri("/telegram/link")
                    .headers(headers -> headers.setBearerAuth(serviceToken()))
                    .body(Map.of("code", code, "chatId", chatId))
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.BadRequest e) {
            ProblemDetail problem = e.getResponseBodyAs(ProblemDetail.class);
            throw new CreditRefusedException(problem == null || problem.getDetail() == null
                    ? "Code invalide ou expiré" : problem.getDetail());
        }
    }

    @Override
    public CreditSummary submit(long chatId, BigDecimal amount, int durationMonths) {
        String json = call("deposerDemandeCredit", Map.of("montant", amount, "dureeMois", durationMonths), chatId);
        return jsonMapper.readValue(json, CreditSummary.class);
    }

    @Override
    public List<CreditSummary> findAll(long chatId) {
        return List.of(jsonMapper.readValue(call("suivreDemandesCredit", Map.of(), chatId), CreditSummary[].class));
    }

    // Appel direct, sans passer par le modèle d'IA : il ne peut donc pas déposer une demande tout seul
    private String call(String tool, Map<String, Object> arguments, long chatId) {
        CallToolResult result = creditServer().callTool(CallToolRequest.builder(tool)
                .arguments(arguments)
                .meta(Map.of("chatId", chatId))
                .build());
        String text = result.content() == null ? "" : result.content().stream()
                .filter(TextContent.class::isInstance)
                .map(content -> ((TextContent) content).text())
                .collect(Collectors.joining());

        if (Boolean.TRUE.equals(result.isError())) {
            if (text.contains("n'est pas lié")) throw new ChatNotLinkedException();
            throw new IllegalStateException("L'outil " + tool + " a échoué : " + text);
        }
        return result.structuredContent() == null ? text : jsonMapper.writeValueAsString(result.structuredContent());
    }

    private McpSyncClient creditServer() {
        return mcpClients.getIfAvailable(List::of).stream()
                .filter(client -> client.getClientInfo().name().endsWith(" - " + CONNECTION))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Connexion MCP absente : " + CONNECTION));
    }

    private String serviceToken() {
        OAuth2AuthorizedClient client = tokens.authorize(OAuth2AuthorizeRequest.withClientRegistrationId(CLIENT_ID)
                .principal(CLIENT_ID)
                .build());
        if (client == null) throw new IllegalStateException("Keycloak n'a pas donné de token au bot");
        return client.getAccessToken().getTokenValue();
    }
}
