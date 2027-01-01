package ma.mundiapolis.bot.messaging;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import ma.mundiapolis.bot.agent.BankAgent;
import ma.mundiapolis.bot.agent.ChatUser;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Client Discord : répond aux messages privés et aux messages qui mentionnent le bot.
 * Un compte Discord n'est associé à aucun client : le bot ne donne donc aucune donnée bancaire.
 */
@Component
@ConditionalOnExpression("!'${discord.token:}'.isBlank()")
public class DiscordBot extends ListenerAdapter {

    private static final Logger log = LoggerFactory.getLogger(DiscordBot.class);

    private final BankAgent agent;
    private final String token;
    // L'agent peut être lent : on ne bloque pas la connexion à Discord
    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private JDA jda;

    public DiscordBot(BankAgent agent, @Value("${discord.token}") String token) {
        this.agent = agent;
        this.token = token.strip();
    }

    @PostConstruct
    void start() {
        try {
            jda = JDABuilder.createLight(token, GatewayIntent.GUILD_MESSAGES, GatewayIntent.DIRECT_MESSAGES)
                    .addEventListeners(this)
                    .build();
            log.info("Bot Discord démarré");
        } catch (RuntimeException e) {
            log.error("Bot Discord non démarré ({}). Vérifiez le token.", e.getClass().getSimpleName());
        }
    }

    @PreDestroy
    void stop() {
        executor.shutdownNow();
        if (jda != null) jda.shutdown();
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) return;
        var self = event.getJDA().getSelfUser();
        if (event.isFromGuild() && !event.getMessage().getMentions().isMentioned(self)) return;

        String question = event.getMessage().getContentRaw()
                .replaceAll("<@!?" + self.getId() + ">", "").strip();
        if (question.isEmpty()) return;

        event.getChannel().sendTyping().queue();
        executor.submit(() -> {
            String id = "discord-" + event.getChannel().getId() + "-" + event.getAuthor().getId();
            for (String part : MessageSplitter.split(agent.ask(ChatUser.INCONNU, id, question), 1900)) {
                event.getChannel().sendMessage(part).queue();
            }
        });
    }
}
