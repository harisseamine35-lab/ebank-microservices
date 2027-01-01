# E-Bank : micro-services et agent IA

- **Réalisé par :** Haress El Mostafa Amine
- **Encadrant :** Pr. Mohamed YOUSSFI
- **Technologies :** Java 17, Spring Boot 3.5, Spring Cloud 2025.0, Spring AI 1.1, MCP, H2, Angular 21

## 1. Objectif

- **Partie 1 :** gérer des clients et leurs comptes bancaires avec des micro-services.
- **Partie 2 :** ajouter un chatbot qui utilise ces micro-services grâce à MCP, accessible par REST, Telegram et Discord.
- **Partie 3 :** créer une interface Angular pour les comptes, les clients et le chatbot.

## 2. Architecture

```
 REST      Telegram      Discord
   \          |            /
    \         |           /
     +--- ebank-bot (8084) ------> Modèle IA (Ollama ou OpenAI)
              |
              |  MCP
       +------+----------------+
       |                       |
customer-service  <-------  ebank-service
    (8081)       OpenFeign      (8082)

angular-front (4200)     : interface web, passe par la gateway
gateway-service (8888)   : adresse unique pour les clients REST et Angular
discovery-service (8761) : annuaire Eureka
```

| Service | Port | Rôle |
|---|---|---|
| `discovery-service` | 8761 | Annuaire : chaque service y enregistre son adresse |
| `gateway-service` | 8888 | Dirige `/customers`, `/accounts` et `/chat` vers le bon service |
| `customer-service` | 8081 | Clients : base H2, API REST, outils MCP |
| `ebank-service` | 8082 | Comptes : base H2, API REST, outils MCP |
| `ebank-bot` | 8084 | Agent IA : client MCP, REST, Telegram, Discord |
| `angular-front` | 4200 | Interface web Angular |

## 3. Lancer le projet

### 3.1 Préparer le modèle IA

Par défaut, le chatbot utilise Ollama, gratuit et installé sur le PC :

```bash
ollama pull qwen2.5:3b
```

Pour utiliser OpenAI, définir ces variables d'environnement sur `ebank-bot` :

| Variable | Valeur |
|---|---|
| `AI_BASE_URL` | `https://api.openai.com` |
| `AI_API_KEY` | votre clé (à garder secrète, jamais dans le code) |
| `AI_MODEL` | `gpt-4o-mini` |

### 3.2 Démarrer les services, dans cet ordre

1. `DiscoveryServiceApplication`
2. `CustomerServiceApplication`
3. `EbankServiceApplication`
4. `GatewayServiceApplication`
5. `EbankBotApplication`

`ebank-bot` doit démarrer après les deux services métier, car il s'y connecte au démarrage. Eureka peut mettre une trentaine de secondes à diffuser les adresses.

### 3.3 Démarrer l'interface Angular

Avec Node.js 22 ou plus :

```bash
cd angular-front
npm install
npm start
```

Ouvrir http://localhost:4200.

## 4. Partie 1 : les micro-services

- **OpenFeign :** `ebank-service` stocke seulement l'identifiant du client. `CustomerRestClient` demande le reste à `customer-service`.
- **Circuit breaker (Resilience4j) :** si `customer-service` est arrêté, `CustomerLookup` renvoie un client « Non disponible ». Les comptes restent consultables.
- **Eureka :** les services s'appellent par leur nom, sans adresse écrite dans le code.
- **Gateway :** les clients REST utilisent une seule adresse, `http://localhost:8888`.
- **Virement :** le débit et le crédit sont dans une même transaction. Si l'un échoue, l'autre est annulé.

| Test | Adresse | Résultat attendu |
|---|---|---|
| Services enregistrés | http://localhost:8761 | 4 services affichés (Eureka ne s'affiche pas lui-même) |
| Clients | http://localhost:8888/customers | 3 clients |
| Compte et client | http://localhost:8888/accounts/CC-1 | Compte de Hassan Alami |
| Swagger clients | http://localhost:8081/swagger-ui/index.html | API des clients |
| Swagger comptes | http://localhost:8082/swagger-ui/index.html | API des comptes |
| Postman | Importer `ebank.postman_collection.json` | 12 requêtes prêtes |
| Panne | Arrêter `customer-service`, puis ouvrir `/accounts/CC-1` | Client « Non disponible » |

**Services enregistrés dans Eureka**

![Eureka](screenshots/01-eureka.png)

**API de customer-service et liste des clients**

![Swagger clients](screenshots/02-swagger-clients.png)
![Liste des clients](screenshots/02-swagger-clients-resultat.png)

**API de ebank-service et compte CC-1 : le client vient de customer-service, grâce à OpenFeign**

![Swagger comptes](screenshots/03-swagger-comptes.png)
![Compte CC-1](screenshots/03-swagger-comptes-resultat.png)

**Même requête avec customer-service arrêté : le circuit breaker renvoie « Non disponible »**

![Circuit breaker](screenshots/04-circuit-breaker.png)

**Requête envoyée avec Postman, en passant par la gateway**

