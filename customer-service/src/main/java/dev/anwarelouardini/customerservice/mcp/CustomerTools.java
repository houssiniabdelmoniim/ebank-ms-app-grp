package dev.anwarelouardini.customerservice.mcp;

import dev.anwarelouardini.customerservice.entities.Customer;
import dev.anwarelouardini.customerservice.service.CustomerService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CustomerTools {
    private final CustomerService customerService;

    public CustomerTools(CustomerService customerService) {
        this.customerService = customerService;
    }

    @McpTool(name = "listerClients", description = "Renvoie tous les clients de la banque avec leur id, leur nom et leur email. "
            + "Sert aussi à retrouver l'id d'un client à partir de son nom.")
    public List<Customer> listerClients() {
        return customerService.findAll();
    }

    @McpTool(name = "trouverClient", description = "Renvoie le nom et l'email d'un client à partir de son id.")
    public Customer trouverClient(@McpToolParam(description = "Id numérique du client, par exemple 1") Long id) {
        return customerService.findById(id);
    }

    @McpTool(name = "creerClient", description = "Enregistre un nouveau client et renvoie le client créé avec son id. "
            + "L'enregistrement est immédiat.")
    public Customer creerClient(
            @McpToolParam(description = "Nom du client") String nom,
            @McpToolParam(description = "Adresse email du client") String email) {
        return customerService.save(Customer.builder().name(nom).email(email).build());
    }

}
