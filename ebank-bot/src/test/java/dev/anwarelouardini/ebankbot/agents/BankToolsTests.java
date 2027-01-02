package dev.anwarelouardini.ebankbot.agents;

import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.definition.ToolDefinition;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BankToolsTests {
    private final BankTools bankTools = new BankTools(ToolCallbackProvider.from(
            tool("listerClients"), tool("creerCompte"), tool("trouverCompte"),
            tool("listerComptesDuClient"), tool("calculerSoldeTotal"),
            tool("deposerDemandeCredit"), tool("suivreDemandesCredit")));

    @Test
    void donneLesOutilsDeLaBanqueAuConseillerMaisPasCeuxDuCredit() {
        assertThat(bankTools.forUser(BankUser.advisor("web:conseiller1")))
                .extracting(tool -> tool.getToolDefinition().name())
                .hasSize(5)
                .doesNotContain("deposerDemandeCredit", "suivreDemandesCredit");
    }

    @Test
    void limiteLeClientASesComptes() {
        assertThat(bankTools.forUser(BankUser.customer("web:client1", 1L)))
                .extracting(tool -> tool.getToolDefinition().name())
                .containsExactly("listerComptesDuClient", "calculerSoldeTotal");
    }

    @Test
    void ignoreLeClientChoisiParLeModele() {
        ToolCallback tool = bankTools.forUser(BankUser.customer("web:client1", 1L)).getFirst();

        assertThat(tool.call("{\"clientId\":3}")).isEqualTo("{\"clientId\":1}");
        assertThat(tool.call("{\"clientId\":3}", null)).isEqualTo("{\"clientId\":1}");
        assertThat(tool.getToolDefinition().inputSchema()).doesNotContain("clientId");
    }

    @Test
    void neDonneAucunOutilAUnInconnu() {
        assertThat(bankTools.forUser(BankUser.unknown("telegram:42"))).isEmpty();
    }

    // Cet outil renvoie ce qu'il reçoit, pour voir ce que la banque aurait reçu
    private ToolCallback tool(String name) {
        return new ToolCallback() {
            @Override
            public ToolDefinition getToolDefinition() {
                return ToolDefinition.builder().name(name).description(name)
                        .inputSchema("{\"type\":\"object\",\"properties\":{\"clientId\":{\"type\":\"integer\"}}}").build();
            }

            @Override
            public String call(String input) {
                return input;
            }
        };
    }

}
