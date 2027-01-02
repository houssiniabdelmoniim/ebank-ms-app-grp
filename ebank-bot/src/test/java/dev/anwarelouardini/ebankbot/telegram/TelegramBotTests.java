package dev.anwarelouardini.ebankbot.telegram;

import dev.anwarelouardini.ebankbot.agents.EbankAIAgent;
import dev.anwarelouardini.ebankbot.credit.CreditConversation;
import org.junit.jupiter.api.Test;
import org.telegram.telegrambots.meta.api.methods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Chat;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class TelegramBotTests {

    private final EbankAIAgent agent = mock(EbankAIAgent.class);
    private final CreditConversation credit = mock(CreditConversation.class);
    private final List<String> sent = new ArrayList<>();
    // Garde les messages au lieu de les envoyer à Telegram
    private final TelegramBot bot = new TelegramBot(agent, credit) {
        @Override
        public <T extends Serializable, M extends BotApiMethod<T>> T execute(M method) {
            if (method instanceof SendMessage message) sent.add(message.getText());
            return null;
        }
    };

    @Test
    void repondAUnMessageSansTexte() {
        bot.onUpdateReceived(message(42, null));

        assertThat(sent).containsExactly("Je lis seulement le texte et les photos.");
        verifyNoInteractions(agent);
    }

    @Test
    void previentLUtilisateurQuandLAssistantEchoue() {
        when(agent.chat(any(), any())).thenThrow(new IllegalStateException("panne"));

        bot.onUpdateReceived(message(42, "Bonjour"));

        assertThat(sent).singleElement().asString().contains("indisponible").doesNotContain("panne");
    }

    @Test
    void coupeUneReponseTropLongue() {
        when(agent.chat(any(), any())).thenReturn("mot ".repeat(1500));

        bot.onUpdateReceived(message(42, "Bonjour"));

        assertThat(sent).hasSize(2).allMatch(part -> part.length() <= 4096);
    }

    private Update message(long chatId, String text) {
        Message message = new Message();
        message.setChat(new Chat(chatId, "private"));
        message.setText(text);
        Update update = new Update();
        update.setMessage(message);
        return update;
    }

}
