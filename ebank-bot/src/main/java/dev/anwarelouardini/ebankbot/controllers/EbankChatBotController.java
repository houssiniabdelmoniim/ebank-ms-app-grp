package dev.anwarelouardini.ebankbot.controllers;

import dev.anwarelouardini.ebankbot.agents.EbankAIAgent;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
public class EbankChatBotController {
    private final EbankAIAgent ebankAIAgent;

    public EbankChatBotController(EbankAIAgent ebankAIAgent) {
        this.ebankAIAgent = ebankAIAgent;
    }

    @GetMapping(value = "/chat", produces = "text/plain;charset=UTF-8")
    public String chat(
            @RequestParam(name = "query", defaultValue = "Bonjour") String query,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ebankAIAgent.chat(new Prompt(query), conversationId(jwt));
    }

    @GetMapping(value = "/chatStream", produces = "text/plain;charset=UTF-8")
    public Flux<String> chatStream(
            @RequestParam(name = "query", defaultValue = "Bonjour") String query,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return ebankAIAgent.chatStream(new Prompt(query), conversationId(jwt));
    }

    private String conversationId(Jwt jwt) {
        return "web:" + jwt.getSubject();
    }
}
