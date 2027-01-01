package ma.mundiapolis.statement.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Une opération copiée dans le relevé. */
@Embeddable
public class StatementLine {
    private LocalDateTime date;
    private String label;
    private String type;
    @Column(precision = 15, scale = 2)
    private BigDecimal amount;

    public StatementLine() {}

    public StatementLine(LocalDateTime date, String label, String type, BigDecimal amount) {
        this.date = date;
        this.label = label;
        this.type = type;
        this.amount = amount;
    }

    public LocalDateTime getDate() { return date; }
    public String getLabel() { return label; }
    public String getType() { return type; }
    public BigDecimal getAmount() { return amount; }
}
