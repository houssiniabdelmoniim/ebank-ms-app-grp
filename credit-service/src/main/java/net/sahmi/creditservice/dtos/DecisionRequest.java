package net.sahmi.creditservice.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import net.sahmi.creditservice.entities.CreditStatus;

public record DecisionRequest(
        @Schema(description = "ACCEPTED ou REFUSED", example = "ACCEPTED", allowableValues = {"ACCEPTED", "REFUSED"},
                requiredMode = Schema.RequiredMode.REQUIRED)
        CreditStatus status,
        @Schema(description = "Motif affichÃ© au client", example = "Dossier complet", maxLength = 2000,
                requiredMode = Schema.RequiredMode.REQUIRED)
        String reason) {
}
