# E-Bank : système distribué agentique (micro-services + agent IA + MCP + RAG)

**Projet – Systèmes Distribués Agentiques**
Master II-BDCC, ENSET Mohammedia. Encadrant : Pr. Mohamed YOUSSFI.
Réalisé par **Mohammed ELJIHAD**.

---

## 1. Contexte et objectif

Ce projet construit une petite banque en ligne (E-Bank) sous forme d'architecture micro-services Spring Cloud. Un **agent IA conversationnel** s'y ajoute. Il répond aux clients et au personnel de trois façons :

- il **agit sur le système** en appelant les micro-services métier, exposés comme serveurs **MCP** (Model Context Protocol) ;
- il **répond sur la documentation** de la banque (guide des produits en PDF) grâce au **RAG** (Retrieval Augmented Generation) ;
- il est joignable depuis une **application web Angular**, un **bot Telegram** et un **bot Discord**.

Le projet est organisé en trois parties :

| Partie | Contenu |
|---|---|
| 1 | Socle micro-services : Eureka, Config Server, Gateway, customer-service, ebank-service (OpenFeign + Resilience4J) |
| 2 | Agent IA : Spring AI, outils MCP (Streamable HTTP), mémoire de conversation, RAG sur PDF, images |
| 3 | Canaux : front Angular 20, bot Telegram, bot Discord |

## 2. Stack technique

| Élément | Version |
|---|---|
| Java | 21 |
| Spring Boot | 3.5.16 |
| Spring Cloud | 2025.0.0 (Gateway `server-webflux`, Eureka, Config, OpenFeign, CircuitBreaker Resilience4J) |
| Spring AI | 1.1.0 (OpenAI, MCP server / client Streamable HTTP, PDF reader, QuestionAnswerAdvisor) |
| Modèle | OpenAI `gpt-4o-mini`, ou Google `gemini-3.5-flash-lite` avec le profil `gemini` |
| Base de données | H2 (en mémoire) |
| Documentation API | springdoc-openapi 2.8.13 |
| Bots | TelegramBots 8.3.0 (long polling), JDA 5.6.1 (Discord) |
| Front | Angular 20, Bootstrap 5.3, marked |

## 3. Arborescence

```
ebank-microservices-agentic/
├── discovery-service/        Eureka Server                      :8761
├── config-service/           Spring Cloud Config Server         :9999
├── config-repo/              configuration centralisée (Git)
├── gateway-service/          Spring Cloud Gateway               :8888
├── customer-service/         clients  + serveur MCP             :8081
├── ebank-service/            comptes  + serveur MCP + Feign     :8082
├── ebank-chatbot-service/    agent IA (MCP client, RAG, bots)   :8087
└── angular-front/            application web                    :4200
```

## 4. Architecture

```
          Angular (4200)      Telegram       Discord
                │                 │              │
                ▼                 │              │
        ┌──────────────┐          │              │
        │   Gateway    │ :8888    │              │
        └──────┬───────┘          │              │
   lb://       │                  ▼              ▼
   ┌───────────┼───────────────────────────────────────────┐
   │           │        ebank-chatbot-service :8087        │
   │           │  ChatClient ─ mémoire ─ RAG (vector store) │
   │           │           │ client MCP (Streamable HTTP)  │
   │           │           ├───────────────┐               │
   ▼           ▼           ▼               ▼               │
customer-service :8081 ◄── Feign ── ebank-service :8082    │
 (outils MCP clients)    (CB+fallback) (outils MCP comptes) │
   └───────────────────────────────────────────────────────┘
        ▲ enregistrement / découverte        ▲ configuration
   discovery-service :8761            config-service :9999 → config-repo
```

## 5. Partie 1 : le socle micro-services

### discovery-service et config-service
- Eureka Server sur 8761. Tous les autres services s'y enregistrent.
- Config Server sur 9999. Il lit le dossier `config-repo` de ce dépôt GitHub (`search-paths=config-repo`) :
  - `application.properties` : réglages communs (actuator, Eureka) ;
  - `ebank-service.properties` : base H2 `ebank-db` ;
  - `ebank-chatbot-service.properties` : modèle et température du LLM.

### gateway-service
Routes déclarées dans `application.yml` (préfixe `spring.cloud.gateway.server.webflux`) :

