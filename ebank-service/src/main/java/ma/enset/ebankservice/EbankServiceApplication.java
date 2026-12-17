package ma.enset.ebankservice;

import ma.enset.ebankservice.entities.BankAccount;
import ma.enset.ebankservice.enums.AccountType;
import ma.enset.ebankservice.feign.CustomerRestClient;
import ma.enset.ebankservice.model.Customer;
import ma.enset.ebankservice.repository.BankAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.time.LocalDate;
import java.util.Collection;
import java.util.UUID;

/** Partie 1 : le micro-service des comptes bancaires. */
@SpringBootApplication
@EnableFeignClients
public class EbankServiceApplication {

    private static final Logger log = LoggerFactory.getLogger(EbankServiceApplication.class);
    private static final int MAX_ATTEMPTS = 12;

    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    /**
     * Crée un compte courant et un compte épargne par client. customer-service peut démarrer après,
     * et Eureka met quelques secondes à le connaître : on réessaie 12 fois, toutes les 5 s, dans un thread
     * séparé pour ne pas bloquer le démarrage.
     */
    @Bean
    CommandLineRunner start(BankAccountRepository bankAccountRepository, CustomerRestClient customerRestClient) {
        return args -> new Thread(() -> {
            for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
                Collection<Customer> customers = customerRestClient.allCustomers().getContent();
                if (!customers.isEmpty()) {
                    customers.forEach(customer -> {
                        bankAccountRepository.save(account(customer, AccountType.CURRENT_ACCOUNT));
                        bankAccountRepository.save(account(customer, AccountType.SAVING_ACCOUNT));
                    });
                    log.info("{} comptes créés pour {} clients", bankAccountRepository.count(), customers.size());
                    return;
                }
                log.warn("customer-service indisponible (tentative {}/{}), nouvel essai dans 5 s", attempt, MAX_ATTEMPTS);
                try {
                    Thread.sleep(5000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
            log.error("Aucun compte créé : customer-service injoignable");
        }, "accounts-initializer").start();
    }

    private static BankAccount account(Customer customer, AccountType type) {
        return BankAccount.builder()
                .accountId(UUID.randomUUID().toString())
                .customerId(customer.getId())
                .type(type)
                .currency("MAD")
                .balance(Math.round(1000 + Math.random() * 90000))
                .createdAt(LocalDate.now())
                .build();
    }
}
