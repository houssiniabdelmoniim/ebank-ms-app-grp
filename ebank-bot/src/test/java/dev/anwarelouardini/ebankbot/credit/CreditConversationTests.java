package dev.anwarelouardini.ebankbot.credit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CreditConversationTests {
    private static final long CHAT = 42;

    private final FakeCreditClient client = new FakeCreditClient();
    private final MovingClock clock = new MovingClock();
    private final CreditConversation conversation = new CreditConversation(client, clock);

    private String say(String message) {
        return conversation.reply(CHAT, message).orElse("(assistant)");
    }

    private void reachSummary() {
        say("/credit");
        say("50000");
        say("24");
    }

    @Test
    void deposeApresUnOuiEtDonneLaReference() {
        assertThat(say("/credit")).contains("Quel montant");
        assertThat(say("50 000")).contains("Sur combien de mois");
        assertThat(say("24 mois")).contains("Récapitulatif", "50 000", "24 mois");
        assertThat(client.submitted).isEmpty();

        assertThat(say("oui")).contains("CR-1");
        assertThat(client.submitted).containsExactly("42 50000 24");
    }

    @Test
    void unDeuxiemeOuiNeDeposeRien() {
        reachSummary();
        say("OUI");

        assertThat(say("OUI")).isEqualTo("(assistant)");
        assertThat(client.submitted).hasSize(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"ok", "oui mais 60000", "d'accord", "24"})
    void seulOuiConfirme(String answer) {
        reachSummary();

        assertThat(say(answer)).contains("Rien n'est déposé");
        assertThat(client.submitted).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"NON", "/annuler"})
    void unAbandonNeDeposeRien(String answer) {
        reachSummary();

        assertThat(say(answer)).contains("Rien n'a été déposé");
        assertThat(say("OUI")).isEqualTo("(assistant)");
        assertThat(client.submitted).isEmpty();
    }

    @Test
    void uneDemandeOublieeExpire() {
        reachSummary();
        clock.now = clock.now.plus(CreditConversation.EXPIRY).plusSeconds(1);

        assertThat(say("OUI")).contains("expiré");
        assertThat(client.submitted).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"999", "1000001", "beaucoup", "-5000", "50.000", "1e5"})
    void refuseUnMontantInvalide(String amount) {
        say("/credit");

        assertThat(say(amount)).contains("Envoyez seulement un montant");
    }

    @ParameterizedTest
    @ValueSource(strings = {"5", "121", "deux ans"})
    void refuseUneDureeInvalide(String months) {
        say("/credit");
        say("50000,50");

        assertThat(say(months)).contains("Envoyez seulement une durée");
    }

    @Test
    void unChatNonLieNeCommencePas() {
        client.linked = false;

        assertThat(say("/credit")).contains("/lier");
        assertThat(say("50000")).isEqualTo("(assistant)");
    }

    @Test
    void lieLeChatAvecLeCode() {
        assertThat(say("/lier")).contains("suivi du code");
        assertThat(say("/lier@EbankBot 012345")).contains("est lié");
        assertThat(client.links).containsExactly("012345 42");
        assertThat(conversation.reply(-7, "/lier 012345").orElseThrow()).contains("conversation privée");
    }

    @Test
    void deuxChatsNeSeMelangentPas() {
        reachSummary();

        assertThat(conversation.reply(43, "OUI")).isEmpty();
        assertThat(client.submitted).isEmpty();
    }

    @Test
    void demandeDeVerifierQuandLeDepotNEstPasConfirme() {
        reachSummary();
        client.down = true;

        assertThat(say("OUI")).contains("Vérifiez avec /suivi");
    }

    @Test
    void suitLesDemandes() {
        assertThat(say("/suivi")).contains("aucune demande");

        client.credits.add(new CreditSummary("CR-9", new BigDecimal("50000.00"), 24, "REFUSED", "Revenus insuffisants"));
        assertThat(say("/suivi")).contains("CR-9 : refusée", "50 000 sur 24 mois", "Motif : Revenus insuffisants");
    }

    @Test
    void laisseLesAutresMessagesALAssistant() {
        assertThat(say("Bonjour")).isEqualTo("(assistant)");
    }

    private static class FakeCreditClient implements CreditClient {
        final List<String> submitted = new ArrayList<>();
        final List<String> links = new ArrayList<>();
        final List<CreditSummary> credits = new ArrayList<>();
        boolean linked = true;
        boolean down = false;

        @Override
        public void link(String code, long chatId) {
            links.add(code + " " + chatId);
        }

        @Override
        public CreditSummary submit(long chatId, BigDecimal amount, int durationMonths) {
            if (down) throw new IllegalStateException("credit-service est arrêté");
            submitted.add(chatId + " " + amount + " " + durationMonths);
            return new CreditSummary("CR-1", amount, durationMonths, "PENDING", null);
        }

        @Override
        public List<CreditSummary> findAll(long chatId) {
            if (!linked) throw new ChatNotLinkedException();
            return credits;
        }
    }

    private static class MovingClock extends Clock {
        Instant now = Instant.parse("2027-01-02T10:00:00Z");

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }
    }
}
