package net.sahmi.creditservice.dtos;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

public record SubmitCreditRequest(
        @Schema(description = "Montant demandÃ©, avec deux dÃ©cimales au maximum", example = "50000",
                minimum = "1000", maximum = "1000000", requiredMode = Schema.RequiredMode.REQUIRED)
        BigDecimal amount,
        @Schema(description = "DurÃ©e en mois", example = "24",
                minimum = "6", maximum = "120", requiredMode = Schema.RequiredMode.REQUIRED)
        Integer durationMonths) {
}
