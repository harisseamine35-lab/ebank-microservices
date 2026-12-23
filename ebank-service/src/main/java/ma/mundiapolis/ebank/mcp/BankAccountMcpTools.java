package ma.mundiapolis.ebank.mcp;

import ma.mundiapolis.ebank.dto.AccountDetails;
import ma.mundiapolis.ebank.services.BankAccountService;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** Fonctions du service rendues utilisables par un agent IA via MCP. */
@Component
public class BankAccountMcpTools {

    private final BankAccountService accountService;

    public BankAccountMcpTools(BankAccountService accountService) {
        this.accountService = accountService;
    }

    @McpTool(name = "listAccounts", description = "Liste tous les comptes bancaires avec leur solde et leur client",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public List<AccountDetails> listAccounts() {
        return accountService.findAll();
    }

    @McpTool(name = "getAccount", description = "Donne le solde et le client d'un compte",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public AccountDetails getAccount(
            @McpToolParam(description = "Numéro du compte, par exemple CC-1") String accountId) {
        return accountService.findById(accountId);
    }

    @McpTool(name = "getAccountsByCustomer", description = "Liste les comptes d'un client",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public List<AccountDetails> getAccountsByCustomer(
            @McpToolParam(description = "Identifiant du client, par exemple 1") Long customerId) {
        return accountService.findByCustomer(customerId);
    }

    @McpTool(name = "creditAccount", description = "Dépose de l'argent sur un compte")
    public AccountDetails creditAccount(
            @McpToolParam(description = "Numéro du compte") String accountId,
            @McpToolParam(description = "Montant positif en MAD") double amount) {
        return accountService.credit(accountId, BigDecimal.valueOf(amount));
    }

    @McpTool(name = "debitAccount", description = "Retire de l'argent d'un compte")
    public AccountDetails debitAccount(
            @McpToolParam(description = "Numéro du compte") String accountId,
            @McpToolParam(description = "Montant positif en MAD") double amount) {
        return accountService.debit(accountId, BigDecimal.valueOf(amount));
    }

    @McpTool(name = "transferMoney", description = "Fait un virement entre deux comptes")
    public String transferMoney(
            @McpToolParam(description = "Numéro du compte à débiter") String from,
            @McpToolParam(description = "Numéro du compte à créditer") String to,
            @McpToolParam(description = "Montant positif en MAD") double amount) {
        accountService.transfer(from, to, BigDecimal.valueOf(amount));
        return "Virement de " + amount + " MAD effectué de " + from + " vers " + to;
    }
}
