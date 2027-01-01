package ma.mundiapolis.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

/** Utilisateur connecté, lu dans le jeton signé par Keycloak. Rien ne vient du navigateur. */
public record CurrentUser(String username, String name, Long customerId, boolean conseiller) {

    public static CurrentUser of(Authentication authentication) {
        var jwt = ((JwtAuthenticationToken) authentication).getToken();
        Object id = jwt.getClaim("customerId");
        String name = jwt.getClaimAsString("name");
        return new CurrentUser(authentication.getName(),
                name == null ? authentication.getName() : name,
                id == null ? null : Long.valueOf(id.toString()),
                authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CONSEILLER")));
    }

    /** Un conseiller voit tout ; un client voit seulement ce qui lui appartient. */
    public void checkCanRead(Long ownerId) {
        if (!conseiller) checkOwns(ownerId);
    }

    public void checkOwns(Long ownerId) {
        if (customerId == null || !customerId.equals(ownerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé");
        }
    }
}
