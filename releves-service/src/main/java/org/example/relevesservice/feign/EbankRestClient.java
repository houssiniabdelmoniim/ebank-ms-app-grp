package org.example.relevesservice.feign;

import org.example.relevesservice.model.Account;
import org.example.relevesservice.model.Operation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

// Pas de valeur de secours ici : si ebank-service ne répond pas, le job doit échouer
// plutôt qu'enregistrer des relevés faux.
@FeignClient(name = "ebank-service")
public interface EbankRestClient {

    @GetMapping("/accounts")
    List<Account> findAccounts();

    /** from au format AAAA-MM-JJ, inclus. */
    @GetMapping("/accounts/{id}/operations")
    List<Operation> findOperationsSince(@PathVariable("id") String id, @RequestParam("from") String from);
}
