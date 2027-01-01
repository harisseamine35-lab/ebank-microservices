package ma.mundiapolis.bot;

import ma.mundiapolis.bot.agent.BankAgent;
import ma.mundiapolis.bot.agent.ChatUser;
import ma.mundiapolis.bot.messaging.MessageSplitter;
import ma.mundiapolis.bot.web.ChatRestController;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import reactor.core.publisher.Flux;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Ces tests n'ont besoin ni du modèle IA ni des autres services. */
class EbankBotTest {

    private static final JwtAuthenticationToken HASSAN = new JwtAuthenticationToken(
            Jwt.withTokenValue("t").header("alg", "none").claim("customerId", 1).claim("name", "Hassan Alami").build(),
            AuthorityUtils.createAuthorityList("ROLE_CLIENT"), "hassan");
    private static final ChatUser CLIENT = new ChatUser(1L, "Hassan Alami", false);

    private final BankAgent agent = mock(BankAgent.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new ChatRestController(agent, mock(ToolCallbackProvider.class))).build();

    @Test
    void renvoieLaReponseDeLAgent() throws Exception {
        when(agent.ask(CLIENT, "rest-hassan-42", "Bonjour")).thenReturn("Salut");
        mvc.perform(post("/chat").principal(HASSAN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"conversationId\":\"42\",\"message\":\"Bonjour\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("Salut"));
    }

    @Test
    void refuseUnMessageVide() throws Exception {
        mvc.perform(post("/chat").principal(HASSAN).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void envoieLaReponseEnStreaming() throws Exception {
        when(agent.askStream(CLIENT, "web-hassan-7", "Bonjour")).thenReturn(Flux.just("Sa", "lut"));
        var result = mvc.perform(get("/chat/stream").principal(HASSAN)
                .param("query", "Bonjour").param("conversationId", "7")).andReturn();
        mvc.perform(asyncDispatch(result))
                .andExpect(status().isOk())
                .andExpect(content().string("Salut"));
    }

    @Test
    void decoupeLesMessagesTropLongs() {
        List<String> parts = MessageSplitter.split("mot ".repeat(1000), 1900);
        assertEquals(3, parts.size());
        assertTrue(parts.stream().allMatch(p -> p.length() <= 1900));
    }
}
