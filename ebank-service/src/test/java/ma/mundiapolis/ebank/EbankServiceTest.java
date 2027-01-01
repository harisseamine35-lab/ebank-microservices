package ma.mundiapolis.ebank;

import ma.mundiapolis.ebank.clients.CustomerRestClient;
import ma.mundiapolis.ebank.dto.Customer;
import ma.mundiapolis.ebank.services.BankAccountService;
import org.junit.jupiter.api.BeforeEach;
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

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"eureka.client.enabled=false", "ebank.publish-operations=false",
        "spring.datasource.url=jdbc:h2:mem:accounts-test;DB_CLOSE_DELAY=-1", "spring.datasource.username=sa", "spring.datasource.password="})
@AutoConfigureMockMvc
@Transactional
class EbankServiceTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private BankAccountService accountService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static final RequestPostProcessor CONSEILLER =
            jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER"));

    private static RequestPostProcessor client(long id) {
        return jwt().jwt(j -> j.claim("customerId", id)).authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }

    @MockitoBean
    private CustomerRestClient customerRestClient;

    @BeforeEach
    void setUp() {
        when(customerRestClient.findById(anyLong()))
                .thenReturn(new Customer(1L, "Hassan Alami", "hassan@example.com"));
    }

    @Test
    void compteAvecSonClient() throws Exception {
        mvc.perform(get("/accounts/CC-1").with(CONSEILLER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(12000.0))
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.customer.name").value("Hassan Alami"));
    }

    @Test
    void clientParDefautSiCustomerServiceEstEnPanne() throws Exception {
        when(customerRestClient.findById(anyLong())).thenThrow(new IllegalStateException("panne"));
        mvc.perform(get("/accounts/CC-1").with(CONSEILLER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customer.name").value("Non disponible"));
    }

    @Test
    void virement() throws Exception {
        mvc.perform(post("/accounts/transfer").with(CONSEILLER).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"from\":\"CC-1\",\"to\":\"CC-2\",\"amount\":500}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/accounts/CC-1").with(CONSEILLER)).andExpect(jsonPath("$.balance").value(11500.0));
        mvc.perform(get("/accounts/CC-2").with(CONSEILLER)).andExpect(jsonPath("$.balance").value(9000.0));
    }

    @Test
    void refuseUnRetraitSuperieurAuSolde() throws Exception {
        mvc.perform(post("/accounts/CC-3/debit").with(CONSEILLER).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":999999}"))
                .andExpect(status().isConflict());
    }

    @Test
    void unClientNeVoitEtNeDebiteQueSesComptes() throws Exception {
        mvc.perform(get("/accounts").with(client(1))).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/accounts/CC-2").with(client(1))).andExpect(status().isForbidden());
        mvc.perform(get("/accounts/CC-2/operations").with(client(1))).andExpect(status().isForbidden());
        mvc.perform(post("/accounts/transfer").with(client(1)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"from\":\"CC-2\",\"to\":\"CC-1\",\"amount\":500}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/accounts/CC-1/credit").with(client(1)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":500}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void lesAdressesInternesSontReserveesAuxServices() throws Exception {
        mvc.perform(get("/internal/operations").param("month", "2026-12").with(CONSEILLER))
                .andExpect(status().isForbidden());
        mvc.perform(post("/mcp").with(CONSEILLER)).andExpect(status().isForbidden());
    }

    @Test
    void lesOperationsDuMoisSontCoherentes() {
        var months = accountService.accountsWithOperations(YearMonth.now().minusMonths(1));
        assertEquals(List.of("CC-1", "CC-2", "CE-1"), months.stream().map(m -> m.accountId()).toList());
        var last = months.get(0).operations().get(months.get(0).operations().size() - 1);
        assertEquals(0, last.getBalanceAfter().compareTo(new BigDecimal("12000")));
    }
}
