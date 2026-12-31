package ma.mundiapolis.ebank.dto;

import ma.mundiapolis.ebank.entities.AccountType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AccountDetails(String id, AccountType type, BigDecimal balance, String currency,
                             LocalDate createdAt, Customer customer) {
}
