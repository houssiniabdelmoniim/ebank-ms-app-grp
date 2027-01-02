package dev.anwarelouardini.ebankbot.credit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Le parcours de demande de crédit sur Telegram : montant, durée, récapitulatif, puis OUI.
 * Il est géré ici et non par le modèle d'IA : rien n'est déposé sans un OUI explicite.
 */
@Component
public class CreditConversation {
    static final Duration EXPIRY = Duration.ofMinutes(10);

    private static final Logger log = LoggerFactory.getLogger(CreditConversation.class);
    // Mêmes limites que credit-service, qui les contrôle toujours de son côté
    private static final BigDecimal MIN_AMOUNT = new BigDecimal("1000");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000");
    private static final int MIN_MONTHS = 6;
    private static final int MAX_MONTHS = 120;
    private static final Pattern AMOUNT = Pattern.compile("\\d{1,9}([.,]\\d{1,2})?");
    private static final Pattern MONTHS = Pattern.compile("(\\d{1,3})(mois)?");

    private static final String HELP = """
            Voici ce que je peux faire pour votre crédit :
            /lier suivi du code : lier ce chat à votre compte E-Bank
            /credit : déposer une demande de crédit
            /suivi : voir vos demandes et leur statut
            /annuler : abandonner la demande en cours""";

    // Le montant et la durée restent vides tant que le client ne les a pas donnés
    private record Draft(BigDecimal amount, Integer months, Instant updatedAt) {
    }

    private final Map<Long, Draft> drafts = new ConcurrentHashMap<>();
    private final CreditClient creditClient;
    private final Clock clock;

    @Autowired
    public CreditConversation(CreditClient creditClient) {
        this(creditClient, Clock.systemUTC());
    }

    CreditConversation(CreditClient creditClient, Clock clock) {
        this.creditClient = creditClient;
        this.clock = clock;
    }

    /** La réponse à envoyer, ou vide si le message ne concerne pas le crédit et revient à l'assistant. */
    public Optional<String> reply(long chatId, String message) {
        String text = message.strip();
        String[] words = text.split("\\s+", 2);
        // Telegram peut ajouter le nom du bot : /credit@MonBot
        String command = words[0].toLowerCase(Locale.ROOT).replaceFirst("@.*", "");
        String argument = words.length > 1 ? words[1].strip() : "";

        try {
            return switch (command) {
                case "/start", "/aide" -> Optional.of(HELP);
                case "/lier" -> Optional.of(link(chatId, argument));
                case "/credit" -> Optional.of(start(chatId));
                case "/suivi" -> Optional.of(follow(chatId));
                case "/annuler" -> Optional.of(cancel(chatId));
                default -> continueDraft(chatId, text);
            };
        } catch (CreditRefusedException e) {
            return Optional.of(e.getMessage());
        } catch (RuntimeException e) {
            log.error("Le parcours de crédit a échoué", e);
            return Optional.of("Le service de crédit est indisponible pour le moment. Réessayez dans un instant.");
        }
    }

    private String link(long chatId, String code) {
        if (chatId <= 0) return "La liaison se fait dans une conversation privée avec moi.";
        if (code.isEmpty()) return "Envoyez /lier suivi du code affiché sur la page Telegram du site E-Bank.";
        creditClient.link(code, chatId);
        return "Votre compte E-Bank est lié à ce chat. Envoyez /credit pour déposer une demande.";
    }

    private String start(long chatId) {
        drafts.remove(chatId);
        // Échoue tout de suite si le chat n'est pas lié, plutôt qu'après toutes les questions
        creditClient.findAll(chatId);
        drafts.put(chatId, new Draft(null, null, clock.instant()));
        return "Quel montant souhaitez-vous ? Entre " + format(MIN_AMOUNT) + " et " + format(MAX_AMOUNT) + ".";
    }

    private String cancel(long chatId) {
        return drafts.remove(chatId) == null
                ? "Vous n'avez pas de demande en cours."
                : "Demande abandonnée. Rien n'a été déposé.";
    }

