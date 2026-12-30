# EBank - Front-end Angular (partie 3)

Interface Angular 21 du projet micro-services : comptes, clients et chatbot (réponse en streaming).

## Lancer

1. Démarrer le backend dans cet ordre : discovery, customer-service, ebank-service, gateway, ebank-bot.
2. Dans ce dossier :

```bash
npm install
npm start
```

3. Ouvrir http://localhost:4200

## Adresses du backend

Elles sont toutes dans `src/environments/environment.ts`. Les noms en majuscules doivent être
ceux affichés dans Eureka (http://localhost:8761).

| Page | Adresse appelée |
| --- | --- |
| Comptes | `/EBANK-SERVICE/accounts` |
| Clients | `/CUSTOMER-SERVICE/customers` |
| Chatbot | `/EBANK-BOT/chatStream?query=...` |

## Organisation du code

- `model/` : structure des données (compte, client, état d'une requête)
- `accounts/`, `customers/`, `bot/` : les trois pages
- `services/loading-service.ts` : retient si une requête est en cours
- `interceptors/loading-interceptor.ts` : met à jour ce service à chaque requête HTTP
