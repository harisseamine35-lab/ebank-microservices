package ma.mundiapolis.ebank.dto;

import ma.mundiapolis.ebank.entities.Operation;

import java.util.List;

/** Un compte et ses opérations d'un mois, de la plus ancienne à la plus récente. */
public record AccountMonth(String accountId, Long customerId, List<Operation> operations) {
}
