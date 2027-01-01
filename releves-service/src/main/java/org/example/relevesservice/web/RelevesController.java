package org.example.relevesservice.web;

import org.example.relevesservice.batch.RelevesJobLauncher;
import org.example.relevesservice.repository.ReleveRepository;
import org.example.relevesservice.security.CustomerDirectory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/releves")
public class RelevesController {
    private final ReleveRepository repository;
    private final RelevesJobLauncher launcher;
    private final CustomerDirectory customers;

    public RelevesController(ReleveRepository repository, RelevesJobLauncher launcher, CustomerDirectory customers) {
        this.repository = repository;
        this.launcher = launcher;
        this.customers = customers;
    }

    @GetMapping("/me")
    public List<ReleveResponse> myReleves(@AuthenticationPrincipal Jwt jwt) {
        return customers.customerIdOf(jwt.getSubject()).stream()
                .flatMap(id -> repository.findByCustomerIdOrderByStatementMonthDescAccountIdAsc(id).stream())
                .map(ReleveResponse::summary)
                .toList();
    }

    @GetMapping("/me/{id}")
    @Transactional(readOnly = true)
    public ReleveResponse myReleve(@PathVariable("id") Long id, @AuthenticationPrincipal Jwt jwt) {
        // Le relevé d'un autre client répond 404, comme un relevé inexistant
        return customers.customerIdOf(jwt.getSubject())
                .flatMap(customerId -> repository.findByIdAndCustomerId(id, customerId))
                .map(ReleveResponse::details)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Relevé introuvable"));
    }

    /** Lancement manuel. Sans paramètre : le mois précédent. */
    @PostMapping("/jobs")
    public ResponseEntity<RelevesJobLauncher.Result> launch(
            @RequestParam(name = "month", required = false) YearMonth month) {
        try {
            var result = launcher.run(month == null ? launcher.previousMonth() : month);
            boolean ok = "COMPLETED".equals(result.status());
            return ResponseEntity.status(ok ? HttpStatus.OK : HttpStatus.BAD_GATEWAY).body(result);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }
}
