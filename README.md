# 🏦 Ebank MS App

Application bancaire basée sur une **architecture microservices** (Spring Boot / Spring Cloud) avec un **front Angular** et un **agent IA** (Spring AI + MCP) capable de répondre en langage naturel à des questions sur les clients et les comptes bancaires, via le web, Discord ou Telegram.

## 📸 Aperçu

| Liste des comptes (Angular) | Réponse de l'agent IA (`/chat`) |
|:--:|:--:|
| ![Accounts](docs/screenshots/accounts.jpg) | ![EbankBOT](docs/screenshots/ebank-bot.png) |

| Connexion Keycloak | Notifications du client |
|:--:|:--:|
| ![Connexion](docs/screenshots/connexion.jpg) | ![Notifications](docs/screenshots/notifications.jpg) |

| Eureka Dashboard | Swagger UI (ebank-service) |
|:--:|:--:|
| ![Eureka](docs/screenshots/eureka.jpg) | ![Swagger](docs/screenshots/swagger.jpg) |

## 🧩 Architecture

![Architecture Ebank MS App](docs/architecture.png)

| Module | Port | Rôle |
|---|---|---|
| `config-service` | 8888 | Spring Cloud Config : configuration commune et réglages de chaque service |
| `discovery-service` | 8761 | Serveur Eureka (service discovery) |
| `gateway-service` | 9999 | Spring Cloud Gateway : vérifie le token Keycloak, CORS limité au front, routage via Eureka |
| `customer-service` | 9000 | CRUD clients (JPA + H2), expose ses méthodes comme **outils MCP** |
| `ebank-service` | 9001 | CRUD comptes bancaires (JPA + H2), appelle `customer-service` via **OpenFeign**, expose des **outils MCP** |
| `ebank-bot` | 9002 | Agent IA (`ChatClient` + mémoire de conversation + outils MCP), endpoint `/chat`, bots Discord et Telegram |
| `releves-service` | 9005 | Calcule les relevés mensuels avec Spring Batch et expose les relevés du client |
| `credit-service` | 9003 | Demandes de crédit : dépôt, décision du conseiller, événements Kafka, liaison Telegram et **outils MCP** |
| `notification-service` | 9004 | Consomme les décisions de crédit depuis Kafka et expose les notifications du client |
| `data-analytics-service` | 8060 | Kafka Streams : statistiques des demandes de crédit |
| `angular-front` | 4200 | Interface web : connexion, comptes, chat avec l'agent et notifications |

## 🛠️ Stack technique

- **Back-end** : Java 21, Spring Boot 4.1, Spring Cloud 2025.1 (Config, Eureka, Gateway, OpenFeign, Resilience4j), Spring Data JPA, H2, Lombok, springdoc-openapi
- **Sécurité** : Keycloak 26 (OpenID Connect avec PKCE), Spring Security OAuth2 Resource Server
- **Traitement par lots** : Spring Batch 6
- **Messages** : Apache Kafka 4.2, Spring Kafka
- **IA** : Spring AI 2.0 (OpenAI `gpt-4o-mini` ou modèle déployé sur Azure), Model Context Protocol (MCP) client/serveur en *streamable HTTP*
- **Front-end** : Angular 22, Bootstrap 5, ngx-markdown (+ KaTeX) pour le rendu des réponses de l'agent
- **Bots** : Discord, Telegram

## ✅ Prérequis

- JDK 21
- Node.js + npm
- Docker (pour Keycloak et Kafka)
- Une clé API OpenAI ou une ressource Azure avec un modèle déployé (pour `ebank-bot`)
- (Optionnel) un token Discord et/ou Telegram

## 🚀 Démarrage

Lancer d'abord Keycloak et Kafka, depuis la racine du projet :

