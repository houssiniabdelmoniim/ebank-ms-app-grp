package dev.anwarelouardini.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.nio.charset.StandardCharsets;

@Component
public class EbankAIAgent {
    // Pour communiquer avec n'importe quelle LLM
    private final ChatClient chatClient;
    private final BankTools bankTools;

    public EbankAIAgent(ChatClient.Builder chatClient, BankTools bankTools, ChatMemory chatMemory,
                        @Value("classpath:/prompts/system.md") Resource systemPrompt) {
        this.bankTools = bankTools;
        this.chatClient = chatClient
                .defaultSystem(systemPrompt, StandardCharsets.UTF_8)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    public String chat(Prompt prompt, BankUser user) {
        return request(prompt, user).call().content();
    }

    public Flux<String> chatStream(Prompt prompt, BankUser user) {
        return request(prompt, user).stream().content();
    }

    private ChatClient.ChatClientRequestSpec request(Prompt prompt, BankUser user) {
        return chatClient.prompt(prompt)
                .toolCallbacks(bankTools.forUser(user))
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, user.conversationId()));
    }
}
