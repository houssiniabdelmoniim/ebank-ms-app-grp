package net.sahmi.creditservice.mcp;

import net.sahmi.creditservice.entities.Channel;
import net.sahmi.creditservice.exceptions.TelegramLinkException;
import net.sahmi.creditservice.service.CreditService;
import net.sahmi.creditservice.service.TelegramLinkService;
import org.springframework.ai.mcp.annotation.McpMeta;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class CreditTools {

    // Ajouté par ebank-bot à l'appel de l'outil. Le modèle ne voit pas cette donnée et ne peut pas la choisir
    static final String CHAT_ID = "chatId";

    private final CreditService creditService;
    private final TelegramLinkService telegramLinkService;

    public CreditTools(CreditService creditService, TelegramLinkService telegramLinkService) {
        this.creditService = creditService;
        this.telegramLinkService = telegramLinkService;
    }

    @McpTool(name = "deposerDemandeCredit", description = "Dépose une demande de crédit pour le client qui parle au bot "
            + "sur Telegram et renvoie sa référence. Le dépôt est immédiat et ne peut pas être annulé : appeler cet outil "
            + "seulement après avoir montré un récapitulatif et reçu un OUI explicite.")
    public CreditToolResponse deposerDemandeCredit(
            @McpToolParam(description = "Montant demandé, entre 1000 et 1000000") BigDecimal montant,
            @McpToolParam(description = "Durée de remboursement en mois, entre 6 et 120") Integer dureeMois,
            McpMeta meta) {
        return CreditToolResponse.from(creditService.submit(customerId(meta), montant, dureeMois, Channel.TELEGRAM));
    }

    @McpTool(name = "suivreDemandesCredit", description = "Renvoie les demandes de crédit du client qui parle au bot sur "
            + "Telegram, la plus récente d'abord. Statuts : PENDING en attente, ACCEPTED acceptée, REFUSED refusée. "
            + "Le champ reason est le motif de la décision.")
    public List<CreditToolResponse> suivreDemandesCredit(McpMeta meta) {
        return creditService.findByCustomer(customerId(meta)).stream().map(CreditToolResponse::from).toList();
    }

    private String customerId(McpMeta meta) {
        if (meta.get(CHAT_ID) instanceof Number chatId) {
            return telegramLinkService.findCustomerId(chatId.longValue()).orElseThrow(this::notLinked);
        }
        throw notLinked();
    }

    private TelegramLinkException notLinked() {
        return new TelegramLinkException("Ce chat n'est pas lié à un client E-Bank. Le client doit se connecter au site, "
                + "ouvrir la page Lier mon Telegram, puis envoyer au bot sur Telegram : /lier suivi du code");
    }

}
