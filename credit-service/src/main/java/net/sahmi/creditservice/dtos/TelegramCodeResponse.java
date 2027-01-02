package net.sahmi.creditservice.dtos;

import net.sahmi.creditservice.entities.TelegramLinkCode;

import java.time.Instant;

public record TelegramCodeResponse(String code, Instant expiresAt) {
    public static TelegramCodeResponse from(TelegramLinkCode linkCode) {
        return new TelegramCodeResponse(linkCode.getCode(), linkCode.getExpiresAt());
    }
}
