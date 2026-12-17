package ma.enset.ebankservice.web;

import io.swagger.v3.oas.annotations.Operation;
import ma.enset.ebankservice.entities.BankAccount;
import ma.enset.ebankservice.service.AccountService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/** API des comptes, testable dans Swagger UI (http://localhost:8082/swagger-ui.html). */
@RestController
@RequestMapping("/accounts")
public class AccountRestController {

    private final AccountService accountService;

    public AccountRestController(AccountService accountService) {
        this.accountService = accountService;
    }

    @Operation(summary = "Tous les comptes, avec leur client")
    @GetMapping
    public List<BankAccount> accounts() {
        return accountService.getAllAccounts();
    }

    @Operation(summary = "Un compte par son identifiant")
    @GetMapping("/{accountId}")
    public BankAccount account(@PathVariable String accountId) {
        return accountService.getAccount(accountId);
    }

    @Operation(summary = "Les comptes d'un client")
    @GetMapping("/customer/{customerId}")
    public List<BankAccount> customerAccounts(@PathVariable Long customerId) {
        return accountService.getCustomerAccounts(customerId);
    }

    @Operation(summary = "Le solde total d'un client")
    @GetMapping("/customer/{customerId}/balance")
    public Map<String, Object> customerBalance(@PathVariable Long customerId) {
        return Map.of("customerId", customerId, "totalBalance", accountService.getCustomerBalance(customerId));
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> notFound(NoSuchElementException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
    }
}
