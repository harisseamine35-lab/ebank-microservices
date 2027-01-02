# E-Bank : micro-services et agent IA

- **Réalisé par :** Haress El Mostafa Amine et Asghar Ayman
- **Encadrant :** Pr. Mohamed YOUSSFI
- **Technologies :** Java 17, Spring Boot 3.5, Spring Cloud 2025.0, Spring AI 1.1, MCP, Keycloak 26, Kafka 3.9, Spring Batch 5, PostgreSQL 16, Angular 21

## 1. Objectif

- **Partie 1 :** gérer des clients et leurs comptes bancaires avec des micro-services.
- **Partie 2 :** ajouter un chatbot qui utilise ces micro-services grâce à MCP, accessible par REST, Telegram et Discord.
- **Partie 3 :** créer une interface Angular pour les comptes, les clients et le chatbot.
- **Suite :** ajouter les demandes de crédit (Angular et Telegram), la sécurité Keycloak, l'analyse des opérations avec Kafka Streams, les relevés Spring Batch et le tableau de bord du conseiller. Extension choisie : **suivi des demandes via Telegram**.

## 2. Architecture

![Schéma d'architecture](docs/architecture.png)

Les deux parcours de dépôt d'une demande de crédit sont en traits épais :

- **A, depuis Angular :** le client se connecte avec Keycloak, puis Angular envoie la demande et son jeton à la gateway (A1), qui la transmet à `credit-service` (A2).
- **B, depuis Telegram :** le client donne le montant et la durée puis répond OUI (B1). Le chatbot appelle alors l'outil MCP `submitCreditRequest` (B2).

Chaque service s'enregistre aussi dans `discovery-service` et lit sa configuration commune dans `config-service`. Source du schéma : `docs/architecture.mmd`.

| Service | Port | Rôle |
|---|---|---|
| `discovery-service` | 8761 | Annuaire Eureka : chaque service y enregistre son adresse |
| `config-service` | 8889 | Configuration commune (Eureka, Keycloak) |
| `gateway-service` | 8888 | Adresse unique ; refuse toute requête sans jeton valide |
| `customer-service` | 8081 | Clients : API REST, outils MCP |
| `ebank-service` | 8082 | Comptes et opérations : API REST, outils MCP, événements Kafka |
| `credit-service` | 8083 | Demandes de crédit et association Telegram : API REST, outils MCP |
| `ebank-bot` | 8084 | Agent IA : client MCP, REST, Telegram, Discord |
| `analytics-service` | 8085 | Statistiques des opérations avec Kafka Streams |
| `statement-service` | 8086 | Relevés mensuels avec Spring Batch |
| `angular-front` | 4200 | Interface web |
| `security-common` | - | Bibliothèque partagée : règles de sécurité des services |
| Keycloak, Kafka, PostgreSQL | 8180, 9092, 5433 | Lancés par Docker |

`customer-service`, `ebank-service`, `credit-service` et `statement-service` ont chacun leur propre base PostgreSQL.

## 3. Lancer le projet

Il faut Java 17 ou plus, Node.js 22 ou plus et Docker Desktop.

### 3.1 Démarrer Keycloak, Kafka et PostgreSQL

À la racine du projet :

```bash
docker compose up -d
```

Attendre que http://localhost:8180 réponde. Le domaine `ebank`, les rôles et les comptes sont créés automatiquement depuis `keycloak/ebank-realm.json`.

### 3.2 Choisir le modèle IA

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
| `TELEGRAM_TOKEN` | le token du bot Telegram (voir 5.5) |

Le dépôt et le suivi d'un crédit dans Telegram fonctionnent même sans modèle IA.

### 3.3 Démarrer les services, dans cet ordre

1. `DiscoveryServiceApplication`
2. `ConfigServiceApplication`
3. `CustomerServiceApplication`
4. `EbankServiceApplication`
5. `CreditServiceApplication`
6. `AnalyticsServiceApplication`
7. `StatementServiceApplication`
8. `GatewayServiceApplication`
9. `EbankBotApplication`

`config-service` doit être prêt avant les suivants. `ebank-bot` démarre en dernier, car il se connecte aux trois serveurs MCP au démarrage.

### 3.4 Démarrer l'interface Angular

```bash
cd angular-front
npm install
npm start
```

Ouvrir http://localhost:4200.

### 3.5 Comptes de démonstration

Le mot de passe est `1234` pour tous. Ces données sont fictives.

| Utilisateur | Rôle | Comptes bancaires |
|---|---|---|
| `hassan` | Client | CC-1, CE-1 |
| `imane` | Client | CC-2 |
| `mohamed` | Client | CC-3 (aucune opération) |
| `conseiller` | Conseiller | voit tout |

Console Keycloak : http://localhost:8180, compte `admin` / `admin`.

### 3.6 Remettre les données à zéro

Arrêter les services, puis `docker compose down -v` et `docker compose up -d`.

## 4. Partie 1 : les micro-services

- **OpenFeign :** `ebank-service` stocke seulement l'identifiant du client. `CustomerRestClient` demande le reste à `customer-service`.
- **Circuit breaker (Resilience4j) :** si `customer-service` est arrêté, `CustomerLookup` renvoie un client « Non disponible ». Les comptes restent consultables.
- **Eureka :** les services s'appellent par leur nom, sans adresse écrite dans le code.
- **Gateway :** les clients REST utilisent une seule adresse, `http://localhost:8888`.
- **Virement :** le débit et le crédit sont dans une même transaction. Si l'un échoue, l'autre est annulé.

Les API demandent maintenant un jeton. Le plus simple est d'importer la collection Postman et de lancer d'abord le dossier « Connexion ». Dans Swagger, coller un jeton avec le bouton **Authorize**. Les captures des parties 1 à 3 datent d'avant l'ajout de la sécurité.

| Test | Adresse | Résultat attendu |
|---|---|---|
| Services enregistrés | http://localhost:8761 | 8 services affichés (Eureka ne s'affiche pas lui-même) |
| Clients | http://localhost:8888/customers | 3 clients |
| Compte et client | http://localhost:8888/accounts/CC-1 | Compte de Hassan Alami |
| Swagger clients | http://localhost:8081/swagger-ui/index.html | API des clients |
| Swagger comptes | http://localhost:8082/swagger-ui/index.html | API des comptes |
| Postman | Importer `ebank.postman_collection.json` | Lancer « Connexion », puis les autres requêtes |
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
| `credit-service` | `linkTelegramAccount`, `getTelegramCustomer`, `submitCreditRequest`, `listMyCreditRequests` |

### 5.2 Tester avec un client MCP

```bash
npx @modelcontextprotocol/inspector --config mcp-inspector.json
```

Les outils MCP sont réservés au rôle `BOT`. Obtenir un jeton avec la requête « Jeton du chatbot » de `tests.http`, puis ajouter l'en-tête `Authorization: Bearer <jeton>` à la connexion. Activer un service avec son interrupteur, ouvrir **Tools**, choisir un outil, puis cliquer sur **Execute Tool**.

![Outils MCP de customer-service](screenshots/06-mcp-clients.png)

![Outils MCP de ebank-service](screenshots/07-mcp-comptes.png)

### 5.3 L'agent

`BankAgent` réunit quatre éléments : le modèle IA, des instructions, des outils et une mémoire par conversation. Les outils dépendent de la personne :

| Personne | Outils donnés au modèle |
|---|---|
| Conseiller | Les 10 outils MCP des clients et des comptes |
| Client (Angular, ou Telegram associé) | `mesComptes`, qui lit seulement ses propres comptes et calcule le solde total |
| Personne non identifiée, Discord | Aucun |

Exemple pour un conseiller avec « Quels sont les comptes de Hassan ? » :

1. Le modèle appelle `searchCustomers("Hassan")` et obtient l'identifiant 1.
2. Il appelle `getAccountsByCustomer(1)`.
3. Il écrit la réponse à partir des données reçues.

### 5.4 Client REST

- `GET http://localhost:8888/chat/tools` affiche les 10 outils reçus (conseiller). Ce test n'utilise pas le modèle IA.
- `POST http://localhost:8888/chat` avec `{"conversationId":"1","message":"Quels sont les comptes de Hassan ?"}`.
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

Depuis l'ajout de la sécurité, le bot Discord répond aux questions générales mais ne donne plus de données bancaires, car un compte Discord n'est associé à aucun client.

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

## 7. Suite : crédits, sécurité, Kafka et relevés

### 7.1 Sécurité avec Keycloak

1. Angular redirige vers Keycloak (OpenID Connect, avec PKCE). Il ne voit jamais le mot de passe.
2. Keycloak renvoie un jeton signé qui contient le rôle et l'identifiant du client (`customerId`). Seul l'administrateur peut modifier cet identifiant.
3. Angular joint le jeton à chaque requête. La gateway vérifie sa signature, puis chaque service vérifie les droits avec `@PreAuthorize` et compare `customerId` au propriétaire de la donnée.

| Action | Client | Conseiller |
|---|---|---|
| Déposer une demande, voir ses demandes | Oui | Non |
| Lire la demande, le compte ou le relevé d'un autre client | Non (403) | Oui |
| Décider, voir le tableau de bord, lancer les relevés | Non (403) | Oui |
| Faire un virement | Depuis ses comptes | Oui |

Le menu Angular s'adapte au rôle, mais c'est seulement pour le confort : les contrôles sont sur le serveur. Les services ont leurs propres jetons (`client_credentials`) : rôle `BOT` pour appeler `/mcp`, rôle `SERVICE` pour appeler `/internal`.

![Connexion Keycloak](screenshots/16-keycloak-connexion.png)

### 7.2 Demandes de crédit

Une demande reçoit une référence et le statut « En attente ». Le conseiller l'accepte ou la refuse avec un motif obligatoire. Une demande traitée garde sa décision : un second traitement renvoie une erreur 409. Limites choisies : de 1 000 à 500 000 MAD, de 6 à 84 mois.

**Depuis Angular :** page « Mes crédits », saisir, continuer, confirmer.

![Espace client](screenshots/17-angular-credits-client.png)

**Depuis Telegram :**

1. Dans Angular, page « Mes crédits », cliquer sur **Créer un code**. Il sert une seule fois et expire après 10 minutes.
2. Envoyer au bot, en message privé : `/lier CODE`.
3. Envoyer `/credit`, ou une phrase comme « Je voudrais un crédit de 30 000 MAD sur 2 ans ».
4. Vérifier le récapitulatif et répondre `OUI`, ou `ANNULER`.

Le code Java gère cet échange, pas le modèle IA. Le modèle ne reçoit pas les outils de `credit-service` : il ne peut donc pas déposer une demande seul. Avant le OUI, la demande existe seulement dans la mémoire du bot. L'outil MCP reçoit l'identifiant Telegram et c'est `credit-service` qui retrouve le client. Une clé unique évite de créer deux demandes si la confirmation est envoyée deux fois.

![Espace conseiller](screenshots/18-angular-demandes-conseiller.png)

### 7.3 Opérations en temps réel avec Kafka

1. `ebank-service` enregistre l'opération et le nouveau solde dans la même transaction.
2. `OperationPublisher` envoie ensuite l'événement dans le topic `operations-bancaires`. Si Kafka est arrêté, l'opération est renvoyée plus tard.
3. `analytics-service` calcule avec Kafka Streams le nombre d'opérations et les montants cumulés, par compte et par jour. Un événement reçu deux fois est compté une seule fois.
4. Le tableau de bord Angular demande les résultats toutes les 2 secondes.

### 7.4 Tableau de bord du conseiller

Il affiche les demandes en attente, acceptées et refusées, le délai moyen entre le dépôt et la décision, et les statistiques Kafka. Le filtre s'applique à la date de dépôt des demandes et à la date des opérations.

![Tableau de bord](screenshots/20-angular-tableau-de-bord.png)

### 7.5 Relevés mensuels avec Spring Batch

| Étape | Classe | Rôle |
|---|---|---|
| Lecture | `reader` dans `StatementJobConfig` | Lit dans `ebank-service` les comptes qui ont une opération pendant le mois |
| Traitement | `StatementProcessor` | Calcule les totaux et les soldes, et vérifie qu'ils sont cohérents |
| Écriture | `StatementWriter` | Crée le relevé ou met à jour celui qui existe |

La base interdit aussi deux relevés pour le même compte et le même mois. Le job est lancé par le conseiller, ou automatiquement le 1er de chaque mois à 2 h. Le client consulte ses relevés et les télécharge en PDF.

![Relevé du client](screenshots/22-angular-releve-client.png)

### 7.6 Extension : suivi via Telegram

`/demandes` affiche la référence, le montant, le statut et le motif de chaque demande du client, grâce à l'outil MCP `listMyCreditRequests`.

## 8. Scénario de démonstration

Utiliser deux navigateurs, ou une fenêtre privée, pour garder le client et le conseiller connectés en même temps.

| N° | Action | Résultat attendu |
|---|---|---|
| 1 | `hassan` dépose une demande dans Angular | Une référence s'affiche, statut « En attente » |
| 2 | `hassan` associe Telegram, commence une demande, puis envoie `ANNULER` | Aucune demande en plus dans Angular |
| 3 | `hassan` recommence et répond `OUI` | Référence dans Telegram, demande visible dans Angular |
| 4 | `conseiller` ouvre « Demandes de crédit » | Les deux demandes, avec leur canal |
| 5 | `conseiller` accepte celle de Telegram avec un motif | Le tableau de bord et l'espace client sont à jour |
| 6 | `hassan` envoie `/demandes` au bot | Statut « Acceptée » et motif |
| 7 | Dans Postman : « Demande lue par un autre client » | 403 |
| 8 | Dans Postman : « Décision par un client » et « Tableau de bord par un client » | 403 |
| 9 | Tableau de bord ouvert, `hassan` fait un virement de CC-1 vers CC-2 | Le compteur augmente de 2 sans recharger la page |
| 10 | `conseiller` génère les relevés du mois précédent | 3 relevés (CC-3 n'a pas d'opération) |
| 11 | `hassan` ouvre le relevé de CC-1 | Ouverture 8 140,25 + crédits 9 000,00 - débits 5 140,25 = clôture 12 000,00 |
| 12 | `conseiller` relance le même mois | Toujours 3 relevés, aucun doublon |

Les données de départ sont créées pour les deux mois qui précèdent le premier lancement.

### 8.1 Résultats obtenus

Le scénario a été exécuté sur notre PC le 2 janvier 2027, avec Docker, le vrai bot Telegram et Ollama.

**Association du compte Telegram** (étape 2), avec un code à usage unique :

![Association Telegram](screenshots/23-telegram-association.png)

**Demande interrompue** (étape 2) : après `ANNULER`, rien n'est enregistré.

![Récapitulatif dans Telegram](screenshots/24-telegram-recapitulatif.png)

![Demande abandonnée](screenshots/25-telegram-annulation.png)

**Deux dépôts par le même client** (étapes 1 et 3) : un par Angular, un par Telegram. La demande abandonnée n'apparaît pas.

![Les deux demandes](screenshots/26-deux-demandes-client.png)

**Décision du conseiller** (étape 5) :

![Décision](screenshots/27-decision-conseiller.png)

**Extension, suivi dans Telegram** (étape 6) :

![Suivi dans Telegram](screenshots/28-telegram-suivi.png)

**Kafka en temps réel** (étape 9) : 11 opérations avant le virement de 500 MAD, 13 après.

![Avant le virement](screenshots/29-tableau-avant-virement.png)

![Après le virement](screenshots/30-tableau-apres-virement.png)

**Relance du job Spring Batch** (étape 12) : toujours 3 relevés.

![Relance sans doublon](screenshots/31-releves-relance.png)

**Accès interdits** (étapes 7 et 8) :

| Essai | Réponse de l'API |
|---|---|
| Hassan lit sa demande | 200 |
| Imane lit la demande de Hassan | 403 |
| Hassan ouvre le tableau de bord | 403 |
| Hassan prend une décision | 403 |
| Lecture sans connexion | 401 |

Dans Postman, Hassan ouvre le tableau de bord, puis Imane lit la demande de Hassan :

![Tableau de bord refusé à un client](screenshots/32-postman-tableau-403.png)

![Demande refusée à un autre client](screenshots/33-postman-demande-403.png)

Pour les refaire : lancer les trois requêtes du dossier « Connexion », puis « Mes demandes (hassan) », qui retient le numéro de la demande, puis les requêtes marquées 403.

Ces essais peuvent être refaits sans Postman, dans PowerShell. Aucune donnée n'est modifiée :

```powershell
function Jeton($u) { (Invoke-RestMethod -Method Post -Uri "http://localhost:8180/realms/ebank/protocol/openid-connect/token" -Body @{grant_type="password"; client_id="ebank-tests"; username=$u; password="1234"}).access_token }
function Essai($titre, $methode, $chemin, $jeton, $corps) { $p = @{Method=$methode; Uri="http://localhost:8888$chemin"; UseBasicParsing=$true; Headers=@{}}; if ($jeton) { $p.Headers["Authorization"] = "Bearer $jeton" }; if ($corps) { $p["Body"] = $corps; $p["ContentType"] = "application/json" }; try { $code = (Invoke-WebRequest @p).StatusCode } catch { $code = [int]$_.Exception.Response.StatusCode }; Write-Host "$titre : $code" }
$hassan = Jeton "hassan"; $imane = Jeton "imane"
$demandes = Invoke-RestMethod -Uri "http://localhost:8888/credits/mine" -Headers @{Authorization="Bearer $hassan"}
$id = $demandes[0].id
Essai "1. Hassan lit sa demande" "Get" "/credits/$id" $hassan
Essai "2. Imane lit la demande de Hassan" "Get" "/credits/$id" $imane
Essai "3. Hassan ouvre le tableau de bord" "Get" "/credits/stats" $hassan
Essai "4. Hassan prend une decision" "Put" "/credits/$id/decision" $hassan '{"accepted":true,"reason":"test"}'
Essai "5. Sans connexion" "Get" "/credits/$id"
```

## 9. Tests automatiques

`mvn test` à la racine, sans Docker. `npm test` dans `angular-front`.

| Service | Tests | Ce qui est vérifié |
|---|---|---|
| `customer-service` | 5 | API des clients, accès refusé aux clients |
| `ebank-service` | 7 | Comptes, virements, droits, historique |
| `credit-service` | 7 | Dépôts, décision, droits, association Telegram, statistiques |
| `analytics-service` | 1 | Calcul Kafka Streams, sans double comptage |
| `statement-service` | 3 | Montants, relance sans doublon, droits |
| `ebank-bot` | 11 | API du chatbot, total des soldes, aucun dépôt sans confirmation |
| `angular-front` | 3 | Affichage des comptes et des erreurs |

## 10. Limites

- Les mots de passe et les secrets du dépôt sont des valeurs de démonstration. Il faudrait les changer, et utiliser HTTPS, pour un vrai déploiement.
- Le conseiller peut demander une opération au chatbot. Dans ce cas, la confirmation est une consigne donnée au modèle, pas une protection garantie.
- Une demande Telegram en préparation est perdue si `ebank-bot` redémarre. Rien n'a alors été enregistré.
- Le modèle `qwen2.5:3b` est petit et peut se tromper. Dans la capture Telegram de la partie 2, il ne trouve pas « Hassan », puis répond correctement avec le numéro du client.
