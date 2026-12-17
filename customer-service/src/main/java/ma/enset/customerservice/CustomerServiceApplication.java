package ma.enset.customerservice;

import ma.enset.customerservice.entities.Customer;
import ma.enset.customerservice.repository.CustomerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;

/** Partie 1 : le micro-service qui gère les clients de la banque. */
@SpringBootApplication
public class CustomerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CustomerServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner start(CustomerRepository customerRepository) {
        return args -> {
            List.of("Mohammed", "Imane", "Yassine", "Hanane").forEach(name ->
                    customerRepository.save(Customer.builder()
                            .name(name).email(name.toLowerCase() + "@gmail.com").build()));
            customerRepository.findAll().forEach(c -> System.out.println(c.getId() + " " + c.getName()));
        };
    }
}
