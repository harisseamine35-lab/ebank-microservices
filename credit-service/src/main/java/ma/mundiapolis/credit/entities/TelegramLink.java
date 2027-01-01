package ma.mundiapolis.credit.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Compte Telegram associé à un client vérifié par Keycloak. */
@Entity
public class TelegramLink {
    @Id
    private Long telegramId;
    private Long customerId;
    private String customerName;

    public TelegramLink() {}

    public TelegramLink(Long telegramId, Long customerId, String customerName) {
        this.telegramId = telegramId;
        this.customerId = customerId;
        this.customerName = customerName;
    }

    public Long getTelegramId() { return telegramId; }
    public Long getCustomerId() { return customerId; }
    public String getCustomerName() { return customerName; }
}
