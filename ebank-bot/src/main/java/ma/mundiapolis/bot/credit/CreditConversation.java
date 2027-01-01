package ma.mundiapolis.bot.credit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Dépôt et suivi d'une demande de crédit dans Telegram.
 * Le montant, la durée et la confirmation sont gérés par ce code, pas par le modèle IA :
 * rien n'est envoyé à credit-service avant que le client réponde OUI.
 */
@Component
public class CreditConversation {

    private static final Logger log = LoggerFactory.getLogger(CreditConversation.class);

    static final String AIDE = """
            Bonjour ! Voici ce que je peux faire :
            /lier CODE : associer votre compte E-Bank (code à créer dans votre espace Angular)
            /credit : déposer une demande de crédit
            /demandes : voir le statut de vos demandes
            /annuler : abandonner la demande en cours
            Vous pouvez aussi me poser une question sur vos comptes.""";

    private static final String NON_LIE =
            " Dans votre espace E-Bank, page « Mes crédits », créez un code puis envoyez-moi : /lier CODE";
    private static final String PANNE = "Le service de crédit est indisponible pour le moment. Réessayez plus tard.";

    private static final Duration EXPIRATION = Duration.ofMinutes(15);
    private static final Pattern DEMANDE = Pattern.compile(
            "^/credit\\b|\\b(veux|voudrais|souhaite|aimerais|demander|déposer|besoin|faire une demande)\\b.*\\b(crédit|credit|prêt|pret)\\b",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern SUIVI = Pattern.compile(
            "^/demandes\\b|\\b(statut|état|où en (est|sont)|suivi|suivre|voir)\\b.*\\b(demandes?|crédits?|credits?)\\b",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern NOMBRE = Pattern.compile("\\d[\\d\\s\\u00a0\\u202f]*(?:[.,]\\d{1,2})?");
    private static final Pattern DUREE = Pattern.compile("(\\d{1,3})\\s*(mois|ans?)\\b", Pattern.CASE_INSENSITIVE);

    /** Demande en préparation. Elle existe seulement ici, en mémoire. */
    private static final class Draft {
        BigDecimal amount;
        Integer months;
        final String key = UUID.randomUUID().toString();
        Instant lastMessage = Instant.now();
    }

    private final CreditTools tools;
    private final Map<Long, Draft> drafts = new ConcurrentHashMap<>();

    public CreditConversation(CreditTools tools) {
        this.tools = tools;
    }

    /** Renvoie une réponse si le message concerne le crédit, sinon rien : l'agent IA répondra. */
    public Optional<String> handle(long telegramId, String message) {
        String text = message.strip();
        try {
            String lower = text.toLowerCase();
            if (lower.equals("/start") || lower.equals("/aide")) return Optional.of(AIDE);
            if (lower.startsWith("/lier")) return Optional.of(link(telegramId, text.substring(5).strip()));

            Draft draft = drafts.get(telegramId);
            if (draft != null && draft.lastMessage.isBefore(Instant.now().minus(EXPIRATION))) {
                drafts.remove(telegramId);
                draft = null;
            }
            if (lower.equals("/annuler") || (draft != null && lower.matches("annuler|non"))) {
                return Optional.of(drafts.remove(telegramId) == null ? "Aucune demande en cours."
                        : "Demande abandonnée. Rien n'a été enregistré.");
            }
            if (SUIVI.matcher(text).find()) return Optional.of(list(telegramId));
            if (DEMANDE.matcher(text).find()) return Optional.of(start(telegramId, text));
            return draft == null ? Optional.empty() : Optional.of(next(telegramId, draft, text));
        } catch (RuntimeException e) {
            // La demande en préparation est gardée : le client peut répondre OUI de nouveau
            log.error("Échange avec credit-service impossible", e);
            return Optional.of(PANNE);
        }
    }

    private String link(long telegramId, String code) {
        if (code.isEmpty()) return "Envoyez /lier suivi de votre code." + NON_LIE;
        CreditTools.Link link = tools.link(code, telegramId);
        return link.success()
                ? "Compte associé. Bienvenue " + link.customerName() + " ! Envoyez /credit pour déposer une demande."
                : link.message();
    }

    private String start(long telegramId, String text) {
        CreditTools.Link link = tools.customerOf(telegramId);
        if (!link.success()) return link.message() + NON_LIE;
        Draft draft = new Draft();
        // Phrase complète : « je veux un crédit de 50 000 MAD sur 24 mois »
        draft.months = duration(text);
        draft.amount = amount(DUREE.matcher(text).replaceAll(" "));
        drafts.put(telegramId, draft);
        return question(draft);
    }

    private String next(long telegramId, Draft draft, String text) {
        draft.lastMessage = Instant.now();
        if (draft.amount == null) {
            draft.amount = amount(text);
        } else if (draft.months == null) {
            draft.months = text.matches("\\d{1,3}") ? Integer.valueOf(text) : duration(text);
        } else if (text.toLowerCase().matches("oui|confirmer|je confirme")) {
            return submit(telegramId, draft);
        }
        return question(draft);
    }

    /** Pose la prochaine question, ou récapitule si tout est connu. */
    private String question(Draft draft) {
        if (draft.amount == null) return "Quel montant souhaitez-vous, en MAD ? Exemple : 50000";
        if (draft.months == null) return "Sur quelle durée, en mois ? Exemple : 24";
        return """
                Récapitulatif de votre demande :
                Montant : %s MAD
                Durée : %d mois
                Répondez OUI pour confirmer ou ANNULER pour abandonner.""".formatted(money(draft.amount), draft.months);
    }

    private String submit(long telegramId, Draft draft) {
        // La clé reste la même en cas de nouvel essai : une seule demande sera créée
        CreditTools.Submission result = tools.submit(telegramId, draft.amount, draft.months, draft.key);
        drafts.remove(telegramId);
        return result.success()
                ? "Demande enregistrée. Votre référence : " + result.reference() + "\nStatut : En attente"
                : "Demande non enregistrée. " + result.message() + ". Envoyez /credit pour recommencer.";
    }

    private String list(long telegramId) {
        CreditTools.Credits credits = tools.list(telegramId);
        if (!credits.success()) return credits.message() + NON_LIE;
        if (credits.requests().isEmpty()) return "Vous n'avez aucune demande de crédit.";
        return "Vos demandes de crédit :\n" + credits.requests().stream()
                .map(c -> c.reference() + " : " + money(c.amount()) + " MAD sur " + c.durationMonths() + " mois, "
                        + status(c.status()) + (c.reason() == null ? "" : " (motif : " + c.reason() + ")"))
                .collect(Collectors.joining("\n"));
    }

    private static String status(String status) {
        return switch (status) {
            case "ACCEPTEE" -> "Acceptée";
            case "REFUSEE" -> "Refusée";
            default -> "En attente";
        };
    }

    private static BigDecimal amount(String text) {
        Matcher m = NOMBRE.matcher(text);
        return m.find() ? new BigDecimal(m.group().replaceAll("[\\s\\u00a0\\u202f]", "").replace(',', '.')) : null;
    }

    private static Integer duration(String text) {
        Matcher m = DUREE.matcher(text);
        if (!m.find()) return null;
        int value = Integer.parseInt(m.group(1));
        return m.group(2).toLowerCase().startsWith("an") ? value * 12 : value;
    }

    private static String money(BigDecimal amount) {
        return amount.stripTrailingZeros().toPlainString();
    }
}
