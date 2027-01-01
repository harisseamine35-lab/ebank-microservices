package ma.mundiapolis.customer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:customers-test;DB_CLOSE_DELAY=-1", "spring.datasource.username=sa", "spring.datasource.password="})
@AutoConfigureMockMvc
@Transactional
class CustomerServiceTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static final RequestPostProcessor CONSEILLER =
            jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER"));

    @Test
    void listeLesTroisClients() throws Exception {
        mvc.perform(get("/customers").with(CONSEILLER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void chercheParNom() throws Exception {
        mvc.perform(get("/customers/search").param("keyword", "imane").with(CONSEILLER))
                .andExpect(jsonPath("$[0].name").value("Imane Bennani"));
    }

    @Test
    void clientInconnuRenvoie404() throws Exception {
        mvc.perform(get("/customers/999").with(CONSEILLER)).andExpect(status().isNotFound());
    }

    @Test
    void refuseUnEmailInvalide() throws Exception {
        mvc.perform(post("/customers").with(CONSEILLER).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"email\":\"invalide\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void laListeEstInterditeAuxClients() throws Exception {
        mvc.perform(get("/customers").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CLIENT"))))
                .andExpect(status().isForbidden());
        mvc.perform(get("/customers")).andExpect(status().isUnauthorized());
    }
}
