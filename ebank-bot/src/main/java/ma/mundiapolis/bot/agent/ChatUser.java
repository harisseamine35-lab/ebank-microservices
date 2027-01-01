package ma.mundiapolis.bot.agent;

/** Personne qui écrit au chatbot. customerId est vérifié par Keycloak ou par l'association Telegram. */
public record ChatUser(Long customerId, String name, boolean conseiller) {

    /** Personne non identifiée : aucune donnée bancaire ne lui est accessible. */
    public static final ChatUser INCONNU = new ChatUser(null, null, false);
}
