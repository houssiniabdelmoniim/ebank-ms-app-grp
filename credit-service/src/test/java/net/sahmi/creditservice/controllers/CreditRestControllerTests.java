package net.sahmi.creditservice.controllers;

import net.sahmi.creditservice.entities.Channel;
import net.sahmi.creditservice.entities.CreditRequest;
import net.sahmi.creditservice.entities.CreditStatus;
import net.sahmi.creditservice.exceptions.CreditAlreadyDecidedException;
import net.sahmi.creditservice.exceptions.CreditRequestNotFoundException;
import net.sahmi.creditservice.exceptions.InvalidCreditRequestException;
import net.sahmi.creditservice.security.SecurityConfig;
import net.sahmi.creditservice.service.CreditService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CreditRestController.class)
@Import(SecurityConfig.class)
class CreditRestControllerTests {

    private static final String DEPOT = "{\"amount\": 50000, \"durationMonths\": 24}";
    private static final String DECISION = "{\"status\": \"ACCEPTED\", \"reason\": \"Dossier complet\"}";

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private CreditService creditService;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @ParameterizedTest
    @CsvSource({"POST, /credits", "GET, /credits/me", "GET, /credits", "GET, /credits/CR-1", "PUT, /credits/CR-1/decision"})
    void refuseUneRequeteSansToken(String method, String url) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method), url).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(creditService);
    }

    @ParameterizedTest
    @CsvSource({
            "CONSEILLER, POST, /credits", "CONSEILLER, GET, /credits/me",
            "CLIENT, GET, /credits", "CLIENT, PUT, /credits/CR-1/decision",
            "SERVICE, GET, /credits", "SERVICE, GET, /credits/CR-1",
            "CONSEILLER, DELETE, /credits/CR-1"})
    void refuseUnMauvaisRole(String role, String method, String url) throws Exception {
        mockMvc.perform(avecToken("quelquun", role, method, url).content("{}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(creditService);
    }

    @Test
    void deposePourLeClientDuTokenMemeSiLeCorpsEnNommeUnAutre() throws Exception {
        when(creditService.submit("client1", new BigDecimal("50000"), 24, Channel.ANGULAR)).thenReturn(demande());

        mockMvc.perform(avecToken("client1", "CLIENT", "POST", "/credits")
                        .content("{\"amount\": 50000, \"durationMonths\": 24, \"customerId\": \"client2\", \"channel\": \"TELEGRAM\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.reference").value("CR-1"))
                .andExpect(jsonPath("$.status").value("PENDING"));
        verify(creditService).submit("client1", new BigDecimal("50000"), 24, Channel.ANGULAR);
    }

    @Test
    void renvoieLesDemandesDuClientConnecte() throws Exception {
        when(creditService.findByCustomer("client1")).thenReturn(List.of(demande()));

        mockMvc.perform(avecToken("client1", "CLIENT", "GET", "/credits/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].reference").value("CR-1"))
                .andExpect(jsonPath("$[0].requestedAt").value("2027-01-02T10:00:00Z"));
    }

    @Test
    void renvoieToutesLesDemandesAuConseiller() throws Exception {
        when(creditService.findAll()).thenReturn(List.of(demande()));

        mockMvc.perform(avecToken("conseiller1", "CONSEILLER", "GET", "/credits"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].customerId").value("client1"));
    }

    @Test
    void cacheLaDemandeDUnAutreClient() throws Exception {
        when(creditService.findByReferenceForCustomer("CR-1", "client2"))
                .thenThrow(new CreditRequestNotFoundException("CR-1"));

        mockMvc.perform(avecToken("client2", "CLIENT", "GET", "/credits/CR-1")).andExpect(status().isNotFound());
    }

    @Test
    void montreUneDemandeAuConseiller() throws Exception {
        when(creditService.findByReference("CR-1")).thenReturn(demande());

        mockMvc.perform(avecToken("conseiller1", "CONSEILLER", "GET", "/credits/CR-1")).andExpect(status().isOk());
    }

    @Test
    void enregistreLaDecisionDuConseiller() throws Exception {
        CreditRequest acceptee = demande();
        acceptee.setStatus(CreditStatus.ACCEPTED);
        acceptee.setReason("Dossier complet");
        when(creditService.decide("CR-1", CreditStatus.ACCEPTED, "Dossier complet")).thenReturn(acceptee);

        mockMvc.perform(decision(DECISION))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.reason").value("Dossier complet"));
    }

    @Test
    void renvoie400AvecLeMessageDeLaRegle() throws Exception {
        when(creditService.submit("client1", new BigDecimal("50000"), 24, Channel.ANGULAR))
                .thenThrow(new InvalidCreditRequestException("Le montant est invalide"));

        mockMvc.perform(avecToken("client1", "CLIENT", "POST", "/credits").content(DEPOT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Le montant est invalide"));
    }

    @Test
    void renvoie400PourUnStatutInconnu() throws Exception {
        mockMvc.perform(decision("{\"status\": \"PEUT_ETRE\", \"reason\": \"Motif\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(creditService);
    }

    @Test
    void renvoie409PourUneDemandeDejaTraitee() throws Exception {
        when(creditService.decide("CR-1", CreditStatus.ACCEPTED, "Dossier complet"))
                .thenThrow(new CreditAlreadyDecidedException("CR-1"));

        mockMvc.perform(decision(DECISION)).andExpect(status().isConflict());
    }

    @Test
    void renvoie409PourDeuxDecisionsEnMemeTemps() throws Exception {
        when(creditService.decide("CR-1", CreditStatus.ACCEPTED, "Dossier complet"))
                .thenThrow(new OptimisticLockingFailureException("version"));

        mockMvc.perform(decision(DECISION)).andExpect(status().isConflict());
    }

    private MockHttpServletRequestBuilder decision(String body) {
        return avecToken("conseiller1", "CONSEILLER", "PUT", "/credits/CR-1/decision").content(body);
    }

    private MockHttpServletRequestBuilder avecToken(String subject, String role, String method, String url) {
        when(jwtDecoder.decode("token")).thenReturn(Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject(subject)
                .claim("realm_access", Map.of("roles", List.of(role)))
                .build());
        return request(HttpMethod.valueOf(method), url)
                .header("Authorization", "Bearer token")
                .contentType(MediaType.APPLICATION_JSON);
    }

    private CreditRequest demande() {
        return CreditRequest.builder()
                .id(1L).reference("CR-1").customerId("client1")
                .amount(new BigDecimal("50000")).durationMonths(24)
                .channel(Channel.ANGULAR).status(CreditStatus.PENDING)
                .requestedAt(Instant.parse("2027-01-02T10:00:00Z"))
                .build();
    }

}
