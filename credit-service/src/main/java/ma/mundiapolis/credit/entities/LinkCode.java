package ma.mundiapolis.credit.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

/** Code temporaire, utilisable une seule fois, créé depuis la session Angular du client. */
@Entity
public class LinkCode {
    @Id
    private String code;
    private Long customerId;
    private String customerName;
    private LocalDateTime expiresAt;

    public LinkCode() {}

    public LinkCode(String code, Long customerId, String customerName, LocalDateTime expiresAt) {
        this.code = code;
        this.customerId = customerId;
        this.customerName = customerName;
        this.expiresAt = expiresAt;
    }

    public String getCode() { return code; }
    public Long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
}
