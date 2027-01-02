package dev.anwarelouardini.ebankbot.agents;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.core.io.ClassPathResource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EbankAIAgentTests {
    private final List<Prompt> sentPrompts = new ArrayList<>();
    private EbankAIAgent agent;

    @BeforeEach
    void setUp() {
        ChatModel chatModel = prompt -> {
            sentPrompts.add(prompt);
            return new ChatResponse(List.of(new Generation(new AssistantMessage("Réponse"))));
        };
        agent = new EbankAIAgent(ChatClient.builder(chatModel), new BankTools(ToolCallbackProvider.from(List.of())),
                MessageWindowChatMemory.builder().build(), new ClassPathResource("prompts/system.md"));
    }

    @Test
    void envoieLesReglesDuPrompt() {
        agent.chat(new Prompt("Bonjour"), BankUser.unknown("web:client1"));

        assertThat(sentPrompts.getFirst().getSystemMessage().getText()).contains("Appelle donc un outil avant de répondre");
    }

    @Test
    void gardeLaMemoireDUneConversation() {
        agent.chat(new Prompt("Je parle de Ahmed"), BankUser.unknown("web:client1"));
        agent.chat(new Prompt("Quel est son solde ?"), BankUser.unknown("web:client1"));

        assertThat(sentPrompts.getLast().getContents()).contains("Je parle de Ahmed");
    }

    @Test
    void neMelangePasLesConversations() {
        agent.chat(new Prompt("Je parle de Ahmed"), BankUser.unknown("web:client1"));
        agent.chat(new Prompt("Quel est son solde ?"), BankUser.unknown("telegram:42"));

        assertThat(sentPrompts.getLast().getContents()).doesNotContain("Je parle de Ahmed");
    }

}
