package ma.mundiapolis.security;

import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;

/** Jeton propre au micro-service (client_credentials). Il est gardé en mémoire et renouvelé à l'expiration. */
public class ServiceToken {

    private final OAuth2AuthorizedClientManager manager;

    ServiceToken(OAuth2AuthorizedClientManager manager) {
        this.manager = manager;
    }

    public String value() {
        var client = manager.authorize(OAuth2AuthorizeRequest
                .withClientRegistrationId("service").principal("service").build());
        if (client == null) throw new IllegalStateException("Keycloak n'a pas délivré de jeton");
        return client.getAccessToken().getTokenValue();
    }
}
