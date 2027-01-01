package dev.anwarelouardini.ebankservice.controllers;

import dev.anwarelouardini.ebankservice.entities.BankAccount;
import dev.anwarelouardini.ebankservice.entities.OperationType;
import dev.anwarelouardini.ebankservice.repository.BankAccountRepository;
import dev.anwarelouardini.ebankservice.service.OperationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OperationRestControllerTests {
    @Autowired MockMvc mvc;
    @Autowired BankAccountRepository accounts;
    @Autowired OperationService operationService;
    @MockitoBean JwtDecoder jwtDecoder;

    private final YearMonth lastMonth = YearMonth.now(ZoneId.of("Africa/Casablanca")).minusMonths(1);

    @Test
    void returnsOnlyTheOperationsOfThePeriod() throws Exception {
        givenRole("SERVICE");
        mvc.perform(get("/accounts/CPT-1-1/operations").header("Authorization", "Bearer token")
                        .param("from", lastMonth.atDay(5).toString())
                        .param("to", lastMonth.atDay(12).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].label").value("Loyer"))
                .andExpect(jsonPath("$[0].type").value("DEBIT"))
                .andExpect(jsonPath("$[1].label").value("Courses"));
    }

    @Test
    void unknownAccountIs404AndInvertedPeriodIs400() throws Exception {
        givenRole("SERVICE");
        mvc.perform(get("/accounts/INCONNU/operations").header("Authorization", "Bearer token")).andExpect(status().isNotFound());
        mvc.perform(get("/accounts/CPT-1-1/operations").header("Authorization", "Bearer token").param("from", "2026-12-31").param("to", "2026-12-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void balanceIsTheSumOfTheOperations() {
        for (BankAccount account : accounts.findAll()) {
            BigDecimal sum = operationService.findByAccount(account.getId(), null, null).stream()
                    .map(o -> o.getType() == OperationType.CREDIT ? o.getAmount() : o.getAmount().negate())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            assertThat(BigDecimal.valueOf(account.getBalance())).isEqualByComparingTo(sum);
        }
    }

    @Test
    void aClientCannotReadTheOperations() throws Exception {
        givenRole("CLIENT");
        mvc.perform(get("/accounts/CPT-1-1/operations").header("Authorization", "Bearer token"))
                .andExpect(status().isForbidden());
    }

    private void givenRole(String role) {
        when(jwtDecoder.decode("token")).thenReturn(Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("utilisateur")
                .claim("realm_access", Map.of("roles", List.of(role)))
                .build());
    }
}
