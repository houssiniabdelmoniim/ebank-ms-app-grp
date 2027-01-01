package dev.anwarelouardini.ebankbot;

import com.zgamelogic.discord.components.DiscordBot;
import dev.anwarelouardini.ebankbot.telegram.TelegramBot;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class EbankBotApplicationTests {

    // Évite de se connecter à Telegram et à Discord pendant les tests
    @MockitoBean
    private TelegramBot telegramBot;
    @MockitoBean
    private DiscordBot discordBot;

    @Test
    void contextLoads() {
    }

}
