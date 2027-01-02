package dev.anwarelouardini.ebankservice.service;

import dev.anwarelouardini.ebankservice.entities.BankAccount;
import dev.anwarelouardini.ebankservice.feign.CustomerRestClient;
import dev.anwarelouardini.ebankservice.repository.BankAccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class BankAccountServiceTests {

    private final BankAccountRepository repository = mock(BankAccountRepository.class);
    private final BankAccountService service = new BankAccountService(repository, mock(CustomerRestClient.class));

    @Test
    void creeUnCompteValide() {
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));

        BankAccount created = service.save(account("SAVING-ACCOUNT", 0, 1L));

        assertThat(created.getId()).isNotBlank();
        assertThat(created.getCreatedAt()).isNotNull();
    }

    @ParameterizedTest
    @CsvSource({"AUTRE,100,1,type", ",100,1,type", "CURRENT-ACCOUNT,-1,1,balance", "CURRENT-ACCOUNT,NaN,1,balance", "CURRENT-ACCOUNT,100,,customerId"})
    void refuseUnCompteInvalide(String type, double balance, Long customerId, String field) {
        assertThatThrownBy(() -> service.save(account(type, balance, customerId)))
                .hasMessageContaining("400").hasMessageContaining(field);
        verifyNoInteractions(repository);
    }

    private BankAccount account(String type, double balance, Long customerId) {
        return BankAccount.builder().type(type).balance(balance).customerId(customerId).build();
    }

}
