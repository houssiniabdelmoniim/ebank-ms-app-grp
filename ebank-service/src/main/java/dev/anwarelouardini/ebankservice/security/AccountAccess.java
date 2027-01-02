package dev.anwarelouardini.ebankservice.security;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;

@Component
public class AccountAccess {
    private static final Set<String> ALL_ACCOUNTS_ROLES = Set.of("ROLE_CONSEILLER", "ROLE_SERVICE");

    private final CustomerDirectory customers;

    public AccountAccess(CustomerDirectory customers) {
        this.customers = customers;
    }

    public boolean seesAllAccounts(Authentication user) {
        return user.getAuthorities().stream().anyMatch(role -> ALL_ACCOUNTS_ROLES.contains(role.getAuthority()));
    }

    public Optional<Long> customerIdOf(Authentication user) {
        return customers.customerIdOf(user.getName());
    }

    public boolean canRead(Authentication user, Long customerId) {
        return seesAllAccounts(user) || customerIdOf(user).filter(id -> id.equals(customerId)).isPresent();
    }

}