    private Optional<String> continueDraft(long chatId, String text) {
        Draft draft = drafts.get(chatId);
        if (draft == null) return Optional.empty();
        if (draft.updatedAt().plus(EXPIRY).isBefore(clock.instant())) {
            drafts.remove(chatId);
            return Optional.of("Votre demande en cours a expiré et rien n'a été déposé. Envoyez /credit pour recommencer.");
        }
        if (draft.amount() == null) return Optional.of(readAmount(chatId, text));
        if (draft.months() == null) return Optional.of(readMonths(chatId, draft, text));
        return Optional.of(confirm(chatId, draft, text));
    }

    private String readAmount(long chatId, String text) {
        // \h couvre aussi les espaces insécables
        String value = text.replaceAll("\\h", "");
        BigDecimal amount = AMOUNT.matcher(value).matches() ? new BigDecimal(value.replace(',', '.')) : null;
        if (amount == null || amount.compareTo(MIN_AMOUNT) < 0 || amount.compareTo(MAX_AMOUNT) > 0) {
            return "Envoyez seulement un montant entre " + format(MIN_AMOUNT) + " et " + format(MAX_AMOUNT)
                    + ", par exemple 50000. Ou /annuler.";
        }
        drafts.put(chatId, new Draft(amount, null, clock.instant()));
        return "Sur combien de mois ? Entre " + MIN_MONTHS + " et " + MAX_MONTHS + ".";
    }

    private String readMonths(long chatId, Draft draft, String text) {
        var matcher = MONTHS.matcher(text.replaceAll("\\h", "").toLowerCase(Locale.ROOT));
        int months = matcher.matches() ? Integer.parseInt(matcher.group(1)) : 0;
        if (months < MIN_MONTHS || months > MAX_MONTHS) {
            return "Envoyez seulement une durée entre " + MIN_MONTHS + " et " + MAX_MONTHS
                    + " mois, par exemple 24. Ou /annuler.";
        }
        drafts.put(chatId, new Draft(draft.amount(), months, clock.instant()));
        return """
                Récapitulatif de votre demande :
                Montant : %s
                Durée : %d mois

                Répondez OUI pour la déposer, ou NON pour abandonner.""".formatted(format(draft.amount()), months);
    }

    private String confirm(long chatId, Draft draft, String text) {
        if (text.equalsIgnoreCase("NON")) return cancel(chatId);
        if (!text.equalsIgnoreCase("OUI")) {
            return "Rien n'est déposé pour l'instant. Répondez OUI pour déposer la demande, ou NON pour abandonner.";
        }
        // Retiré avant l'appel : un deuxième OUI ne peut pas déposer la demande deux fois
        if (!drafts.remove(chatId, draft)) return "Cette demande est déjà en cours de dépôt.";
        try {
            CreditSummary credit = creditClient.submit(chatId, draft.amount(), draft.months());
            return "Votre demande est déposée. Sa référence est " + credit.reference()
                    + ".\nEnvoyez /suivi pour voir son statut.";
        } catch (CreditRefusedException e) {
            throw e;
        } catch (RuntimeException e) {
            log.error("Le dépôt n'a pas été confirmé", e);
            // La demande a pu être enregistrée avant l'erreur
            return "Je n'ai pas reçu la confirmation du dépôt. Vérifiez avec /suivi avant de recommencer.";
        }
    }

    private String follow(long chatId) {
        List<CreditSummary> credits = creditClient.findAll(chatId);
        if (credits.isEmpty()) return "Vous n'avez aucune demande de crédit. Envoyez /credit pour en déposer une.";
        return credits.stream().limit(10).map(this::describe).collect(Collectors.joining("\n\n", "Vos demandes de crédit :\n\n", ""));
    }

    private String describe(CreditSummary credit) {
        String status = switch (credit.status()) {
            case "ACCEPTED" -> "acceptée";
            case "REFUSED" -> "refusée";
            default -> "en attente";
        };
        String line = "%s : %s\n%s sur %d mois".formatted(credit.reference(), status, format(credit.amount()), credit.durationMonths());
        return credit.reason() == null || credit.reason().isBlank() ? line : line + "\nMotif : " + credit.reason();
    }

    private static String format(BigDecimal amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.FRANCE);
        symbols.setGroupingSeparator(' ');
        return new DecimalFormat("#,##0.##", symbols).format(amount);
    }
}
