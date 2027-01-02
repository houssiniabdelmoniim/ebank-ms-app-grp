package dev.anwarelouardini.ebankbot.controllers;

import dev.anwarelouardini.ebankbot.agents.BankUser;
import dev.anwarelouardini.ebankbot.agents.EbankAIAgent;
import dev.anwarelouardini.ebankbot.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EbankChatBotController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = "ebank.customers[client1]=1")
class EbankChatBotControllerTests {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private EbankAIAgent ebankAIAgent;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void refuseUneRequeteSansToken() throws Exception {
        mockMvc.perform(get("/chat")).andExpect(status().isUnauthorized());
    }

    @Test
    void utiliseUneConversationParUtilisateur() throws Exception {
        when(ebankAIAgent.chat(any(), eq(BankUser.customer("web:client1", 1L)))).thenReturn("Réponse");

        mockMvc.perform(get("/chat").param("query", "Bonjour")
                        .with(jwt().jwt(token -> token.subject("client1")).authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isOk())
                .andExpect(content().string("Réponse"));
    }

    @ParameterizedTest
    @CsvSource({"conseiller1, ROLE_CONSEILLER, true", "client9, ROLE_CLIENT, false"})
    void donneLesDroitsSelonLeRole(String subject, String role, boolean advisor) throws Exception {
        when(ebankAIAgent.chat(any(), eq(new BankUser("web:" + subject, advisor, null)))).thenReturn("Réponse");

        mockMvc.perform(get("/chat")
                        .with(jwt().jwt(token -> token.subject(subject)).authorities(new SimpleGrantedAuthority(role))))
                .andExpect(content().string("Réponse"));
    }

}