```bash
docker run -d --name ebank-keycloak -p 127.0.0.1:8180:8080 \
  -e KC_BOOTSTRAP_ADMIN_USERNAME=admin -e KC_BOOTSTRAP_ADMIN_PASSWORD=admin \
  -v "$PWD/keycloak:/opt/keycloak/data/import:ro" \
  -v "$PWD/keycloak/themes:/opt/keycloak/themes:ro" \
  quay.io/keycloak/keycloak:26.8.4 start-dev --import-realm

docker run -d --name ebank-kafka -p 127.0.0.1:9092:9092 apache/kafka:4.2.2
```

Lancer ensuite les services dans cet ordre (chacun dans son terminal). `config-service` doit être prêt avant les autres, car ils lui demandent leur configuration au démarrage :

```bash
# 1. Configuration
cd config-service && ./mvnw spring-boot:run

# 2. Service discovery
cd discovery-service && ./mvnw spring-boot:run

# 3. Services métier
cd customer-service && ./mvnw spring-boot:run
cd ebank-service    && ./mvnw spring-boot:run
cd credit-service && ./mvnw spring-boot:run
cd notification-service && ./mvnw spring-boot:run
cd releves-service  && ./mvnw spring-boot:run

cd data-analytics-service && ./mvnw spring-boot:run

# 4. Gateway
cd gateway-service  && ./mvnw spring-boot:run

# 5. Agent IA (variables d'environnement requises, voir ci-dessous)
cd ebank-bot        && ./mvnw spring-boot:run

# 6. Front Angular
cd angular-front && npm install && npm start
```

### Variables d'environnement de `ebank-bot`

| Variable | Description |
|---|---|
| `OPENAI_API_KEY` | Clé API OpenAI, ou clé de la ressource Azure |
| `OPENAI_BASE_URL` | Facultatif, OpenAI par défaut. Avec Azure : `https://<ressource>.openai.azure.com/openai/v1` |
| `OPENAI_MODEL` | Facultatif, `gpt-4o-mini` par défaut. Avec Azure : nom du déploiement |
| `OPENAI_TEMPERATURE` | Facultatif, `0` par défaut. Mettre `1` avec un modèle de raisonnement comme GPT-5 |
| `CUSTOMER_MCP_URL` | Facultatif, `http://localhost:9000/mcp` par défaut |
| `EBANK_MCP_URL` | Facultatif, `http://localhost:9001/mcp` par défaut |
| `CREDIT_MCP_URL` | Facultatif, `http://localhost:9003/mcp` par défaut |
| `CREDIT_SERVICE_URL` | Facultatif, `http://localhost:9003` par défaut |
| `DISCORD_TOKEN` | Token du bot Discord |
| `TELEGRAM_TOKEN` | Token du bot Telegram |

```bash
export OPENAI_API_KEY=sk-...
export DISCORD_TOKEN=...
export TELEGRAM_TOKEN=...
```

## 🔗 URLs utiles

| URL | Description |
|---|---|
| http://localhost:4200 | Application Angular (`/accounts`, `/ebank-bot`, `/credits`, `/credits/nouvelle-demande`, `/notifications`, `/releves`, `/lier-telegram`, `/conseiller/demandes`, `/conseiller/tableau-de-bord`) |
| http://localhost:8761 | Dashboard Eureka |
| http://localhost:9999/EBANK-SERVICE/accounts | Comptes via la gateway (token requis) |
| http://localhost:9999/EBANK-BOT/chat?query=Bonjour | Chat avec l'agent via la gateway (token requis) |
| http://localhost:9999/CREDIT-SERVICE/credits/me | Mes demandes de crédit via la gateway (token requis) |
| http://localhost:9999/NOTIFICATION-SERVICE/notifications/me | Mes notifications via la gateway (token requis) |
| http://localhost:9999/RELEVES-SERVICE/releves/me | Mes relevés via la gateway (token requis) |
| http://localhost:8180 | Keycloak |
| http://localhost:8888/notification-service/default | Configuration reçue par un service |
| http://localhost:9000/customers | API clients (token requis) |
| http://localhost:9001/accounts | API comptes (token requis) |
| http://localhost:9000/h2-console · http://localhost:9001/h2-console | Consoles H2, seulement avec `H2_CONSOLE_ENABLED=true` |
| http://localhost:9000/swagger-ui.html · http://localhost:9001/swagger-ui.html · http://localhost:9003/swagger-ui.html | Swagger UI |
| http://localhost:9999/DATA-ANALYTICS-SERVICE/analytics/credits | Statistiques de crédit via la gateway (token de `conseiller1` requis) |

