package ma.enset.ebankservice.feign;

import ma.enset.ebankservice.model.Customer;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.hateoas.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client REST déclaratif vers customer-service (adresse résolue par Eureka).
 * Chaque méthode est protégée par un circuit breaker Resilience4J ; en cas d'échec,
 * {@link CustomerRestClientFallback} répond à la place.
 */
@FeignClient(name = "customer-service", fallback = CustomerRestClientFallback.class)
public interface CustomerRestClient {

    @GetMapping("/api/customers/{id}")
    Customer findCustomerById(@PathVariable("id") Long id);

    @GetMapping("/api/customers")
    PagedModel<Customer> allCustomers();
}
