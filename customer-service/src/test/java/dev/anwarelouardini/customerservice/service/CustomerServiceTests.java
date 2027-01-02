package dev.anwarelouardini.customerservice.service;

import dev.anwarelouardini.customerservice.entities.Customer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class CustomerServiceTests {

    @Autowired
    private CustomerService customerService;

    @Test
    void neRemplacePasUnClientExistant() {
        Customer ahmed = customerService.save(Customer.builder().name("Ahmed").email("ahmed@mail.com").build());

        Customer created = customerService.save(Customer.builder().id(ahmed.getId()).name("Pirate").build());

        assertThat(created.getId()).isNotEqualTo(ahmed.getId());
        assertThat(customerService.findById(ahmed.getId()).getName()).isEqualTo("Ahmed");
    }

}