## 🔐 Connexion et rôles

Le realm Keycloak `ebank` est importé au démarrage depuis `keycloak/ebank-realm.json`. Un realm déjà importé n'est pas mis à jour : après une modification du fichier, supprimer puis recréer le conteneur.

La page de connexion utilise le thème `ebank`, rangé dans `keycloak/themes`. Sans ce dossier, Keycloak affiche sa page par défaut. Le ruban animé vient du front : après une modification de `silk-painter.ts` ou `silk-shaders.ts`, lancer `npm run keycloak:ribbon` dans `angular-front`.

| Compte | Mot de passe | Rôle |
|---|---|---|
| `client1` | `client1` | `CLIENT` |
| `client2` | `client2` | `CLIENT` |
| `conseiller1` | `conseiller1` | `CONSEILLER` |

Ces comptes sont fictifs et réservés à la démonstration locale. Après plusieurs mots de passe faux, Keycloak bloque le compte pendant un moment.

| Client Keycloak | Usage |
|---|---|
| `ebank-front` | Connexion depuis Angular (client public, PKCE obligatoire) |
| `ebank-test` | Obtenir un token avec `curl` pour tester les API |
| `ebank-service` | Compte technique de `ebank-service` (secret remplaçable par `EBANK_SERVICE_CLIENT_SECRET`) |
| `releves-service` | Compte technique de `releves-service` (secret remplaçable par `RELEVES_SERVICE_CLIENT_SECRET`) |
| `ebank-bot` | Compte technique du bot (secret remplaçable par `EBANK_BOT_CLIENT_SECRET`) |

- Le client est identifié partout par le `sub` de son token.
- La Gateway refuse toute requête sans token valide, ainsi que `/mcp`, `/h2-console` et `/actuator` des services.
- Chaque nouveau microservice vérifie les rôles : voir [docs/securite.md](docs/securite.md).
- Les outils MCP (`/mcp`) exigent le rôle `SERVICE`, même sans passer par la Gateway.

| Route | `CLIENT` | `CONSEILLER` | `SERVICE` |
|---|:--:|:--:|:--:|
| GET `/customers` et `/customers/{id}` | non | oui | oui |
| POST `/customers` | non | oui | non |
| GET `/accounts` et `/accounts/{id}` | ses comptes | oui | oui |
| GET `/accounts/{id}/operations` | non | oui | oui |
| POST `/accounts` | non | oui | non |
| POST `/credits` et GET `/credits/me` | oui | non | non |
| GET `/credits` et PUT `/credits/{ref}/decision` | non | oui | non |
| GET `/credits/{ref}` | ses demandes | oui | non |
| POST `/telegram/code` | oui | non | non |
| POST `/telegram/link` | non | non | oui |
| GET `/notifications/me` | oui | non | non |
| GET `/releves/me` et `/releves/me/{id}` | oui | non | non |
| POST `/releves/jobs` | non | oui | non |
| GET `/analytics/credits` | non | oui | non |
| GET `/chat` et `/chatStream` | oui | oui | non |
| `/mcp` | non | non | oui |

Le rôle `SERVICE` est réservé aux appels entre microservices : `ebank-service` obtient son propre token pour lire les clients dans `customer-service`, `releves-service` pour lire les comptes dans `ebank-service`, et `ebank-bot` pour appeler les outils MCP.

