package ma.mundiapolis.bot;

import ma.mundiapolis.bot.credit.CreditConversation;
import ma.mundiapolis.bot.credit.CreditTools;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Vérifie qu'aucune demande n'est envoyée sans confirmation. */
class CreditConversationTest {

    private final CreditTools tools = mock(CreditTools.class);
    private final CreditConversation conversation = new CreditConversation(tools);

    @BeforeEach
    void setUp() {
        when(tools.customerOf(5)).thenReturn(new CreditTools.Link(true, null, 1L, "Hassan Alami"));
        when(tools.customerOf(6)).thenReturn(new CreditTools.Link(false, "Non associé.", null, null));
        when(tools.submit(anyLong(), any(), anyInt(), anyString()))
                .thenReturn(new CreditTools.Submission(true, "ok", "CR-TEST"));
    }

    private String say(String text) {
        return conversation.handle(5, text).orElse("(agent)");
    }

    private void nothingSent() {
        verify(tools, never()).submit(anyLong(), any(), anyInt(), anyString());
    }

    @Test
    void demandeLeMontantPuisLaDureePuisLaConfirmation() {
        assertTrue(say("/credit").contains("montant"));
        assertTrue(say("50 000").contains("durée"));
        assertTrue(say("24").contains("50000 MAD"));
        nothingSent();
        assertTrue(say("oui").contains("CR-TEST"));
        verify(tools).submit(eq(5L), eq(new BigDecimal("50000")), eq(24), anyString());
    }

    @Test
    void comprendUnePhraseComplete() {
        String summary = say("Je voudrais un crédit de 30 000 MAD sur 2 ans");
        assertTrue(summary.contains("30000 MAD") && summary.contains("24 mois"), summary);
    }

    @Test
    void sansUnOuiExpliciteRienNEstEnvoye() {
        say("je veux un crédit de 30000 sur 24 mois");
        say("peut-être");
        say("d'accord");
        say("annuler");
        assertEquals("(agent)", say("oui"));
        nothingSent();
    }

    @Test
    void refuseUnCompteNonAssocie() {
        assertTrue(conversation.handle(6, "/credit").orElse("").contains("/lier"));
        nothingSent();
    }

    @Test
    void unNouvelEssaiUtiliseLaMemeCle() {
        when(tools.submit(anyLong(), any(), anyInt(), anyString()))
                .thenThrow(new IllegalStateException("panne"))
                .thenReturn(new CreditTools.Submission(true, "ok", "CR-TEST"));
        say("je veux un crédit de 30000 sur 24 mois");
        assertTrue(say("oui").contains("indisponible"));
        assertTrue(say("oui").contains("CR-TEST"));
        ArgumentCaptor<String> key = ArgumentCaptor.forClass(String.class);
        verify(tools, times(2)).submit(anyLong(), any(), anyInt(), key.capture());
        assertEquals(key.getAllValues().get(0), key.getAllValues().get(1));
    }

    @Test
    void lesAutresQuestionsVontALAgent() {
        assertEquals("(agent)", say("Quel est le solde de mon compte ?"));
    }
}
