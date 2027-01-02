package net.sahmi.creditservice.dtos;

import net.sahmi.creditservice.entities.CreditStatus;

public record DecisionRequest(CreditStatus status, String reason) {
}