- Un client ne voit que ses comptes. Le lien entre son `sub` et son id de client est dans `config-repo/application.properties` (`ebank.customers`).
- L'assistant suit les mêmes droits : un conseiller dispose de tous les outils, un client seulement de ceux qui lisent ses comptes, avec un id imposé par le serveur. Sur Discord et Telegram, l'assistant ne connaît pas l'identité de la personne : il n'a donc accès à aucune donnée de la banque. Seul le parcours de crédit de Telegram agit pour un client, une fois son chat lié.
- `config-service` répond seulement depuis la machine locale. Pour l'ouvrir, par exemple dans Docker : `CONFIG_SERVER_ADDRESS=0.0.0.0`.
- `discovery-service` aussi, car Eureka n'a pas de mot de passe. Pour l'ouvrir : `DISCOVERY_SERVER_ADDRESS=0.0.0.0`.

### Pages d'erreur

- **Accès refusé** : le rôle de l'utilisateur ne permet pas d'ouvrir la page. Pour l'essayer, se connecter avec `conseiller1` et ouvrir `/notifications`.
- **Page introuvable** : l'adresse n'existe pas. Pour l'essayer, ouvrir `/nimporte-quoi`.

| Accès refusé | Page introuvable |
|:--:|:--:|
| ![Accès refusé](docs/screenshots/acces-refuse.jpg) | ![Page introuvable](docs/screenshots/page-introuvable.jpg) |

Dans `app.routes.ts`, la route `**` doit rester la dernière, car elle accepte toutes les adresses.

## 💳 Demandes de crédit

`credit-service` enregistre les demandes de crédit dans sa propre base. Une demande vient du site (canal `ANGULAR`) ou du bot (canal `TELEGRAM`), et les deux canaux passent par les mêmes règles.

```mermaid
flowchart LR
    A[Client, token Keycloak] -->|POST /credits| C[credit-service]
    T[ebank-bot, Telegram] -->|outils MCP| C
    V[Conseiller] -->|PUT /credits/ref/decision| C
    C --> D[(Base des demandes)]
    C -->|credit-requested| K[Kafka]
    C -->|credit-decided| K
```

### Règles

- Le montant est entre 1 000 et 1 000 000, la durée entre 6 et 120 mois.
- Une demande commence au statut `PENDING`. Le conseiller la passe à `ACCEPTED` ou `REFUSED`, avec un motif obligatoire.
- Une demande traitée ne change plus. Si deux conseillers décident en même temps, seule la première décision est gardée.
- Le client est toujours le `sub` du token, même si la requête contient un autre `customerId`.

| Erreur | Code |
|---|---|
| Montant, durée ou motif invalide | 400 |
| Demande inconnue, ou demande d'un autre client | 404 |
| Demande déjà traitée | 409 |

Le message à afficher est dans le champ `detail` de la réponse.

### Événements Kafka

| Topic | Envoyé | `status` |
|---|---|---|
| `credit-requested` | après le dépôt | `PENDING` |
| `credit-decided` | après la décision | `ACCEPTED` ou `REFUSED` |

