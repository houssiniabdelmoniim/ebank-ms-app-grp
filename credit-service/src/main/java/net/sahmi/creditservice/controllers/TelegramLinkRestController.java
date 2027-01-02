package net.sahmi.creditservice.controllers;

import net.sahmi.creditservice.dtos.TelegramCodeResponse;
import net.sahmi.creditservice.dtos.TelegramLinkRequest;
import net.sahmi.creditservice.service.TelegramLinkService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/telegram")
public class TelegramLinkRestController {

    private final TelegramLinkService telegramLinkService;

    public TelegramLinkRestController(TelegramLinkService telegramLinkService) {
        this.telegramLinkService = telegramLinkService;
    }

    // Appelé depuis Angular par le client connecté
    @PostMapping("/code")
    @ResponseStatus(HttpStatus.CREATED)
    public TelegramCodeResponse createCode(@AuthenticationPrincipal Jwt jwt) {
        return TelegramCodeResponse.from(telegramLinkService.createCode(jwt.getSubject()));
    }

    // Appelé par ebank-bot quand l'utilisateur tape /lier ; le chatId vient de Telegram, pas du texte du chat
    @PostMapping("/link")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void link(@RequestBody TelegramLinkRequest request) {
        telegramLinkService.link(request.code(), request.chatId());
    }

}
