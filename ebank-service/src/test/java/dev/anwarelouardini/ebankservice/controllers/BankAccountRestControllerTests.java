package dev.anwarelouardini.ebankservice.controllers;

import dev.anwarelouardini.ebankservice.entities.BankAccount;
import dev.anwarelouardini.ebankservice.security.AccountAccess;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.TestPropertySource;
import dev.anwarelouardini.ebankservice.security.SecurityConfig;
import dev.anwarelouardini.ebankservice.service.BankAccountService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BankAccountRestController.class)
@Import({SecurityConfig.class, AccountAccess.class})
@TestPropertySource(properties = "ebank.customers[client1]=1")
class BankAccountRestControllerTests {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private BankAccountService bankAccountService;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void refuseUneRequeteSansToken() throws Exception {
        mockMvc.perform(get("/accounts")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"CLIENT", "CONSEILLER", "SERVICE"})
    void autoriseLaLecture(String role) throws Exception {
        givenRole(role);

        mockMvc.perform(get("/accounts").header("Authorization", "Bearer token"))
                .andExpect(status().isOk());
    }

    @Test
    void neDonneAuClientQueSesComptes() throws Exception {
        givenUser("client1", "CLIENT");
        when(bankAccountService.findByCustomer(1L)).thenReturn(List.of(account(1L)));

        mockMvc.perform(get("/accounts").header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        verify(bankAccountService, never()).findAll();
    }

    @Test
    void neDonneRienAUnClientSansComptes() throws Exception {
        givenUser("inconnu", "CLIENT");

        mockMvc.perform(get("/accounts").header("Authorization", "Bearer token"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
        verify(bankAccountService, never()).findAll();
    }

    @Test
    void cacheLeCompteDUnAutreClient() throws Exception {
        when(bankAccountService.findById("compte1")).thenReturn(account(1L));
        when(bankAccountService.findById("compte2")).thenReturn(account(2L));

        givenUser("client1", "CLIENT");
        mockMvc.perform(get("/accounts/compte1").header("Authorization", "Bearer token")).andExpect(status().isOk());
        mockMvc.perform(get("/accounts/compte2").header("Authorization", "Bearer token")).andExpect(status().isNotFound());

        givenRole("CONSEILLER");
        mockMvc.perform(get("/accounts/compte2").header("Authorization", "Bearer token")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"PUT", "PATCH", "DELETE"})
    void refuseLesMethodesNonPrevues(String method) throws Exception {
        givenRole("CONSEILLER");

        mockMvc.perform(request(HttpMethod.valueOf(method), "/accounts/compte1").header("Authorization", "Bearer token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void reserveLaCreationAuConseiller() throws Exception {
        givenRole("CLIENT");
        create().andExpect(status().isForbidden());

        givenRole("CONSEILLER");
        create().andExpect(status().isOk());
    }

    @Test
    void reserveLesOutilsMcpAuxServices() throws Exception {
        mockMvc.perform(post("/mcp")).andExpect(status().isUnauthorized());

        givenRole("CONSEILLER");
        mockMvc.perform(post("/mcp").header("Authorization", "Bearer token"))
                .andExpect(status().isForbidden());
    }

    private ResultActions create() throws Exception {
        return mockMvc.perform(post("/accounts")
                .header("Authorization", "Bearer token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"CURRENT-ACCOUNT\",\"balance\":100,\"customerId\":1}"));
    }

    private BankAccount account(Long customerId) {
        return BankAccount.builder().customerId(customerId).build();
    }

    private void givenRole(String role) {
        givenUser("utilisateur", role);
    }

    private void givenUser(String subject, String role) {
        when(jwtDecoder.decode("token")).thenReturn(Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject(subject)
                .claim("realm_access", Map.of("roles", List.of(role)))
                .build());
    }

}
