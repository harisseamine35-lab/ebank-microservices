package ma.mundiapolis.bot.messaging;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import ma.mundiapolis.bot.agent.BankAgent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/** Client Telegram : demande les nouveaux messages à Telegram, puis envoie la réponse de l'agent. */
@Component
@ConditionalOnExpression("!'${telegram.token:}'.isBlank()")
public class TelegramBot {

    private static final Logger log = LoggerFactory.getLogger(TelegramBot.class);

    public record Updates(boolean ok, List<Update> result) {
    }

    public record Update(@JsonProperty("update_id") long id, Message message) {
    }

    public record Message(Chat chat, String text) {
    }

    public record Chat(long id) {
    }

    private final BankAgent agent;
    private final RestClient telegram;
    private volatile boolean running = true;
    private Thread thread;

    public TelegramBot(BankAgent agent, @Value("${telegram.token}") String token) {
        this.agent = agent;
        this.telegram = RestClient.create("https://api.telegram.org/bot" + token.strip());
    }

    @PostConstruct
    void start() {
        thread = new Thread(this::listen, "telegram-bot");
        thread.setDaemon(true);
        thread.start();
        log.info("Bot Telegram démarré");
    }

    @PreDestroy
    void stop() {
        running = false;
        thread.interrupt();
    }

    private void listen() {
        long offset = 0;
        while (running) {
            try {
                // Telegram garde la requête ouverte jusqu'à 25 secondes s'il n'y a aucun message
                Updates updates = telegram.get()
                        .uri("/getUpdates?timeout=25&offset={offset}", offset)
                        .retrieve()
                        .body(Updates.class);
                if (updates == null || updates.result() == null) continue;
                for (Update update : updates.result()) {
                    offset = update.id() + 1;
                    answer(update.message());
                }
            } catch (RuntimeException e) {
                if (!running) return;
                // Le détail de l'erreur contient l'adresse avec le token : on ne l'écrit pas
                log.warn("Telegram inaccessible ({}). Vérifiez le token et Internet.", e.getClass().getSimpleName());
                pause();
            }
        }
    }

    private void answer(Message message) {
        if (message == null || message.text() == null) return;
        long chatId = message.chat().id();
        String text = message.text().equals("/start")
                ? "Bonjour ! Posez-moi une question sur les clients ou les comptes."
                : agent.ask("telegram-" + chatId, message.text());
        for (String part : MessageSplitter.split(text, 4000)) {
            telegram.post()
                    .uri("/sendMessage")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("chat_id", chatId, "text", part))
                    .retrieve()
                    .toBodilessEntity();
        }
    }

    private void pause() {
        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            running = false;
        }
    }
}