| Route | Chemin | Destination |
|---|---|---|
| r1 | `/api/customers/**` | `lb://CUSTOMER-SERVICE` |
| r2 | `/accounts/**` | `lb://EBANK-SERVICE` |
| r3 | `/chat/**`, `/tools/**` | `lb://EBANK-CHATBOT-SERVICE` |

Le CORS est ouvert pour `http://localhost:4200`. Le profil `static` (`application-static.yml`) donne les mêmes routes avec des URL fixes, pour tester sans Eureka.

### customer-service (8081)
- Entité `Customer` exposée par Spring Data REST (`/api/customers`) avec une projection.
- Quatre clients initialisés au démarrage : Mohammed, Imane, Yassine et Hanane.
- **Serveur MCP** : la classe `CustomerTools` expose 4 outils (`@Tool`) : lister les clients, en lire un, chercher par nom, en créer un.

### ebank-service (8082)
- Entité `BankAccount` : `accountId`, `balance`, `currency`, `createdAt`, `type` (`CURRENT_ACCOUNT` ou `SAVING_ACCOUNT`), `customerId`, et un champ `@Transient customer`.
- Le client est récupéré par **OpenFeign** (`CustomerRestClient`).
- **Résilience** : circuit breaker Resilience4J avec repli `CustomerRestClientFallback`. Quand customer-service est arrêté, le client s'affiche « Not Available » au lieu de faire échouer la requête. Réglages : fenêtre de 5 appels, seuil d'échec 50 %, 10 s en état ouvert, time limiter 4 s. L'état est visible sur `/actuator/circuitbreakers`.
- API REST :

| Méthode | Chemin | Rôle |
|---|---|---|
| GET | `/accounts` | tous les comptes, avec leur client |
| GET | `/accounts/{id}` | un compte (404 s'il n'existe pas) |
| GET | `/accounts/customer/{id}` | comptes d'un client |
| GET | `/accounts/customer/{id}/balance` | solde total d'un client |

- Swagger UI : `http://localhost:8082/swagger-ui.html`.
- Au démarrage, un thread attend customer-service (12 essais espacés de 5 s), puis crée un compte courant et un compte épargne pour chaque client.
- **Serveur MCP** : `AccountMcpTools` expose 5 outils : lister les comptes, lire un compte, comptes d'un client, comptes par type, solde total d'un client.
- Test unitaire : `CustomerRestClientFallbackTest`.

## 6. Partie 2 : l'agent IA (ebank-chatbot-service, 8087)

### Outils MCP
L'agent est un **client MCP** en transport *Streamable HTTP*. Il se connecte aux deux serveurs :

```properties
spring.ai.mcp.client.streamable-http.connections.customer-service.url=http://localhost:8081
spring.ai.mcp.client.streamable-http.connections.ebank-service.url=http://localhost:8082
```

Les 9 outils découverts sont donnés au `ChatClient`. C'est le modèle qui décide quel outil appeler, par exemple pour « Liste les comptes d'Imane » : chercher le client, puis lire ses comptes.

### Mémoire
Une `MessageWindowChatMemory` garde les 20 derniers messages, par identifiant de conversation. Chaque utilisateur web, chaque chat Telegram et chaque salon Discord a donc sa propre mémoire.

### RAG
- `DocumentIndexer` lit `docs/guide-produits-ebank.pdf` avec `PagePdfDocumentReader`, le découpe avec `TokenTextSplitter`, calcule les embeddings et enregistre le tout dans un `SimpleVectorStore`.
- Le résultat est sauvegardé dans `vector-store.json`, ce qui évite de tout recalculer au redémarrage suivant.
- Un `QuestionAnswerAdvisor` (topK 4, seuil de similarité 0,5) ajoute les passages utiles à chaque question.
- Le guide est un document fictif créé pour le projet. Il contient les frais de tenue de compte, le taux de l'épargne, l'autorisation de découvert et les plafonds de retrait, de paiement et de virement.

### Prompt système et images
- L'agent répond dans la langue de l'utilisateur (français ou arabe).
- Il utilise les outils pour les données et le guide pour les règles.
- Il présente les listes sous forme de tableaux Markdown.
- Il accepte une image jointe, par exemple la photo d'un relevé ou d'un chèque.

