package ma.mundiapolis.ebank;

import ma.mundiapolis.ebank.clients.CustomerRestClient;
import ma.mundiapolis.ebank.dto.Customer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureMockMvc
@Transactional
class EbankServiceTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CustomerRestClient customerRestClient;

    @BeforeEach
    void setUp() {
        when(customerRestClient.findById(anyLong()))
                .thenReturn(new Customer(1L, "Hassan Alami", "hassan@example.com"));
    }

    @Test
    void compteAvecSonClient() throws Exception {
        mvc.perform(get("/accounts/CC-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(12000.0))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.customer.name").value("Hassan Alami"));
    }

    @Test
    void clientParDefautSiCustomerServiceEstEnPanne() throws Exception {
        when(customerRestClient.findById(anyLong())).thenThrow(new IllegalStateException("panne"));
        mvc.perform(get("/accounts/CC-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customer.name").value("Non disponible"));
    }

    @Test
    void virement() throws Exception {
        mvc.perform(post("/accounts/transfer").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"from\":\"CC-1\",\"to\":\"CC-2\",\"amount\":500}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/accounts/CC-1")).andExpect(jsonPath("$.balance").value(11500.0));
        mvc.perform(get("/accounts/CC-2")).andExpect(jsonPath("$.balance").value(9000.0));
    }

    @Test
    void refuseUnRetraitSuperieurAuSolde() throws Exception {
        mvc.perform(post("/accounts/CC-3/debit").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":999999}"))
                .andExpect(status().isConflict());
    }
}
