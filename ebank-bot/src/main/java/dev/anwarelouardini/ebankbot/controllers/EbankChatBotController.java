package dev.anwarelouardini.ebankbot.controllers;

import dev.anwarelouardini.ebankbot.agents.BankUser;
import dev.anwarelouardini.ebankbot.agents.EbankAIAgent;
import dev.anwarelouardini.ebankbot.security.CustomerDirectory;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
public class EbankChatBotController {
    private final EbankAIAgent ebankAIAgent;
    private final CustomerDirectory customers;

    public EbankChatBotController(EbankAIAgent ebankAIAgent, CustomerDirectory customers) {
        this.ebankAIAgent = ebankAIAgent;
        this.customers = customers;
    }

    @GetMapping(value = "/chat", produces = "text/plain;charset=UTF-8")
    public String chat(
            @RequestParam(name = "query", defaultValue = "Bonjour") String query,
            Authentication user
    ) {
        return ebankAIAgent.chat(new Prompt(query), bankUser(user));
    }

    @GetMapping(value = "/chatStream", produces = "text/plain;charset=UTF-8")
    public Flux<String> chatStream(
            @RequestParam(name = "query", defaultValue = "Bonjour") String query,
            Authentication user
    ) {
        return ebankAIAgent.chatStream(new Prompt(query), bankUser(user));
    }

    private BankUser bankUser(Authentication user) {
        String conversationId = "web:" + user.getName();
        boolean advisor = user.getAuthorities().stream().anyMatch(role -> "ROLE_CONSEILLER".equals(role.getAuthority()));
        if (advisor) return BankUser.advisor(conversationId);
        return customers.customerIdOf(user.getName())
                .map(customerId -> BankUser.customer(conversationId, customerId))
                .orElseGet(() -> BankUser.unknown(conversationId));
    }
}
