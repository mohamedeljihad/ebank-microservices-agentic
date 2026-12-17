package ma.enset.ebankservice.mcp;

import ma.enset.ebankservice.entities.BankAccount;
import ma.enset.ebankservice.enums.AccountType;
import ma.enset.ebankservice.service.AccountService;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/** Partie 2 : les opérations sur les comptes publiées comme outils MCP. */
@Component
public class AccountMcpTools {

    private final AccountService accountService;

    public AccountMcpTools(AccountService accountService) {
        this.accountService = accountService;
    }

    @Tool(description = "Liste tous les comptes bancaires avec leur solde, leur type et leur client")
    public List<BankAccount> getAllAccounts() {
        return accountService.getAllAccounts();
    }

    @Tool(description = "Renvoie un compte bancaire à partir de son identifiant")
    public BankAccount getAccountById(@ToolParam(description = "Identifiant du compte (UUID)") String accountId) {
        return accountService.getAccount(accountId);
    }

    @Tool(description = "Liste les comptes d'un client")
    public List<BankAccount> getAccountsByCustomer(@ToolParam(description = "Identifiant du client") Long customerId) {
        return accountService.getCustomerAccounts(customerId);
    }

    @Tool(description = "Liste les comptes d'un type : CURRENT_ACCOUNT (courant) ou SAVING_ACCOUNT (épargne)")
    public List<BankAccount> getAccountsByType(@ToolParam(description = "CURRENT_ACCOUNT ou SAVING_ACCOUNT") AccountType type) {
        return accountService.getAccountsByType(type);
    }

    @Tool(description = "Calcule le solde total de tous les comptes d'un client")
    public double getCustomerTotalBalance(@ToolParam(description = "Identifiant du client") Long customerId) {
        return accountService.getCustomerBalance(customerId);
    }
}
