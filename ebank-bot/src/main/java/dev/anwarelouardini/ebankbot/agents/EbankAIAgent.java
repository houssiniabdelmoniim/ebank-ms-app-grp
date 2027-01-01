package dev.anwarelouardini.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.nio.charset.StandardCharsets;

@Component
public class EbankAIAgent {
    // Pour communiquer avec n'importe quelle LLM
    private final ChatClient chatClient;

    public EbankAIAgent(ChatClient.Builder chatClient, ToolCallbackProvider tools, ChatMemory chatMemory,
                        @Value("classpath:/prompts/system.md") Resource systemPrompt) {
        this.chatClient = chatClient
                .defaultSystem(systemPrompt, StandardCharsets.UTF_8)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .defaultTools(tools)
                .build();
    }

    public String chat(Prompt prompt, String conversationId) {
        return request(prompt, conversationId).call().content();
    }

    public Flux<String> chatStream(Prompt prompt, String conversationId) {
        return request(prompt, conversationId).stream().content();
    }

    private ChatClient.ChatClientRequestSpec request(Prompt prompt, String conversationId) {
        return chatClient.prompt(prompt)
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, conversationId));
    }
}
