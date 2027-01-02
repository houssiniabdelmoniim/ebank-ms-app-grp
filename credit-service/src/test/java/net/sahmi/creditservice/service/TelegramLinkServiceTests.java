package net.sahmi.creditservice.service;

import net.sahmi.creditservice.entities.TelegramLinkCode;
import net.sahmi.creditservice.exceptions.TelegramLinkException;
import net.sahmi.creditservice.repository.TelegramLinkCodeRepository;
import net.sahmi.creditservice.repository.TelegramLinkRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static java.time.temporal.ChronoUnit.SECONDS;

@DataJpaTest
@Import(TelegramLinkService.class)
class TelegramLinkServiceTests {

    private static final long CHAT = 1001L;
    private static final long AUTRE_CHAT = 2002L;

    @Autowired
    private TelegramLinkService service;
    @Autowired
    private TelegramLinkCodeRepository codeRepository;
    @Autowired
    private TelegramLinkRepository linkRepository;

    @Test
    void creeUnCodeDeSixChiffresValableCinqMinutes() {
        TelegramLinkCode code = service.createCode("client1");

        assertThat(code.getCode()).matches("\\d{6}");
        assertThat(code.getExpiresAt()).isCloseTo(Instant.now().plusSeconds(300), within(10, SECONDS));
    }

    @Test
    void lieLeChatAuClientQuiADemandeLeCode() {
        String code = service.createCode("client1").getCode();

        service.link(" " + code + " ", CHAT);

        assertThat(service.findCustomerId(CHAT)).contains("client1");
        assertThat(service.findCustomerId(AUTRE_CHAT)).isEmpty();
    }

    @Test
    void refuseUnCodeDejaUtilise() {
        String code = service.createCode("client1").getCode();
        service.link(code, CHAT);

        assertCodeRefuse(code);
        assertThat(service.findCustomerId(CHAT)).contains("client1");
    }

    @Test
    void refuseUnCodeExpire() {
        codeRepository.saveAndFlush(TelegramLinkCode.builder()
                .code("123456").customerId("client1").expiresAt(Instant.now().minusSeconds(1)).build());

        assertCodeRefuse("123456");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "000000", "abc"})
    void refuseUnCodeInconnu(String code) {
        assertCodeRefuse(code);
    }

    @Test
    void remplaceLAncienCodeDuClient() {
        codeRepository.saveAndFlush(TelegramLinkCode.builder()
                .code("123456").customerId("client1").expiresAt(Instant.now().plusSeconds(60)).build());

        service.createCode("client1");

        assertThat(codeRepository.count()).isEqualTo(1);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(longs = {0, -100200300})
    void refuseUnGroupeSansConsommerLeCode(Long chatId) {
        String code = service.createCode("client1").getCode();

        assertThatThrownBy(() -> service.link(code, chatId))
                .isInstanceOf(TelegramLinkException.class).hasMessageContaining("privée");
        assertThat(codeRepository.existsByCode(code)).isTrue();
    }

    @Test
    void gardeUnSeulTelegramParClient() {
        service.link(service.createCode("client1").getCode(), CHAT);
        service.link(service.createCode("client1").getCode(), AUTRE_CHAT);

        assertThat(service.findCustomerId(CHAT)).isEmpty();
        assertThat(service.findCustomerId(AUTRE_CHAT)).contains("client1");
    }

    @Test
    void donneLeChatAuDernierClientLie() {
        service.link(service.createCode("client1").getCode(), CHAT);
        service.link(service.createCode("client2").getCode(), CHAT);

        assertThat(service.findCustomerId(CHAT)).contains("client2");
        assertThat(linkRepository.count()).isEqualTo(1);
    }

    private void assertCodeRefuse(String code) {
        assertThatThrownBy(() -> service.link(code, AUTRE_CHAT))
                .isInstanceOf(TelegramLinkException.class).hasMessage("Code invalide ou expiré");
        assertThat(service.findCustomerId(AUTRE_CHAT)).isEmpty();
    }

}
