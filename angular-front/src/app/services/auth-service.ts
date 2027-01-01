import { Injectable, signal } from '@angular/core';
import Keycloak from 'keycloak-js';
import { environment } from '../../environments/environment';

// Connexion avec Keycloak (OpenID Connect). Angular ne voit jamais le mot de passe.
@Injectable({ providedIn: 'root' })
export class AuthService {
  private keycloak = new Keycloak(environment.keycloak);
  readonly name = signal('');
  readonly error = signal(false);

  // Appelée avant l'affichage de l'application : redirige vers Keycloak si besoin
  async init(): Promise<void> {
    try {
      await this.keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });
      this.name.set(this.keycloak.tokenParsed?.['name'] ?? '');
    } catch {
      this.error.set(true);
    }
  }

  // Sert seulement à choisir le menu : les vrais contrôles sont faits par le serveur
  hasRole(role: 'CLIENT' | 'CONSEILLER'): boolean {
    return this.keycloak.hasRealmRole(role);
  }

  // Renvoie un jeton valide, renouvelé s'il expire dans moins de 30 secondes
  async token(): Promise<string | undefined> {
    if (!this.keycloak.authenticated) return undefined;
    try {
      await this.keycloak.updateToken(30);
    } catch {
      await this.keycloak.login();
    }
    return this.keycloak.token;
  }

  logout() {
    this.keycloak.logout({ redirectUri: window.location.origin + '/' });
  }
}
