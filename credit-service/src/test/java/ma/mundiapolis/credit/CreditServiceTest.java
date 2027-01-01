package ma.mundiapolis.credit;

import com.jayway.jsonpath.JsonPath;
import ma.mundiapolis.credit.mcp.CreditMcpTools;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"eureka.client.enabled=false", 
        "spring.datasource.url=jdbc:h2:mem:credits-test;DB_CLOSE_DELAY=-1", "spring.datasource.username=sa", "spring.datasource.password="})
@AutoConfigureMockMvc
@Transactional
class CreditServiceTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private CreditMcpTools tools;
    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static RequestPostProcessor client(long id, String name) {
        return jwt().jwt(j -> j.claim("customerId", id).claim("name", name))
                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }

    private static final RequestPostProcessor HASSAN = client(1, "Hassan Alami");
    private static final RequestPostProcessor IMANE = client(2, "Imane Bennani");
    private static final RequestPostProcessor CONSEILLER =
            jwt().authorities(new SimpleGrantedAuthority("ROLE_CONSEILLER"));

    private int depot(RequestPostProcessor user) throws Exception {
        String json = mvc.perform(post("/credits").with(user).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":50000,\"durationMonths\":24}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("EN_ATTENTE"))
                .andExpect(jsonPath("$.reference").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }

    private void associer(long telegramId) throws Exception {
        String json = mvc.perform(post("/credits/telegram/code").with(HASSAN))
                .andReturn().getResponse().getContentAsString();
        String code = JsonPath.read(json, "$.code");
        assertTrue(tools.linkTelegramAccount(code, telegramId).success());
        assertFalse(tools.linkTelegramAccount(code, 999L).success(), "le code sert une seule fois");
    }

    @Test
    void sansJetonRienNePasse() throws Exception {
        mvc.perform(get("/credits")).andExpect(status().isUnauthorized());
    }

    @Test
    void unClientNeVoitQueSesDemandes() throws Exception {
        int id = depot(HASSAN);
        mvc.perform(get("/credits/" + id).with(HASSAN)).andExpect(status().isOk());
        mvc.perform(get("/credits/" + id).with(IMANE)).andExpect(status().isForbidden());
        mvc.perform(get("/credits/mine").with(IMANE)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void unClientNePeutNiDeciderNiVoirLeTableauDeBord() throws Exception {
        int id = depot(HASSAN);
        mvc.perform(put("/credits/" + id + "/decision").with(HASSAN).contentType(MediaType.APPLICATION_JSON)
                .content("{\"accepted\":true,\"reason\":\"ok\"}")).andExpect(status().isForbidden());
        mvc.perform(get("/credits/stats").with(HASSAN)).andExpect(status().isForbidden());
        mvc.perform(get("/credits").with(HASSAN)).andExpect(status().isForbidden());
    }

    @Test
    void uneDemandeTraiteeConserveSaDecision() throws Exception {
        int id = depot(HASSAN);
        mvc.perform(put("/credits/" + id + "/decision").with(CONSEILLER).contentType(MediaType.APPLICATION_JSON)
                .content("{\"accepted\":true,\"reason\":\" \"}")).andExpect(status().isBadRequest());
        mvc.perform(put("/credits/" + id + "/decision").with(CONSEILLER).contentType(MediaType.APPLICATION_JSON)
                .content("{\"accepted\":true,\"reason\":\"Revenus stables\"}")).andExpect(status().isOk());
        mvc.perform(put("/credits/" + id + "/decision").with(CONSEILLER).contentType(MediaType.APPLICATION_JSON)
                .content("{\"accepted\":false,\"reason\":\"Erreur\"}")).andExpect(status().isConflict());
        mvc.perform(get("/credits/" + id).with(HASSAN))
                .andExpect(jsonPath("$.status").value("ACCEPTEE"))
                .andExpect(jsonPath("$.reason").value("Revenus stables"));
    }

    @Test
    void refuseUnMontantOuUneDureeInvalide() throws Exception {
        for (String body : new String[]{"{\"amount\":10,\"durationMonths\":24}", "{\"amount\":5000,\"durationMonths\":2}", "{}"}) {
            mvc.perform(post("/credits").with(HASSAN).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void depotParTelegram() throws Exception {
        assertFalse(tools.submitCreditRequest(555L, new BigDecimal("20000"), 12, "a").success());
        associer(555L);
        var first = tools.submitCreditRequest(555L, new BigDecimal("20000"), 12, "cle-1");
        var again = tools.submitCreditRequest(555L, new BigDecimal("20000"), 12, "cle-1");
        assertTrue(first.success());
        assertEquals(first.reference(), again.reference(), "une double confirmation ne crée qu'une demande");
        mvc.perform(get("/credits/mine").with(HASSAN))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].channel").value("TELEGRAM"));
        assertEquals(1, tools.listMyCreditRequests(555L).requests().size());
    }

    @Test
    void statistiquesEtFiltreParPeriode() throws Exception {
        int id = depot(HASSAN);
        depot(IMANE);
        mvc.perform(put("/credits/" + id + "/decision").with(CONSEILLER).contentType(MediaType.APPLICATION_JSON)
                .content("{\"accepted\":false,\"reason\":\"Endettement\"}")).andExpect(status().isOk());
        mvc.perform(get("/credits/stats").with(CONSEILLER))
                .andExpect(jsonPath("$.pending").value(1))
                .andExpect(jsonPath("$.refused").value(1))
                .andExpect(jsonPath("$.averageMinutes").isNumber());
        mvc.perform(get("/credits/stats").param("to", "2020-01-01").with(CONSEILLER))
                .andExpect(jsonPath("$.total").value(0));
    }
}
