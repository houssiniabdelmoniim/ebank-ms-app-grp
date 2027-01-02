package net.sahmi.creditservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.sahmi.creditservice.dtos.TelegramCodeResponse;
import net.sahmi.creditservice.dtos.TelegramLinkRequest;
import net.sahmi.creditservice.service.TelegramLinkService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/telegram")
@Tag(name = "Liaison Telegram")
public class TelegramLinkRestController {

    private final TelegramLinkService telegramLinkService;

    public TelegramLinkRestController(TelegramLinkService telegramLinkService) {
        this.telegramLinkService = telegramLinkService;
    }

    // Appelé depuis Angular par le client connecté
    @Operation(summary = "Obtenir un code de liaison",
            description = "Rôle CLIENT. 6 chiffres, valables 5 minutes, utilisables une seule fois.")
    @PostMapping("/code")
    @ResponseStatus(HttpStatus.CREATED)
    public TelegramCodeResponse createCode(@AuthenticationPrincipal Jwt jwt) {
        return TelegramCodeResponse.from(telegramLinkService.createCode(jwt.getSubject()));
    }

    // Appelé par ebank-bot quand l'utilisateur tape /lier ; le chatId vient de Telegram, pas du texte du chat
    @Operation(summary = "Lier un chat Telegram au client du code",
            description = "Rôle SERVICE. Appelé par ebank-bot quand l'utilisateur tape /lier.")
    @ApiResponse(responseCode = "204", description = "Chat lié au client")
    @ApiResponse(responseCode = "400", description = "Code faux, expiré ou déjà utilisé", content = @Content)
    @PostMapping("/link")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void link(@RequestBody TelegramLinkRequest request) {
        telegramLinkService.link(request.code(), request.chatId());
    }

}
