package ma.mundiapolis.statement.entities;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Relevé mensuel. La base refuse deux relevés pour le même compte et le même mois. */
@Entity
@Table(name = "statements", uniqueConstraints = @UniqueConstraint(columnNames = {"account_id", "period"}))
public class Statement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "account_id", nullable = false)
    private String accountId;
    // Mois au format 2026-12
    @Column(name = "period", nullable = false)
    private String month;
    private Long customerId;
    @Column(precision = 15, scale = 2)
    private BigDecimal openingBalance;
    @Column(precision = 15, scale = 2)
    private BigDecimal closingBalance;
    @Column(precision = 15, scale = 2)
    private BigDecimal totalDebits;
    @Column(precision = 15, scale = 2)
    private BigDecimal totalCredits;
    private LocalDateTime generatedAt;
    @ElementCollection(fetch = FetchType.EAGER)
    @OrderColumn(name = "position")
    private List<StatementLine> lines = new ArrayList<>();

    public Statement() {}

    public Statement(String accountId, String month, Long customerId, BigDecimal openingBalance,
                     BigDecimal closingBalance, BigDecimal totalDebits, BigDecimal totalCredits,
                     List<StatementLine> lines) {
        this.accountId = accountId;
        this.month = month;
        this.customerId = customerId;
        this.openingBalance = openingBalance;
        this.closingBalance = closingBalance;
        this.totalDebits = totalDebits;
        this.totalCredits = totalCredits;
        this.lines = new ArrayList<>(lines);
        this.generatedAt = LocalDateTime.now();
    }

    /** Relance du job : le relevé existant est mis à jour, aucun nouveau n'est créé. */
    public void updateFrom(Statement other) {
        openingBalance = other.openingBalance;
        closingBalance = other.closingBalance;
        totalDebits = other.totalDebits;
        totalCredits = other.totalCredits;
        generatedAt = other.generatedAt;
        lines.clear();
        lines.addAll(other.lines);
    }

    public Long getId() { return id; }
    public String getAccountId() { return accountId; }
    public String getMonth() { return month; }
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public Long getCustomerId() { return customerId; }
    public BigDecimal getOpeningBalance() { return openingBalance; }
    public BigDecimal getClosingBalance() { return closingBalance; }
    public BigDecimal getTotalDebits() { return totalDebits; }
    public BigDecimal getTotalCredits() { return totalCredits; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public List<StatementLine> getLines() { return lines; }
}
