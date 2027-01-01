package org.example.relevesservice;

import org.example.relevesservice.feign.EbankRestClient;
import org.example.relevesservice.model.Account;
import org.example.relevesservice.model.Operation;
import org.example.relevesservice.model.OperationType;
import org.example.relevesservice.repository.ReleveRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RelevesJobTests {
    private static final String MONTH = "2026-11";

    @Autowired MockMvc mvc;
    @Autowired ReleveRepository repository;
    @MockitoBean EbankRestClient ebank;
    @MockitoBean JwtDecoder jwtDecoder;

    @BeforeEach
    void twoAccounts() {
        repository.deleteAll();
        givenToken("client1", "sub-client1", "CLIENT");
        givenToken("client2", "sub-client2", "CLIENT");
        givenToken("inconnu", "sub-inconnu", "CLIENT");
        givenToken("conseiller", "sub-conseiller", "CONSEILLER");
        when(ebank.findAccounts()).thenReturn(List.of(
                new Account("CPT-1-1", Instant.parse("2026-10-01T00:00:00Z"), new BigDecimal("900"), "CURRENT-ACCOUNT", 1L),
                new Account("CPT-2-1", Instant.parse("2026-12-15T00:00:00Z"), new BigDecimal("50"), "CURRENT-ACCOUNT", 2L)));
        when(ebank.findOperationsSince(eq("CPT-1-1"), anyString())).thenReturn(List.of(
                new Operation(LocalDateTime.parse("2026-11-05T10:00:00"), OperationType.CREDIT, new BigDecimal("400"), "Virement"),
                new Operation(LocalDateTime.parse("2026-12-05T10:00:00"), OperationType.DEBIT, new BigDecimal("100"), "Loyer")));
    }

    private void launch() throws Exception {
        mvc.perform(post("/releves/jobs").header("Authorization", "Bearer conseiller").param("month", MONTH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.written").value(1));
    }

    @Test
    void writesOneReleveAndSkipsTheAccountOpenedLater() throws Exception {
        launch();

        mvc.perform(get("/releves/me").header("Authorization", "Bearer client1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].month").value(MONTH))
                .andExpect(jsonPath("$[0].openingBalance").value(600.0))
                .andExpect(jsonPath("$[0].closingBalance").value(1000.0));
        mvc.perform(get("/releves/me").header("Authorization", "Bearer client2"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void runningTheSameMonthTwiceDoesNotDuplicate() throws Exception {
        launch();
        Long id = repository.findAll().getFirst().getId();
        launch();

        assertThat(repository.findAll()).singleElement().satisfies(r -> assertThat(r.getId()).isEqualTo(id));
        mvc.perform(get("/releves/me/" + id).header("Authorization", "Bearer client1"))
                .andExpect(jsonPath("$.lines.length()").value(1));
    }

    @Test
    void anotherCustomerCannotReadTheReleve() throws Exception {
        launch();
        Long id = repository.findAll().getFirst().getId();

        mvc.perform(get("/releves/me/" + id).header("Authorization", "Bearer client1")).andExpect(status().isOk());
        mvc.perform(get("/releves/me/" + id).header("Authorization", "Bearer client2")).andExpect(status().isNotFound());
    }

    @Test
    void failsWithoutWritingWhenEbankServiceIsDown() throws Exception {
        when(ebank.findAccounts()).thenThrow(new RuntimeException("ebank-service indisponible"));

        mvc.perform(post("/releves/jobs").header("Authorization", "Bearer conseiller").param("month", MONTH))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value("FAILED"));
        assertThat(repository.count()).isZero();
    }

    @Test
    void refusesAMonthThatIsNotOver() throws Exception {
        mvc.perform(post("/releves/jobs").header("Authorization", "Bearer conseiller").param("month", "2999-01")).andExpect(status().isBadRequest());
    }

    @Test
    void appliesTheRoles() throws Exception {
        mvc.perform(get("/releves/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/releves/me").header("Authorization", "Bearer conseiller")).andExpect(status().isForbidden());
        mvc.perform(post("/releves/jobs").header("Authorization", "Bearer client1")).andExpect(status().isForbidden());
        assertThat(repository.count()).isZero();
    }

    @Test
    void clientWithoutAccountGetsAnEmptyList() throws Exception {
        launch();

        mvc.perform(get("/releves/me").header("Authorization", "Bearer inconnu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private void givenToken(String token, String subject, String role) {
        when(jwtDecoder.decode(token)).thenReturn(Jwt.withTokenValue(token)
                .header("alg", "none")
                .subject(subject)
                .claim("realm_access", Map.of("roles", List.of(role)))
                .build());
    }
}
