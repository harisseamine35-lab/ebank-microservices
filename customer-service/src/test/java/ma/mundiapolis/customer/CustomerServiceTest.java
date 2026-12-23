package ma.mundiapolis.customer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
@Transactional
class CustomerServiceTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void listeLesTroisClients() throws Exception {
        mvc.perform(get("/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void chercheParNom() throws Exception {
        mvc.perform(get("/customers/search").param("keyword", "imane"))
                .andExpect(jsonPath("$[0].name").value("Imane Bennani"));
    }

    @Test
    void clientInconnuRenvoie404() throws Exception {
        mvc.perform(get("/customers/999")).andExpect(status().isNotFound());
    }

    @Test
    void refuseUnEmailInvalide() throws Exception {
        mvc.perform(post("/customers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"email\":\"invalide\"}"))
                .andExpect(status().isBadRequest());
    }
}
