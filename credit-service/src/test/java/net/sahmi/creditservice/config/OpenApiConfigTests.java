package net.sahmi.creditservice.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiConfigTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void decritLApiSansDemanderDeToken() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("credit-service"))
                .andExpect(jsonPath("$.components.securitySchemes.keycloak.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/credits'].post.summary").value("Déposer une demande"))
                .andExpect(jsonPath("$.paths['/credits'].post.responses.201").exists())
                .andExpect(jsonPath("$.paths['/credits/{reference}/decision'].put.responses.409").exists())
                // Le token n'est pas un paramètre à remplir
                .andExpect(jsonPath("$.paths['/credits/me'].get.parameters").doesNotExist());
    }

}
