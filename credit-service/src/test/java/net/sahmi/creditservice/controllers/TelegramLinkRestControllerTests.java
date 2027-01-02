package net.sahmi.creditservice.controllers;

import net.sahmi.creditservice.entities.TelegramLinkCode;
import net.sahmi.creditservice.exceptions.TelegramLinkException;
import net.sahmi.creditservice.security.SecurityConfig;
import net.sahmi.creditservice.service.TelegramLinkService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TelegramLinkRestController.class)
@Import(SecurityConfig.class)
class TelegramLinkRestControllerTests {

    private static final String LIAISON = "{\"code\": \"123456\", \"chatId\": 1001}";

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private TelegramLinkService telegramLinkService;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @ParameterizedTest
    @ValueSource(strings = {"/telegram/code", "/telegram/link"})
    void refuseUneRequeteSansToken(String url) throws Exception {
        mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(LIAISON))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(telegramLinkService);
    }

    @ParameterizedTest
    @CsvSource({
            "CONSEILLER, /telegram/code", "SERVICE, /telegram/code",
            "CLIENT, /telegram/link", "CONSEILLER, /telegram/link"})
    void refuseUnMauvaisRole(String role, String url) throws Exception {
        mockMvc.perform(avecToken("quelquun", role, url).content(LIAISON)).andExpect(status().isForbidden());
        verifyNoInteractions(telegramLinkService);
    }

    @Test
    void donneUnCodeAuClientConnecte() throws Exception {
        when(telegramLinkService.createCode("client1")).thenReturn(TelegramLinkCode.builder()
                .code("012345").customerId("client1").expiresAt(Instant.parse("2027-01-02T10:05:00Z")).build());

        mockMvc.perform(avecToken("client1", "CLIENT", "/telegram/code"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("012345"))
                .andExpect(jsonPath("$.expiresAt").value("2027-01-02T10:05:00Z"))
                .andExpect(jsonPath("$.customerId").doesNotExist());
    }

    @Test
    void enregistreLaLiaisonEnvoyeeParLeBot() throws Exception {
        mockMvc.perform(avecToken("bot", "SERVICE", "/telegram/link").content(LIAISON))
                .andExpect(status().isNoContent());
        verify(telegramLinkService).link("123456", 1001L);
    }

    @Test
    void renvoie400PourUnCodeInvalide() throws Exception {
        doThrow(new TelegramLinkException("Code invalide ou expiré")).when(telegramLinkService).link("123456", 1001L);

        mockMvc.perform(avecToken("bot", "SERVICE", "/telegram/link").content(LIAISON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Code invalide ou expiré"));
    }

    private MockHttpServletRequestBuilder avecToken(String subject, String role, String url) {
        when(jwtDecoder.decode("token")).thenReturn(Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject(subject)
                .claim("realm_access", Map.of("roles", List.of(role)))
                .build());
        return post(url).header("Authorization", "Bearer token").contentType(MediaType.APPLICATION_JSON);
    }

}
