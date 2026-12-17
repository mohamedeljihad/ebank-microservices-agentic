package ma.enset.ebankservice.feign;

import ma.enset.ebankservice.model.Customer;
import org.springframework.hateoas.PagedModel;
import org.springframework.stereotype.Component;

import java.util.List;

/** Réponse de repli quand customer-service ne répond pas ou que le circuit est ouvert. */
@Component
public class CustomerRestClientFallback implements CustomerRestClient {

    @Override
    public Customer findCustomerById(Long id) {
        return new Customer(id, "Not Available", "Not Available");
    }

    @Override
    public PagedModel<Customer> allCustomers() {
        return PagedModel.of(List.of(), new PagedModel.PageMetadata(0, 0, 0));
    }
}
