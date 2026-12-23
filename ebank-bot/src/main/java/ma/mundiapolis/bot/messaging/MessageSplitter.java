package ma.mundiapolis.bot.messaging;

import java.util.ArrayList;
import java.util.List;

/** Discord limite un message à 2000 caractères et Telegram à 4096. */
public final class MessageSplitter {

    private MessageSplitter() {}

    public static List<String> split(String text, int max) {
        List<String> parts = new ArrayList<>();
        String rest = text.strip();
        while (rest.length() > max) {
            int cut = rest.lastIndexOf('\n', max);
            if (cut <= 0) cut = rest.lastIndexOf(' ', max);
            if (cut <= 0) cut = max;
            parts.add(rest.substring(0, cut));
            rest = rest.substring(cut).strip();
        }
        if (!rest.isEmpty()) parts.add(rest);
        return parts;
    }
}
