package ma.mundiapolis.statement;

import ma.mundiapolis.statement.clients.OperationClient;
import ma.mundiapolis.statement.clients.OperationClient.AccountMonth;
import ma.mundiapolis.statement.clients.OperationClient.Operation;
import ma.mundiapolis.statement.repositories.StatementRepository;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"eureka.client.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:statements-test;DB_CLOSE_DELAY=-1", "spring.datasource.username=sa", "spring.datasource.password="})
@AutoConfigureMockMvc
class StatementServiceTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private StatementRepository repository;
    @MockitoBean
    private OperationClient client;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static RequestPostProcessor client(long id) {
        return jwt().jwt(j -> j.claim("customerId", id)).authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }

    private static final RequestPostProcessor CONSEILLER =
            jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER"));

    @BeforeEach
    void setUp() {
        repository.deleteAll();
        when(client.findByMonth(anyString())).thenReturn(List.of(new AccountMonth("CC-1", 1L, List.of(
                new Operation("CREDIT", new BigDecimal("500.00"), new BigDecimal("1500.00"), "Salaire",
                        LocalDateTime.of(2026, 11, 1, 10, 0)),
                new Operation("DEBIT", new BigDecimal("200.50"), new BigDecimal("1299.50"), "Loyer",
                        LocalDateTime.of(2026, 11, 5, 10, 0))))));
    }

    private void lancerLeJob() throws Exception {
        mvc.perform(post("/statements/jobs").param("month", "2026-11").with(CONSEILLER))
                .andExpect(status().isOk()).andExpect(jsonPath("$.statements").value(1));
    }

    @Test
    void calculeLeReleveSansDoublonSiOnRelance() throws Exception {
        lancerLeJob();
        lancerLeJob();
        assertEquals(1, repository.count());
        mvc.perform(get("/statements").with(client(1)))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].openingBalance").value(1000.0))
                .andExpect(jsonPath("$[0].closingBalance").value(1299.5))
                .andExpect(jsonPath("$[0].totalDebits").value(200.5))
                .andExpect(jsonPath("$[0].totalCredits").value(500.0))
                .andExpect(jsonPath("$[0].lines.length()").value(2));
    }

    @Test
    void unClientNeTelechargePasLeReleveDUnAutre() throws Exception {
        lancerLeJob();
        long id = repository.findAll().get(0).getId();
        mvc.perform(get("/statements/" + id + "/pdf").with(client(1)))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF));
        mvc.perform(get("/statements/" + id + "/pdf").with(client(2))).andExpect(status().isForbidden());
        mvc.perform(post("/statements/jobs").param("month", "2026-11").with(client(1)))
                .andExpect(status().isForbidden());
    }

    @Test
    void refuseUnMoisNonTermine() throws Exception {
        mvc.perform(post("/statements/jobs").param("month", "2999-01").with(CONSEILLER))
                .andExpect(status().isBadRequest());
    }
}
