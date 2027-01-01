package ma.mundiapolis.ebank.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Une ligne de l'historique d'un compte. */
@Entity
@Table(name = "operations")
public class Operation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String accountId;
    @Enumerated(EnumType.STRING)
    private OperationType type;
    @Column(precision = 15, scale = 2)
    private BigDecimal amount;
    @Column(precision = 15, scale = 2)
    private BigDecimal balanceAfter;
    private String label;
    private LocalDateTime date;
    // false tant que l'événement n'a pas été accepté par Kafka
    private boolean published;

    public Operation() {}

    public Operation(String accountId, OperationType type, BigDecimal amount, BigDecimal balanceAfter,
                     String label, LocalDateTime date) {
        this.accountId = accountId;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.label = label;
        this.date = date;
    }

    public Long getId() { return id; }
    public String getAccountId() { return accountId; }
    public OperationType getType() { return type; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getBalanceAfter() { return balanceAfter; }
    public String getLabel() { return label; }
    public LocalDateTime getDate() { return date; }
    public void setPublished(boolean published) { this.published = published; }
    public boolean isPublished() { return published; }
}