Les deux topics ont le même format, décrit dans [Notifications](#-notifications). L'événement part avec la référence comme clé et un `eventId` unique.

L'événement est d'abord enregistré dans la table `pending_event`, dans la même transaction que la demande. Une tâche l'envoie ensuite à Kafka, chaque seconde, et supprime la ligne quand Kafka confirme la réception. Si Kafka ou `credit-service` s'arrête, l'événement reste dans la table et part au retour des deux, dans le même ordre. Un événement peut être envoyé deux fois après une coupure : `notification-service` reconnaît le doublon à son `eventId`.

### Liaison Telegram

1. Le client connecté demande un code avec `POST /telegram/code` : 6 chiffres, valable 5 minutes, utilisable une seule fois.
2. Le bot envoie ce code et le `chatId` de la conversation à `POST /telegram/link`, avec son token `SERVICE`.
3. `credit-service` garde l'association `chatId` → `sub`. Un client a un seul Telegram, et les groupes sont refusés.

### Outils MCP

| Outil | Rôle |
|---|---|
| `deposerDemandeCredit` | Déposer une demande pour le client lié au chat |
| `suivreDemandesCredit` | Lister ses demandes, avec leur statut et leur motif |

Le bot transmet le `chatId` dans les métadonnées de l'appel MCP (`_meta`). Ce n'est pas un paramètre de l'outil : le modèle d'IA ne le voit pas et ne peut pas agir au nom d'un autre client.

### Essayer l'API

```bash
token() {
  curl -s http://localhost:8180/realms/ebank/protocol/openid-connect/token \
    -d grant_type=password -d client_id=ebank-test -d username=$1 -d password=$1 \
    | sed 's/.*"access_token":"\([^"]*\)".*/\1/'
}
API=http://localhost:9999/CREDIT-SERVICE

# Le client dépose une demande
REF=$(curl -s -X POST $API/credits -H "Authorization: Bearer $(token client1)" \
  -H "Content-Type: application/json" -d '{"amount": 50000, "durationMonths": 24}' \
  | sed 's/.*"reference":"\([^"]*\)".*/\1/')
echo $REF

# Le conseiller accepte la demande
curl -i -X PUT $API/credits/$REF/decision -H "Authorization: Bearer $(token conseiller1)" \
  -H "Content-Type: application/json" -d '{"status": "ACCEPTED", "reason": "Dossier complet"}'

# Le client voit la décision
curl -i $API/credits/me -H "Authorization: Bearer $(token client1)"
```

| Scénario | Résultat attendu |
|---|---|
| Ouvrir la demande de `client1` avec `client2` | 404 |
| Décider avec `client1` | 403 |
| Décider une deuxième fois | 409 |
| Déposer un montant de 10 | 400, avec le message de la règle |
| Déposer une demande avec Kafka arrêté, puis relancer Kafka | 201, et l'événement arrive au retour de Kafka |

Les tests se lancent avec `./mvnw test` dans `credit-service` : Kafka y est simulé, Docker n'est pas nécessaire.

## 🔔 Notifications

`notification-service` consomme le topic Kafka `credit-decided`, avec la référence de la demande comme clé :

```json
{
  "eventId": "7b0c1c3e-5f0e-4f57-9a53-0f5f7f1f0a11",
  "reference": "CR-2027-0001",
  "customerId": "11111111-1111-4111-8111-111111111111",
  "channel": "ANGULAR",
  "status": "ACCEPTED",
  "reason": "Dossier complet",
  "requestedAt": "2027-01-01T09:00:00Z",
  "occurredAt": "2027-01-01T15:00:00Z"
}
```

- `customerId` est le `sub` Keycloak du client, `status` vaut `ACCEPTED` ou `REFUSED`.
- Chaque `eventId` traité est enregistré avec une contrainte unique, dans la même transaction que la notification. Un événement reçu plusieurs fois ne crée donc qu'une notification.
- Un message illisible, incomplet ou toujours en échec après 30 essais est copié dans le topic `credit-decided-dlt` : il n'est pas perdu et ne bloque pas les suivants.
- La base H2 est sur disque (dossier `data/`) : les notifications restent après un redémarrage.

### Scénarios à tester

Les exemples utilisent des événements simulés, à publier avec cette commande (`client1` a toujours le même `sub`) :

```bash
echo 'CR-2027-0001|{"eventId":"evt-1","reference":"CR-2027-0001","customerId":"11111111-1111-4111-8111-111111111111","channel":"ANGULAR","status":"ACCEPTED","reason":"Dossier complet","requestedAt":"2027-01-01T09:00:00Z","occurredAt":"2027-01-01T15:00:00Z"}' \
  | docker exec -i ebank-kafka /opt/kafka/bin/kafka-console-producer.sh \
    --bootstrap-server localhost:9092 --topic credit-decided \
    --reader-property parse.key=true --reader-property 'key.separator=|'
```

Obtenir un token, puis appeler l'API :

```bash
TOKEN=$(curl -s http://localhost:8180/realms/ebank/protocol/openid-connect/token \
  -d grant_type=password -d client_id=ebank-test -d username=client1 -d password=client1 \
  | sed 's/.*"access_token":"\([^"]*\)".*/\1/')

curl -i -H "Authorization: Bearer $TOKEN" http://localhost:9999/NOTIFICATION-SERVICE/notifications/me
```

| Scénario | Résultat attendu |
|---|---|
| Appeler l'API sans token | 401 |
| Appeler l'API avec `conseiller1` | 403 |
| Appeler l'API avec `client2` | Liste vide, rien de `client1` |
| Publier deux fois le même événement | Une seule notification |
| Arrêter `notification-service`, publier une décision avec un nouvel `eventId`, redémarrer | La notification apparaît |
| Ouvrir `/notifications` dans Angular avec `conseiller1` | Page « accès refusé » |

## 🧾 Relevés mensuels

Le job Spring Batch `relevesJob` lit les comptes et leurs opérations dans `ebank-service`, calcule les soldes de début et de fin de mois, puis enregistre un relevé par compte dans la BD Relevés (H2 sur disque, dossier `data/`).

- Il part seul le 1er de chaque mois à 2 h, pour le mois précédent. Un conseiller peut aussi le lancer à la main.
- Une contrainte unique sur le compte et le mois empêche les doublons : relancer un mois met à jour ses relevés.
- Si `ebank-service` ne répond pas, le job échoue au lieu d'enregistrer des relevés faux.
- Keycloak identifie un client par son `sub`, et les comptes par un `customerId`. La correspondance de démo est dans `config-repo/application.properties`.

Obtenir un token pour `conseiller1` et un pour `client1` (voir la section Notifications), puis :

```bash
# Relevés du mois précédent, ou d'un mois choisi avec ?month=2026-12
curl -X POST -H "Authorization: Bearer $TOKEN_CONSEILLER" http://localhost:9999/RELEVES-SERVICE/releves/jobs

curl -H "Authorization: Bearer $TOKEN_CLIENT" http://localhost:9999/RELEVES-SERVICE/releves/me
```

| Scénario | Résultat attendu |
|---|---|
| Lancer le job avec `client1` | 403 |
| Lancer deux fois le même mois | Le même nombre de relevés |
| Lire un relevé de `client1` avec `client2` | 404 |
| Demander le mois en cours | 400 |
| Ouvrir `/releves` dans Angular avec `client1` | Liste de ses relevés, avec le détail des opérations |

![Mes relevés](docs/screenshots/releves.jpg)

## 🔗 Liaison Telegram

Dans Angular, la page `/lier-telegram` demande un code à `credit-service` et affiche la commande à envoyer au bot : `/lier <code>`. Le code sert une seule fois et expire après 5 minutes.

### Demander un crédit sur Telegram

| Commande | Effet |
|---|---|
| `/lier <code>` | Lier le chat au compte du client |
| `/credit` | Demander le montant, puis la durée, puis afficher un récapitulatif |
| `OUI` | Déposer la demande et donner sa référence. Seul ce mot confirme |
| `NON` ou `/annuler` | Abandonner : rien n'est déposé |
| `/suivi` | Voir ses demandes, leur statut et le motif de la décision |

| Dépôt confirmé par OUI | Suivi, puis demande abandonnée avec NON |
|:--:|:--:|
| ![Dépôt sur Telegram](docs/screenshots/telegram-depot.jpg) | ![Suivi et abandon sur Telegram](docs/screenshots/telegram-abandon.jpg) |

- Ce parcours est écrit dans `CreditConversation`, sans le modèle d'IA. L'assistant n'a pas accès aux outils de crédit : il ne peut pas déposer une demande à la place du client.
- Le bot transmet le `chatId` donné par Telegram. `credit-service` en déduit le client.
- Une demande sans réponse pendant 10 minutes est oubliée, et un redémarrage du bot efface les demandes en cours.

`credit-service` doit être démarré avant `ebank-bot`. Le parcours de crédit n'utilise pas de modèle d'IA. Pour l'essayer sans clé OpenAI ni bot Discord :

```bash
export TELEGRAM_TOKEN=...
export OPENAI_API_KEY=inutile DISCORD_TOKEN=inutile
export SPRING_AUTOCONFIGURE_EXCLUDE=com.zgamelogic.discord.components.DiscordBot
```

| Scénario | Résultat attendu |
|---|---|
| Envoyer `/credit` avant `/lier` | Le bot explique comment lier le compte |
| Répondre « ok » au récapitulatif | Rien n'est déposé, le bot redemande OUI ou NON |
| Arrêter avant le OUI | Aucune demande dans `credit-service` |
| Envoyer OUI deux fois | Une seule demande |
| `/suivi` après la décision du conseiller | Nouveau statut et motif |

## 📝 Pages de demande de crédit

Ces deux pages sont réservées au rôle `CLIENT` et appellent `credit-service` via la gateway. Le lien « Crédits » du menu ouvre la liste des demandes.

| Capture | Explication |
|:--:|---|
| ![Simulateur](docs/screenshots/credit-simulateur.jpg) | **Simulateur** (`/credits/nouvelle-demande`)<br>Le client choisit le montant et la durée avec les curseurs ou au clavier. La carte, la mensualité estimée et les graphiques changent en direct. |
| ![Récapitulatif](docs/screenshots/credit-confirmation.jpg) | **Confirmation**<br>Le client vérifie le récapitulatif. Rien n'est envoyé avant le clic sur « Confirmer la demande ». |
| ![Référence](docs/screenshots/credit-reference.jpg) | **Référence**<br>La demande est enregistrée. Sa référence s'affiche sur la carte, avec les étapes qui suivent. |
| ![Statut](docs/screenshots/credit-statut.jpg) | **Statut d'une demande** (`/credits`)<br>La carte et le ruban prennent la couleur du statut. Les flèches passent d'une demande à l'autre. |
| ![Liste](docs/screenshots/credit-liste.jpg) | **Mes demandes**<br>Le client voit toutes ses demandes, du site et de Telegram, et les filtre par statut. Le suivi montre le canal, les dates et la décision de la demande choisie. |

Le formulaire vérifie les mêmes limites que `credit-service`, qui les contrôle toujours de son côté. Si la réponse du service n'arrive pas, la page conseille de regarder la liste avant de recommencer, pour ne pas déposer la demande deux fois.

La mensualité, le reste à rembourser et les intérêts sont des estimations, calculées dans la page avec un taux d'exemple de 5 % par an. Elles ne sont pas envoyées à `credit-service`.

Les tests des pages se lancent avec `npm test` dans `angular-front`.

## 🧑‍💼 Pages du conseiller

Ces deux pages sont réservées au rôle `CONSEILLER`. Un client qui les ouvre voit la page « accès refusé ».

| Capture | Explication |
|:--:|---|
| ![Demandes](docs/screenshots/conseiller-demandes.jpg) | **Demandes de crédit** (`/conseiller/demandes`)<br>Le conseiller choisit une demande, écrit un motif, puis l'accepte ou la refuse. Sans motif, les boutons restent bloqués. Si un autre conseiller a déjà décidé, un message le dit et la liste se recharge. |
| ![Tableau de bord](docs/screenshots/conseiller-tableau-de-bord.jpg) | **Tableau de bord** (`/conseiller/tableau-de-bord`)<br>Nombre de demandes par statut et délai moyen de décision, sur une période facultative. |

## 📊 Statistiques de crédit

`data-analytics-service` consomme les topics `credit-requested` et `credit-decided`, avec la référence de la demande comme clé. Il conserve un état par référence : un événement reçu plusieurs fois n'est compté qu'une fois. Au démarrage, il crée les deux topics s'ils n'existent pas encore.

`GET /analytics/credits?from=2027-01-01&to=2027-01-31` (les deux dates sont facultatives et portent sur la date de la demande)

```json
{ "pending": 0, "accepted": 1, "refused": 0, "averageDelayHours": 3.0 }
```
![Référence](docs/screenshots/analytics.png)

## 📡 API REST

**customer-service**

| Méthode | Route | Description |
|---|---|---|
| GET | `/customers` | Liste des clients |
| GET | `/customers/{id}` | Client par id |
| POST | `/customers` | Créer un client |

**ebank-service**

| Méthode | Route | Description |
|---|---|---|
| GET | `/accounts` | Liste des comptes |
| GET | `/accounts/{id}` | Compte par id (avec les infos du client) |
| GET | `/accounts/{id}/operations?from=&to=` | Opérations d'un compte, sur une période facultative |
| POST | `/accounts` | Créer un compte |

**credit-service**

| Méthode | Route | Rôle | Description |
|---|---|---|---|
| POST | `/credits` | `CLIENT` | Déposer une demande |
| GET | `/credits/me` | `CLIENT` | Demandes du client connecté |
| GET | `/credits` | `CONSEILLER` | Toutes les demandes |
| GET | `/credits/{ref}` | `CLIENT`, `CONSEILLER` | Une demande (un client ne voit que les siennes) |
| PUT | `/credits/{ref}/decision` | `CONSEILLER` | Accepter ou refuser, avec un motif |
| POST | `/telegram/code` | `CLIENT` | Obtenir un code de liaison Telegram |
| POST | `/telegram/link` | `SERVICE` | Lier un chat Telegram au client du code |

**notification-service**

| Méthode | Route | Rôle | Description |
|---|---|---|---|
| GET | `/notifications/me` | `CLIENT` | Notifications du client connecté |

**releves-service**

| Méthode | Route | Rôle | Description |
|---|---|---|---|
| GET | `/releves/me` | `CLIENT` | Relevés du client connecté |
| GET | `/releves/me/{id}` | `CLIENT` | Un relevé avec ses opérations |
| POST | `/releves/jobs?month=` | `CONSEILLER` | Lancer le calcul d'un mois |

**data-analytics-service**

| Méthode | Route | Rôle | Description |
|---|---|---|---|
| GET | `/analytics/credits?from=&to=` | `CONSEILLER` | Nombre de demandes par statut et délai moyen |

**ebank-bot**

| Méthode | Route | Description |
|---|---|---|
| GET | `/chat?query=...` | Pose une question à l'agent IA |
| GET | `/chatStream?query=...` | Même chose, avec une réponse affichée au fur et à mesure |

## 🤖 Agent IA

`EbankAIAgent` utilise un `ChatClient` Spring AI avec :

- les règles écrites dans `ebank-bot/src/main/resources/prompts/system.md`, modifiables sans toucher au code,
- une température à 0, pour des réponses stables,
- une mémoire séparée pour chaque utilisateur web, chaque discussion Telegram et chaque salon Discord,
- les outils MCP de `customer-service` et `ebank-service`, appelés avec le token de service du bot.

| Outil | Service | Rôle |
|---|---|---|
| `listerClients` | customer | Tous les clients, sert aussi à trouver un id à partir d'un nom |
| `trouverClient` | customer | Un client par id |
| `creerClient` | customer | Créer un client |
| `listerComptes` | ebank | Tous les comptes |
| `listerComptesDuClient` | ebank | Les comptes d'un client |
| `calculerSoldeTotal` | ebank | La somme des soldes d'un client |
| `trouverCompte` | ebank | Un compte par id, avec son propriétaire |
| `creerCompte` | ebank | Ouvrir un compte |

Le même agent est accessible depuis l'interface web (`/ebank-bot`), Discord et Telegram.

## 🗂️ Données de démonstration

Au démarrage, `customer-service` crée 3 clients (Ahmed, Ali, Mohammed) et `ebank-service` génère 5 comptes par client (`CPT-1-1`, `CPT-1-2`...), avec les opérations des 3 derniers mois et du mois en cours. Leurs bases H2 sont en mémoire : ces données sont recréées à chaque redémarrage, avec les mêmes identifiants.

## 👤 Auteurs

**Anwar El Ouardini** — [@anwarelouardini](https://github.com/anwarelouardini)

**Abdelmoniim Houssini** — [@houssiniabdelmoniim](https://github.com/houssiniabdelmoniim)

**Oussama Ougui** — [@oussamaougui-OG](https://github.com/oussamaougui-OG)

**Adam Sahmi** — [@adamsahmi1](https://github.com/adamsahmi1)
