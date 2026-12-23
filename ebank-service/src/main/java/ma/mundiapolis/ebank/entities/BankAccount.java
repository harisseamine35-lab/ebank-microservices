package ma.mundiapolis.ebank.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

import java.math.BigDecimal;

@Entity
public class BankAccount {
    @Id
    private String id;
    @Enumerated(EnumType.STRING)
    private AccountType type;
    @Column(precision = 15, scale = 2)
    private BigDecimal balance;
    // Seul l'identifiant est stocké : le client appartient à customer-service
    private Long customerId;
    // Empêche deux opérations simultanées de s'écraser
    @Version
    private Long version;

    public BankAccount() {}

    public BankAccount(String id, AccountType type, BigDecimal balance, Long customerId) {
        this.id = id;
        this.type = type;
        this.balance = balance;
        this.customerId = customerId;
    }

    public String getId() { return id; }
    public AccountType getType() { return type; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
    public Long getCustomerId() { return customerId; }
}