### API
| Méthode | Chemin | Rôle |
|---|---|---|
| GET | `/chat?query=...&conversationId=...` | poser une question à l'agent |
| GET | `/tools` | lister les outils MCP disponibles |
| POST | `/tools/{name}` | appeler un outil directement (test) |

Sans clé OpenAI, le service démarre quand même. L'agent répond alors « Agent non configuré ».

## 7. Partie 3 : les canaux

### Front Angular 20 (`angular-front`)
Trois pages, toutes appelées à travers la gateway (`http://localhost:8888`) :
- **Clients** : liste des clients, puis les comptes de celui qu'on sélectionne ;
- **Comptes** : tous les comptes et le solde total de la banque ;
- **Chatbot** : conversation avec l'agent, avec rendu Markdown (tableaux) et des questions suggérées.

### Bot Telegram
`TelegramBot` utilise le long polling. Il transmet le texte et la photo (en plus grande résolution) à l'agent. Chaque chat Telegram a sa propre mémoire.

### Bot Discord
`DiscordBot` (JDA) répond en message privé, quand on le mentionne ou quand un message commence par `!agent`. Les réponses sont découpées en morceaux de 2 000 caractères, la limite de Discord.

## 8. Lancement

### Pré-requis
- Java 21, Maven, Node 20 et plus.
- Une clé OpenAI dans une **variable d'environnement**. Elle n'est jamais écrite dans le code ni dans le dépôt :

```bash
export OPENAI_API_KEY=sk-...            # Windows PowerShell : $env:OPENAI_API_KEY="sk-..."
export TELEGRAM_BOT_TOKEN=...           # optionnel
export DISCORD_BOT_TOKEN=...            # optionnel
```

### Fournisseur du modèle : OpenAI ou Gemini

Par défaut, l'agent appelle OpenAI (`gpt-4o-mini`) avec `OPENAI_API_KEY`.

Le profil **`gemini`** garde exactement le même code Spring AI (starter OpenAI), mais envoie les appels à **Google Gemini** par son API au format OpenAI. La clé est gratuite et se crée dans Google AI Studio. La configuration est dans `config-repo/ebank-chatbot-service-gemini.properties` :
- `base-url` : `https://generativelanguage.googleapis.com/v1beta/openai` ;
- modèle de chat : `gemini-3.5-flash-lite` ;
- embeddings : `gemini-embedding-001`.

Les modèles Gemini 3 exigent une « thought signature » sur chaque appel d'outil renvoyé dans l'historique. Spring AI 1.1.0 ne la transmet pas au format OpenAI. La classe `GeminiCompatibilityConfig`, active seulement avec ce profil, ajoute donc la valeur de contournement prévue par Google (`skip_thought_signature_validator`).

```bash
export GEMINI_API_KEY=...                 # Windows PowerShell : $env:GEMINI_API_KEY="..."
export SPRING_PROFILES_ACTIVE=gemini      # pour ebank-chatbot-service uniquement
```

### Ordre de démarrage
> Si ebank-service ou customer-service redémarre, il faut aussi redémarrer ebank-chatbot-service : les sessions MCP (Streamable HTTP) sont liées à l'instance du serveur.

```bash
cd discovery-service      && mvn spring-boot:run   # 1. http://localhost:8761
cd config-service         && mvn spring-boot:run   # 2. http://localhost:9999/ebank-service/default
cd customer-service       && mvn spring-boot:run   # 3.
cd ebank-service          && mvn spring-boot:run   # 4.
cd ebank-chatbot-service  && mvn spring-boot:run   # 5.
cd gateway-service        && mvn spring-boot:run   # 6. http://localhost:8888
cd angular-front && npm install && npx ng serve    # 7. http://localhost:4200
```

## 9. Scénario de démonstration

