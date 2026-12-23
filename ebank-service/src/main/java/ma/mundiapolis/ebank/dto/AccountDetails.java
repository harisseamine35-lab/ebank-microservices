package ma.mundiapolis.ebank.dto;

import ma.mundiapolis.ebank.entities.AccountType;

import java.math.BigDecimal;

public record AccountDetails(String id, AccountType type, BigDecimal balance, String currency, Customer customer) {
}
