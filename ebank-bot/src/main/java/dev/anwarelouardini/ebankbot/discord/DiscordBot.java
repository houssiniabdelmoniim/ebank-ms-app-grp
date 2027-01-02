package dev.anwarelouardini.ebankbot.discord;

import com.zgamelogic.discord.annotations.DiscordController;
import com.zgamelogic.discord.annotations.DiscordMapping;
import dev.anwarelouardini.ebankbot.agents.BankUser;
import dev.anwarelouardini.ebankbot.agents.EbankAIAgent;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.utils.SplitUtil;
import net.dv8tion.jda.api.utils.SplitUtil.Strategy;
import org.springframework.ai.chat.prompt.Prompt;

@DiscordController
public class DiscordBot {

    private final EbankAIAgent ebankAIAgent;

    public DiscordBot(EbankAIAgent ebankAIAgent) {
        this.ebankAIAgent = ebankAIAgent;
    }

    @DiscordMapping
    public void perform(MessageReceivedEvent event) {
        if(event.getAuthor().isBot()) return;
        String query = event.getMessage().getContentRaw();
        String response = ebankAIAgent.chat(new Prompt(query), BankUser.unknown("discord:" + event.getChannel().getId()));
        // Discord refuse un message trop long : on l'envoie en plusieurs parties
        for (String part : SplitUtil.split(response, Message.MAX_CONTENT_LENGTH, Strategy.NEWLINE, Strategy.WHITESPACE, Strategy.ANYWHERE)) {
            event.getChannel().sendMessage(part).queue();
        }
    }
}