1. Eureka (`:8761`) affiche CUSTOMER-SERVICE, EBANK-SERVICE, EBANK-CHATBOT-SERVICE et GATEWAY-SERVICE.
2. `GET http://localhost:8888/accounts` renvoie les 8 comptes, avec les clients remplis par Feign.
3. Arrêter customer-service, puis rappeler `/accounts` : les clients deviennent « Not Available ». `/actuator/circuitbreakers` montre le circuit OPEN.
4. `GET http://localhost:8888/tools` liste les 9 outils MCP.
5. Dans la page Chatbot :
   - « Liste les comptes d'Imane » : l'agent appelle les outils clients puis comptes, et répond avec un tableau ;
   - « Quel est le taux du compte épargne ? » : la réponse (2,5 %) vient du guide PDF, via le RAG ;
   - « Et son solde total ? » : la mémoire de conversation permet de comprendre « son » ;
   - « Imane peut-elle retirer 6 000 MAD aujourd'hui ? » : l'agent combine le RAG (plafond de 5 000 MAD par jour) et les outils.
6. Poser la même question sur Telegram et sur Discord.

## 10. Captures d'écran

Ces captures ont été prises en lançant réellement les 6 services et le front (Java 21, `mvn package`, puis `java -jar`).

### Partie 1 : socle micro-services

**Eureka** : les 5 services sont enregistrés (`:8761`).
![Eureka](captures/01-eureka.png)

**Config Server** : la configuration d'ebank-service est lue dans `config-repo` sur GitHub.
![Config](captures/02-config.png)

**Gateway** : `GET /accounts` renvoie les 8 comptes, avec les clients récupérés par OpenFeign.
![Accounts](captures/03-accounts.png)

**Circuit breaker** : quand customer-service est arrêté, le fallback renvoie « Not Available »…
![Fallback](captures/04-fallback.png)

…et `/actuator/circuitbreakers` montre le circuit `findCustomerById` à l'état **OPEN**.
![Circuit ouvert](captures/04b-circuit-open.png)

**Swagger UI** d'ebank-service.
![Swagger](captures/05-swagger.png)

### Partie 2 : outils MCP

**`GET /tools`** : l'agent a découvert les 9 outils exposés par customer-service et ebank-service.
![Outils MCP](captures/06-tools.png)

**Appel d'un outil MCP** à travers la gateway : `getAccountsByCustomer` pour Imane.
![Appel MCP](captures/06b-tool-call.png)

### Partie 3 : front Angular

**Page Clients** : comptes d'Imane.
![Clients](captures/07-clients.png)

**Page Comptes** : les 8 comptes et le solde total de la banque.
![Comptes](captures/07b-comptes.png)

### Partie 2 et 3 : conversations avec l'agent (front Angular)

**Outils MCP et mémoire** : « Liste les comptes d'Imane ». L'agent cherche le client puis ses comptes, et répond avec un tableau. La question suivante, « Et quel est son solde total ? », ne nomme pas Imane : la mémoire de conversation permet de comprendre « son ».
![Chat outils](captures/08-chat-tools.png)

**RAG** : le taux de l'épargne (2,5 %), les frais de tenue de compte (15 MAD par mois) et le plafond de retrait (5 000 MAD par jour) viennent du guide PDF indexé dans le vector store.
![Chat RAG](captures/09-chat-rag.png)

Ces conversations ont été faites avec le profil `gemini` (voir la section 8). La clé OpenAI de l'énoncé avait expiré.

### Partie 3 : bots Telegram et Discord

**Telegram** (`@ebank_agent_eljihad_bot`) : le solde de Yassine vient des outils MCP, le plafond de virement (50 000 MAD par jour) vient du guide PDF.
![Telegram](captures/10-telegram.png)

**Discord** (serveur de test, commande `!agent`) : la liste des clients vient des outils MCP, l'autorisation de découvert (5 000 MAD, à 12 % par an) vient du guide PDF.
![Discord](captures/11-discord.png)

## 11. Conclusion

Ce projet relie deux mondes :
- le premier est le socle classique des micro-services : découverte, configuration centralisée, gateway, communication par Feign et tolérance aux pannes ;
- le second est un agent IA qui *utilise* ces services comme des outils grâce au protocole MCP, et qui s'appuie sur la documentation de la banque grâce au RAG.

Le même agent, avec la même mémoire et les mêmes outils, est disponible sur le web, sur Telegram et sur Discord. Chaque service reste indépendant : on peut ajouter un nouveau micro-service exposant des outils MCP, et l'agent le prend en compte simplement en ajoutant une connexion dans sa configuration.

— Mohammed ELJIHAD
