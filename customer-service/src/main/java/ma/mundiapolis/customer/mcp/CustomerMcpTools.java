package ma.mundiapolis.customer.mcp;

import ma.mundiapolis.customer.entities.Customer;
import ma.mundiapolis.customer.services.CustomerService;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/** Fonctions du service rendues utilisables par un agent IA via MCP. */
@Component
public class CustomerMcpTools {

    private final CustomerService customerService;

    public CustomerMcpTools(CustomerService customerService) {
        this.customerService = customerService;
    }

    @McpTool(name = "listCustomers", description = "Liste tous les clients de la banque",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public List<Customer> listCustomers() {
        return customerService.findAll();
    }

    @McpTool(name = "getCustomer", description = "Donne un client à partir de son identifiant",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public Customer getCustomer(
            @McpToolParam(description = "Identifiant du client, par exemple 1") Long id) {
        return customerService.findById(id);
    }

    @McpTool(name = "searchCustomers",
            description = "Cherche des clients par nom. À utiliser pour trouver l'identifiant d'un client",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, destructiveHint = false, openWorldHint = false))
    public List<Customer> searchCustomers(
            @McpToolParam(description = "Nom ou partie du nom") String keyword) {
        return customerService.search(keyword);
    }

    @McpTool(name = "createCustomer", description = "Crée un nouveau client")
    public Customer createCustomer(
            @McpToolParam(description = "Nom complet") String name,
            @McpToolParam(description = "Adresse email") String email) {
        return customerService.create(name, email);
    }
}
