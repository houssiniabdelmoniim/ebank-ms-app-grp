package net.sahmi.creditservice.dtos;

public record TelegramLinkRequest(String code, Long chatId) {
}
