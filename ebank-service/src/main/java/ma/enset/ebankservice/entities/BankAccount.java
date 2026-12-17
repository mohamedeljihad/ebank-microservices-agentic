package ma.enset.ebankservice.entities;

import jakarta.persistence.*;
import lombok.*;
import ma.enset.ebankservice.enums.AccountType;
import ma.enset.ebankservice.model.Customer;

import java.time.LocalDate;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder @ToString
public class BankAccount {
    @Id
    private String accountId;
    private double balance;
    private String currency;
    private LocalDate createdAt;
    @Enumerated(EnumType.STRING)
    private AccountType type;
    private Long customerId;

    /** Rempli par OpenFeign, jamais stocké : le client vit dans customer-service. */
    @Transient
    private Customer customer;
}