![Requête dans Postman](screenshots/14-postman.png)

## 5. Partie 2 : l'agent IA

### 5.1 Exposer les micro-services avec MCP

MCP est un protocole qui permet à une IA de découvrir et d'appeler des fonctions. L'annotation `@McpTool` transforme une méthode Java en outil, publié sur `/mcp`.

| Service | Outils |
|---|---|
| `customer-service` | `listCustomers`, `getCustomer`, `searchCustomers`, `createCustomer` |
| `ebank-service` | `listAccounts`, `getAccount`, `getAccountsByCustomer`, `creditAccount`, `debitAccount`, `transferMoney` |

### 5.2 Tester avec un client MCP

```bash
npx @modelcontextprotocol/inspector --config mcp-inspector.json
```

Activer un service avec son interrupteur, ouvrir **Tools**, choisir un outil, puis cliquer sur **Execute Tool**.

![Outils MCP de customer-service](screenshots/06-mcp-clients.png)

![Outils MCP de ebank-service](screenshots/07-mcp-comptes.png)

### 5.3 L'agent

`BankAgent` réunit quatre éléments : le modèle IA, des instructions, les outils MCP et une mémoire par conversation. Exemple avec « Quels sont les comptes de Hassan ? » :

1. Le modèle appelle `searchCustomers("Hassan")` et obtient l'identifiant 1.
2. Il appelle `getAccountsByCustomer(1)`.
3. Il écrit la réponse à partir des données reçues.

### 5.4 Client REST

- `GET http://localhost:8084/chat/tools` affiche les 10 outils reçus. Ce test n'utilise pas le modèle IA.
- `POST http://localhost:8084/chat` avec `{"conversationId":"1","message":"Quels sont les comptes de Hassan ?"}`.
- Swagger : http://localhost:8084/swagger-ui/index.html

![API du chatbot](screenshots/05-swagger-chatbot.png)
![Outils MCP reçus par le chatbot](screenshots/05-swagger-chatbot-resultat.png)

**Réponse du chatbot : il retrouve les deux comptes de Hassan Alami avec les outils MCP**

![Chatbot en REST](screenshots/08-chatbot-rest.png)

### 5.5 Client Telegram

1. Dans Telegram, ouvrir **@BotFather**, envoyer `/newbot` et suivre les étapes.
2. Copier le token dans la variable d'environnement `TELEGRAM_TOKEN` de `ebank-bot`.
3. Redémarrer `ebank-bot` et écrire au bot.

![Conversation Telegram](screenshots/09-telegram.png)

### 5.6 Client Discord

1. Sur https://discord.com/developers/applications, créer une application, puis ouvrir **Bot** et copier le token.
2. Le mettre dans la variable d'environnement `DISCORD_TOKEN` de `ebank-bot`.
3. Dans **OAuth2**, cocher `bot`, puis les permissions `View Channels` et `Send Messages`. Ouvrir le lien généré pour inviter le bot sur un serveur.
4. Redémarrer `ebank-bot`. Sur le serveur, mentionner le bot : `@bot Quel est le solde de CC-1 ?`

![Conversation Discord](screenshots/10-discord.png)

Les tokens sont des secrets : ne pas les écrire dans le code ni les publier sur GitHub.

## 6. Partie 3 : l'interface Angular

- **CORS :** Angular (port 4200) et la gateway (port 8888) sont deux origines différentes. La gateway autorise seulement `http://localhost:4200`.
- **Intercepteur HTTP :** il signale le début et la fin de chaque requête, pour afficher l'indicateur de chargement.
- **Streaming :** `GET /chat/stream` renvoie un `Flux<String>`. La réponse du chatbot s'affiche au fur et à mesure, au format Markdown.
- **Erreurs :** si le backend est arrêté, un message l'indique.

**Liste des comptes**

![Comptes](screenshots/11-angular-comptes.png)

**Liste des clients**

![Clients](screenshots/12-angular-clients.png)

**Chatbot : il retrouve les deux comptes du client numéro 1**

![Chatbot dans Angular](screenshots/15-angular-chatbot.png)

**Gateway arrêtée**

![Erreur](screenshots/13-angular-backend-arrete.png)

## 7. Tests automatiques

| Service | Tests | Résultat |
|---|---|---|
| `customer-service` | 4 | 4 réussis |
| `ebank-service` | 4 | 4 réussis |
| `ebank-bot` | 4 | 4 réussis |
| `angular-front` | 3 | 3 réussis (`npm test`) |

## 8. Limites

- Il n'y a pas d'authentification. Toute personne qui écrit au bot peut consulter et modifier les comptes : projet de démonstration uniquement.
- L'agent doit demander une confirmation avant une opération, mais c'est une consigne donnée au modèle, pas une protection garantie.
- Les données sont en mémoire et reviennent à leur état initial à chaque démarrage.
- Le modèle `qwen2.5:3b` est petit et peut se tromper. Dans la capture Telegram, il ne trouve pas « Hassan », puis répond correctement avec le numéro du client. Un modèle plus grand serait plus fiable.
