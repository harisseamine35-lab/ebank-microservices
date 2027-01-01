# EBank - Front-end Angular

Interface Angular 21 du projet micro-services : connexion Keycloak, comptes, crédits, relevés, tableau de bord et chatbot.

## Lancer

1. Démarrer Docker et le backend (voir le README à la racine du projet).
2. Dans ce dossier :

```bash
npm install
npm start
```

3. Ouvrir http://localhost:4200

## Adresses du backend

Elles sont toutes dans `src/environments/environment.ts` et passent par la gateway (http://localhost:8888).

| Page | Adresse appelée |
| --- | --- |
| Comptes | `/accounts` |
| Mes crédits (client) | `/credits`, `/credits/mine`, `/credits/telegram` |
| Demandes de crédit (conseiller) | `/credits` |
| Tableau de bord (conseiller) | `/credits/stats`, `/analytics/operations` |
| Relevés | `/statements` |
| Clients | `/customers` |
| Chatbot | `/chat/stream?query=...` |

## Organisation du code

- `model/` : structure des données (compte, client, état d'une requête)
- `accounts/`, `customers/`, `credits/`, `requests/`, `dashboard/`, `statements/`, `bot/` : les pages
- `services/auth-service.ts` : connexion avec Keycloak
- `interceptors/auth-interceptor.ts` : ajoute le jeton à chaque requête
- `services/loading-service.ts` : retient si une requête est en cours
- `interceptors/loading-interceptor.ts` : met à jour ce service à chaque requête HTTP
