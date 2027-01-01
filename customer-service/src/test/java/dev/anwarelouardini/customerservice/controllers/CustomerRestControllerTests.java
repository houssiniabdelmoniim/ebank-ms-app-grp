package dev.anwarelouardini.customerservice.controllers;

import dev.anwarelouardini.customerservice.security.SecurityConfig;
import dev.anwarelouardini.customerservice.service.CustomerService;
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

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CustomerRestController.class)
@Import(SecurityConfig.class)
class CustomerRestControllerTests {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private CustomerService customerService;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void refuseUneRequeteSansToken() throws Exception {
        mockMvc.perform(get("/customers")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"CONSEILLER", "SERVICE"})
    void autoriseLaLecture(String role) throws Exception {
        givenRole(role);

        mockMvc.perform(get("/customers").header("Authorization", "Bearer token"))
                .andExpect(status().isOk());
    }

    @Test
    void refuseLaListeDesClientsAUnClient() throws Exception {
        givenRole("CLIENT");

        mockMvc.perform(get("/customers").header("Authorization", "Bearer token"))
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
        return mockMvc.perform(post("/customers")
                .header("Authorization", "Bearer token")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"));
    }

    private void givenRole(String role) {
        when(jwtDecoder.decode("token")).thenReturn(Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("utilisateur")
                .claim("realm_access", Map.of("roles", List.of(role)))
                .build());
    }

}
