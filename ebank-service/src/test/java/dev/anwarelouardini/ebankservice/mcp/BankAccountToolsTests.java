package dev.anwarelouardini.ebankservice.mcp;

import dev.anwarelouardini.ebankservice.entities.BankAccount;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class BankAccountToolsTests {
    private static final Long CLIENT_ID = 99L;

    @Autowired
    private BankAccountTools tools;

    @Test
    void calculeLeTotalDesComptesDuClient() {
        tools.creerCompte("CURRENT-ACCOUNT", 1200.50, CLIENT_ID);
        tools.creerCompte("SAVING-ACCOUNT", 300.25, CLIENT_ID);

        assertThat(tools.listerComptesDuClient(CLIENT_ID)).extracting(BankAccount::getCustomerId)
                .containsExactly(CLIENT_ID, CLIENT_ID);
        assertThat(tools.calculerSoldeTotal(CLIENT_ID)).isEqualTo(1500.75);
    }

}
