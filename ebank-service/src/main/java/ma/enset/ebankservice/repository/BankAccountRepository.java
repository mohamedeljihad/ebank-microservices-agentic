package ma.enset.ebankservice.repository;

import ma.enset.ebankservice.entities.BankAccount;
import ma.enset.ebankservice.enums.AccountType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import java.util.List;

/** Aussi exposé par Spring Data REST sur /api/bankAccounts. */
@RepositoryRestResource
public interface BankAccountRepository extends JpaRepository<BankAccount, String> {
    List<BankAccount> findByCustomerId(@Param("customerId") Long customerId);

    List<BankAccount> findByType(@Param("type") AccountType type);
}
