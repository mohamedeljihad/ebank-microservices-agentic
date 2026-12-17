package ma.enset.customerservice.mcp;

import ma.enset.customerservice.entities.Customer;
import ma.enset.customerservice.repository.CustomerRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/** Étape 9 : opérations du service publiées comme outils MCP pour l'agent IA. */
@Component
public class CustomerTools {

    private final CustomerRepository customerRepository;

    public CustomerTools(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Tool(description = "Liste tous les clients (id, nom, e-mail)")
    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    @Tool(description = "Renvoie un client à partir de son identifiant")
    public Customer getCustomerById(@ToolParam(description = "Identifiant du client") Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Client " + id + " introuvable"));
    }

    @Tool(description = "Cherche les clients dont le nom contient un mot-clé")
    public List<Customer> searchCustomers(@ToolParam(description = "Mot-clé à chercher dans le nom") String keyword) {
        return customerRepository.findByNameContainsIgnoreCase(keyword);
    }

    @Tool(description = "Crée un nouveau client")
    public Customer addCustomer(@ToolParam(description = "Nom du client") String name,
                                @ToolParam(description = "E-mail du client") String email) {
        return customerRepository.save(Customer.builder().name(name).email(email).build());
    }
}
