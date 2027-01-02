package net.sahmi.creditservice.mcp;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema;
import net.sahmi.creditservice.entities.Channel;
import net.sahmi.creditservice.entities.CreditRequest;
import net.sahmi.creditservice.entities.CreditStatus;
import net.sahmi.creditservice.events.CreditEventPublisher;
import net.sahmi.creditservice.repository.CreditRequestRepository;
import net.sahmi.creditservice.service.CreditService;
import net.sahmi.creditservice.service.TelegramLinkService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.mcp.SyncMcpToolCallback;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.net.http.HttpRequest;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Appelle les outils par HTTP avec le même client MCP que ebank-bot
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "server.shutdown=immediate")
class CreditToolsTests {

    private static final long CHAT = 1001L;
    private static final String DEPOT = "{\"montant\": 50000, \"dureeMois\": 24}";

    @LocalServerPort
    private int port;
    @Autowired
    private CreditService creditService;
    @Autowired
    private TelegramLinkService telegramLinkService;
    @Autowired
    private CreditRequestRepository repository;
    @MockitoBean
    private CreditEventPublisher creditEventPublisher;

    private McpSyncClient client;

    @TestConfiguration
    static class TokenConfig {
        // Dans ce test, le token contient seulement le nom du rôle
        @Bean
        JwtDecoder jwtDecoder() {
            return role -> Jwt.withTokenValue(role)
                    .header("alg", "none")
                    .subject("bot")
                    .claim("realm_access", Map.of("roles", List.of(role)))
                    .build();
        }
    }

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        telegramLinkService.link(telegramLinkService.createCode("client1").getCode(), CHAT);
        client = connect("SERVICE");
    }

    @AfterEach
    void tearDown() {
        client.close();
    }

    @Test
    void neMontrePasLeChatIdAuModele() {
        List<McpSchema.Tool> tools = client.listTools().tools();

        assertThat(tools).extracting(McpSchema.Tool::name)
                .containsExactlyInAnyOrder("deposerDemandeCredit", "suivreDemandesCredit");
        assertThat(tool("deposerDemandeCredit").inputSchema().toString())
                .contains("montant", "dureeMois").doesNotContain("chatId", "meta");
    }

    @Test
    void deposePourLeClientLieAuChat() {
        String reponse = call("deposerDemandeCredit", DEPOT, CHAT);

        assertThat(repository.findAll()).singleElement().satisfies(demande -> {
            assertThat(demande.getCustomerId()).isEqualTo("client1");
            assertThat(demande.getChannel()).isEqualTo(Channel.TELEGRAM);
            assertThat(demande.getStatus()).isEqualTo(CreditStatus.PENDING);
            assertThat(reponse).contains(demande.getReference()).doesNotContain("client1");
        });
    }

    @Test
    void ignoreUnChatIdEcritParLeModele() {
        assertThatThrownBy(() -> call("deposerDemandeCredit",
                "{\"montant\": 50000, \"dureeMois\": 24, \"chatId\": 1001, \"meta\": {\"chatId\": 1001}}", 9999L));

        assertThat(repository.count()).isZero();
    }

    @Test
    void demandeDeLierLeTelegram() {
        assertThatThrownBy(() -> call("deposerDemandeCredit", DEPOT, 9999L)).hasMessageContaining("/lier");
        assertThatThrownBy(() -> call("suivreDemandesCredit", "{}", null)).hasMessageContaining("/lier");
        assertThat(repository.count()).isZero();
    }

    @Test
    void appliqueLesMemesReglesQueLApi() {
        assertThatThrownBy(() -> call("deposerDemandeCredit", "{\"montant\": 10, \"dureeMois\": 24}", CHAT))
                .hasMessageContaining("Le montant doit être entre");
        assertThat(repository.count()).isZero();
    }

    @Test
    void suitSeulementLesDemandesDuClient() {
        CreditRequest demande = creditService.submit("client1", new BigDecimal("50000"), 24, Channel.ANGULAR);
        CreditRequest autre = creditService.submit("client2", new BigDecimal("70000"), 24, Channel.ANGULAR);
        creditService.decide(demande.getReference(), CreditStatus.REFUSED, "Revenus insuffisants");

        assertThat(call("suivreDemandesCredit", "{}", CHAT))
                .contains(demande.getReference(), "REFUSED", "Revenus insuffisants")
                .doesNotContain(autre.getReference());
    }

    @Test
    void refuseUnClientQuiAppelleLesOutilsLuiMeme() {
        assertThatThrownBy(() -> connect("CLIENT"));
    }

    private String call(String name, String arguments, Long chatId) {
        return SyncMcpToolCallback.builder().mcpClient(client).tool(tool(name)).build()
                .call(arguments, new ToolContext(chatId == null ? Map.of() : Map.of("chatId", chatId)));
    }

    private McpSchema.Tool tool(String name) {
        return client.listTools().tools().stream().filter(tool -> tool.name().equals(name)).findFirst().orElseThrow();
    }

    private McpSyncClient connect(String role) {
        McpSyncClient mcpClient = McpClient.sync(HttpClientStreamableHttpTransport.builder("http://localhost:" + port)
                .requestBuilder(HttpRequest.newBuilder().header("Authorization", "Bearer " + role))
                .build()).build();
        mcpClient.initialize();
        return mcpClient;
    }

}
