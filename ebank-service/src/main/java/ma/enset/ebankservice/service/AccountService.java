package ma.enset.ebankservice.service;

import ma.enset.ebankservice.entities.BankAccount;
import ma.enset.ebankservice.enums.AccountType;
import ma.enset.ebankservice.feign.CustomerRestClient;
import ma.enset.ebankservice.repository.BankAccountRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

/** Assemble les comptes (base locale) et leurs clients (customer-service via OpenFeign). */
@Service
public class AccountService {

    private final BankAccountRepository bankAccountRepository;
    private final CustomerRestClient customerRestClient;

    public AccountService(BankAccountRepository bankAccountRepository, CustomerRestClient customerRestClient) {
        this.bankAccountRepository = bankAccountRepository;
        this.customerRestClient = customerRestClient;
    }

    public List<BankAccount> getAllAccounts() {
        return bankAccountRepository.findAll().stream().map(this::withCustomer).toList();
    }

    public BankAccount getAccount(String accountId) {
        return bankAccountRepository.findById(accountId).map(this::withCustomer)
                .orElseThrow(() -> new NoSuchElementException("Compte " + accountId + " introuvable"));
    }

    public List<BankAccount> getCustomerAccounts(Long customerId) {
        return bankAccountRepository.findByCustomerId(customerId).stream().map(this::withCustomer).toList();
    }

    public List<BankAccount> getAccountsByType(AccountType type) {
        return bankAccountRepository.findByType(type).stream().map(this::withCustomer).toList();
    }

    public double getCustomerBalance(Long customerId) {
        return bankAccountRepository.findByCustomerId(customerId).stream()
                .mapToDouble(BankAccount::getBalance).sum();
    }

    private BankAccount withCustomer(BankAccount account) {
        account.setCustomer(customerRestClient.findCustomerById(account.getCustomerId()));
        return account;
    }
}
