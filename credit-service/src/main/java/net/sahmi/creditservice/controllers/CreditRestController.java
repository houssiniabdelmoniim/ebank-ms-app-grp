package net.sahmi.creditservice.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.sahmi.creditservice.dtos.CreditResponse;
import net.sahmi.creditservice.dtos.DecisionRequest;
import net.sahmi.creditservice.dtos.SubmitCreditRequest;
import net.sahmi.creditservice.entities.Channel;
import net.sahmi.creditservice.entities.CreditRequest;
import net.sahmi.creditservice.service.CreditService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/credits")
@Tag(name = "Demandes de crédit")
public class CreditRestController {

    private final CreditService creditService;

    public CreditRestController(CreditService creditService) {
        this.creditService = creditService;
    }

    // Le client est celui du token : il ne peut pas déposer pour quelqu'un d'autre
    @Operation(summary = "Déposer une demande", description = "Rôle CLIENT. Le client est celui du token.")
    @ApiResponse(responseCode = "201", description = "Demande enregistrée, au statut PENDING")
    @ApiResponse(responseCode = "400", description = "Montant ou durée invalide", content = @Content)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreditResponse submit(@RequestBody SubmitCreditRequest request, @AuthenticationPrincipal Jwt jwt) {
        return CreditResponse.from(creditService.submit(
                jwt.getSubject(), request.amount(), request.durationMonths(), Channel.ANGULAR));
    }

    @Operation(summary = "Lister mes demandes", description = "Rôle CLIENT. La plus récente en premier.")
    @GetMapping("/me")
    public List<CreditResponse> findMyCredits(@AuthenticationPrincipal Jwt jwt) {
        return toResponses(creditService.findByCustomer(jwt.getSubject()));
    }

    @Operation(summary = "Lister toutes les demandes", description = "Rôle CONSEILLER. La plus récente en premier.")
    @GetMapping
    public List<CreditResponse> findAll() {
        return toResponses(creditService.findAll());
    }

    // Un conseiller voit toutes les demandes, un client seulement les siennes
    @Operation(summary = "Lire une demande",
            description = "Rôle CONSEILLER, ou CLIENT pour ses propres demandes seulement.")
    @ApiResponse(responseCode = "200", description = "La demande")
    @ApiResponse(responseCode = "404", description = "Demande inconnue, ou demande d'un autre client", content = @Content)
    @GetMapping("/{reference}")
    public CreditResponse findOne(@PathVariable String reference, @AuthenticationPrincipal Jwt jwt,
                                  Authentication authentication) {
        boolean conseiller = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_CONSEILLER".equals(authority.getAuthority()));
        return CreditResponse.from(conseiller
                ? creditService.findByReference(reference)
                : creditService.findByReferenceForCustomer(reference, jwt.getSubject()));
    }

    @Operation(summary = "Accepter ou refuser une demande",
            description = "Rôle CONSEILLER. Une demande déjà traitée ne change plus.")
    @ApiResponse(responseCode = "200", description = "Décision enregistrée")
    @ApiResponse(responseCode = "400", description = "Statut ou motif invalide", content = @Content)
    @ApiResponse(responseCode = "404", description = "Demande inconnue", content = @Content)
    @ApiResponse(responseCode = "409", description = "Demande déjà traitée", content = @Content)
    @PutMapping("/{reference}/decision")
    public CreditResponse decide(@PathVariable String reference, @RequestBody DecisionRequest request) {
        return CreditResponse.from(creditService.decide(reference, request.status(), request.reason()));
    }

    private List<CreditResponse> toResponses(List<CreditRequest> creditRequests) {
        return creditRequests.stream().map(CreditResponse::from).toList();
    }

}
