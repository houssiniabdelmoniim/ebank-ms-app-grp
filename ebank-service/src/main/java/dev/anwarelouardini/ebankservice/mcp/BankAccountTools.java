package dev.anwarelouardini.ebankservice.mcp;

import dev.anwarelouardini.ebankservice.entities.BankAccount;
import dev.anwarelouardini.ebankservice.service.BankAccountService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BankAccountTools {
    private final BankAccountService bankAccountService;

    public BankAccountTools(BankAccountService bankAccountService) {
        this.bankAccountService = bankAccountService;
    }

    @McpTool(name = "listerComptes", description = "Renvoie tous les comptes bancaires de tous les clients. "
            + "Pour les comptes d'un seul client, utiliser listerComptesDuClient.")
    public List<BankAccount> listerComptes() {
        return bankAccountService.findAll();
    }

    @McpTool(name = "listerComptesDuClient", description = "Renvoie les comptes bancaires d'un seul client, avec leur type et leur solde.")
    public List<BankAccount> listerComptesDuClient(@McpToolParam(description = "Id numérique du client, par exemple 1") Long clientId) {
        return bankAccountService.findByCustomer(clientId);
    }

    @McpTool(name = "calculerSoldeTotal", description = "Renvoie la somme exacte des soldes de tous les comptes d'un client.")
    public double calculerSoldeTotal(@McpToolParam(description = "Id numérique du client, par exemple 1") Long clientId) {
        return bankAccountService.getTotalBalance(clientId);
    }

    @McpTool(name = "trouverCompte", description = "Renvoie un compte bancaire à partir de son id, avec le nom et l'email de son propriétaire.")
    public BankAccount trouverCompte(@McpToolParam(description = "Id du compte, par exemple CPT-1-1") String id) {
        return bankAccountService.findById(id);
    }

    @McpTool(name = "creerCompte", description = "Ouvre un nouveau compte bancaire pour un client existant et renvoie le compte créé. "
            + "L'ouverture est immédiate.")
    public BankAccount creerCompte(
            @McpToolParam(description = "CURRENT-ACCOUNT pour un compte courant, SAVING-ACCOUNT pour un compte épargne") String type,
            @McpToolParam(description = "Solde de départ") double solde,
            @McpToolParam(description = "Id numérique du client propriétaire") Long clientId) {
        return bankAccountService.save(BankAccount.builder().type(type).balance(solde).customerId(clientId).build());
    }

}
