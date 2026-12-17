package ma.enset.ebankservice.feign;

import ma.enset.ebankservice.model.Customer;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CustomerRestClientFallbackTest {

    private final CustomerRestClientFallback fallback = new CustomerRestClientFallback();

    @Test
    void returnsPlaceholderCustomerWithRequestedId() {
        Customer customer = fallback.findCustomerById(7L);
        assertThat(customer.getId()).isEqualTo(7L);
        assertThat(customer.getName()).isEqualTo("Not Available");
    }

    @Test
    void returnsEmptyPage() {
        assertThat(fallback.allCustomers().getContent()).isEmpty();
    }
}
