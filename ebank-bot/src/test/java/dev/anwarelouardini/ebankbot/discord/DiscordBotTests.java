package dev.anwarelouardini.ebankbot.discord;

import dev.anwarelouardini.ebankbot.agents.EbankAIAgent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DiscordBotTests {

    private final EbankAIAgent agent = mock(EbankAIAgent.class);
    private final MessageReceivedEvent event = mock(MessageReceivedEvent.class, RETURNS_DEEP_STUBS);

    @Test
    void coupeUneReponseTropLongue() {
        when(event.getMessage().getContentRaw()).thenReturn("Bonjour");
        when(agent.chat(any(), any())).thenReturn("mot ".repeat(600));

        new DiscordBot(agent).perform(event);

        ArgumentCaptor<String> parts = ArgumentCaptor.forClass(String.class);
        verify(event.getChannel(), times(2)).sendMessage(parts.capture());
        assertThat(parts.getAllValues()).allMatch(part -> part.length() <= 2000);
    }

}
