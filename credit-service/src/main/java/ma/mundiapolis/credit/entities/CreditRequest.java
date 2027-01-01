package ma.mundiapolis.credit.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Une demande de crédit. Il n'y a pas de setter : seule la méthode decide() peut la modifier. */
@Entity
public class CreditRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String reference;
    @Column(nullable = false)
    private Long customerId;
    private String customerName;
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;
    private int durationMonths;
    @Enumerated(EnumType.STRING)
    private Channel channel;
    @Enumerated(EnumType.STRING)
    private CreditStatus status = CreditStatus.EN_ATTENTE;
    private LocalDateTime createdAt = LocalDateTime.now();
    private LocalDateTime decidedAt;
    private String decidedBy;
    @Column(length = 500)
    private String reason;
    // Clé donnée par le canal : la même confirmation envoyée deux fois ne crée qu'une demande
    @Column(unique = true)
    private String requestKey;
    // Empêche deux conseillers de décider en même temps
    @Version
    private Long version;

    public CreditRequest() {}

    public CreditRequest(String reference, Long customerId, String customerName, BigDecimal amount,
                         int durationMonths, Channel channel, String requestKey) {
        this.reference = reference;
        this.customerId = customerId;
        this.customerName = customerName;
        this.amount = amount;
        this.durationMonths = durationMonths;
        this.channel = channel;
        this.requestKey = requestKey;
    }

    public void decide(CreditStatus decision, String reason, String decidedBy) {
        this.status = decision;
        this.reason = reason;
        this.decidedBy = decidedBy;
        this.decidedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getReference() { return reference; }
    public Long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public BigDecimal getAmount() { return amount; }
    public int getDurationMonths() { return durationMonths; }
    public Channel getChannel() { return channel; }
    public CreditStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getDecidedAt() { return decidedAt; }
    public String getDecidedBy() { return decidedBy; }
    public String getReason() { return reason; }
}
