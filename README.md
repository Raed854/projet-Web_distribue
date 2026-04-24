# MemorIA — Plateforme de suivi pour patients Alzheimer

MemorIA est une application **microservices** qui aide les patients, aidants, soignants et médecins à gérer ensemble le suivi médical, les activités, la localisation, les tests cognitifs, etc.

Le projet est composé d’un **frontend Angular**, de **plusieurs backends Spring Boot** (+ 1 service Node.js + 1 service Python), et de briques d’infrastructure (base de données, broker, authentification, registre de services, passerelle).

---

## Architecture en une image

```
                            ┌────────────────────┐
                            │  Frontend Angular  │  (http://localhost:4200)
                            └─────────┬──────────┘
                                      │  appelle /api/...
                                      ▼
                            ┌────────────────────┐
                            │   API Gateway      │  (port 9090)
                            │  Spring Cloud GW   │
                            └─────────┬──────────┘
                                      │
           ┌────────────┬─────────────┼──────────────┬──────────────┐
           ▼            ▼             ▼              ▼              ▼
     ┌──────────┐ ┌──────────┐ ┌──────────┐   ┌──────────┐   ┌──────────┐
     │ backend  │ │ backend2 │ │ backend  │…  │ donation │   │ cognitive│
     │  main    │ │          │ │ activite │   │ (Node.js)│   │  module  │
     └────┬─────┘ └─────┬────┘ └────┬─────┘   └────┬─────┘   └────┬─────┘
          │             │           │              │              │
          └─────────────┴───────────┴──────────────┴──────────────┘
                                      │
                        ┌─────────────┼─────────────┐
                        ▼             ▼             ▼
                  ┌──────────┐  ┌──────────┐  ┌──────────┐
                  │  Eureka  │  │ Keycloak │  │PostgreSQL│
                  │ Registry │  │  (Auth)  │  │    DB    │
                  └──────────┘  └──────────┘  └──────────┘
                                      ▲
                                      │
                                ┌──────────┐
                                │ RabbitMQ │ (messagerie async)
                                └──────────┘
```

---

## Les briques techniques — expliquées simplement

### 🧭 Eureka (Service Registry) — port 8761
- **C’est quoi ?** Un **annuaire** des microservices.
- **À quoi ça sert ?** Chaque backend dit à Eureka « je suis là, voici mon adresse ». Comme ça, les autres services n’ont pas besoin de connaître l’IP/port de chacun : ils demandent à Eureka.
- **Exemple :** Le Gateway veut parler à `MemorIA-backend` ? Il demande à Eureka où il est.
- Dossier : [EurekaServ/](EurekaServ/)

### 🚪 API Gateway (Spring Cloud Gateway) — port 9090
- **C’est quoi ?** La **porte d’entrée unique** de toute l’application.
- **À quoi ça sert ?**
  - Le frontend n’appelle **qu’une seule URL** (`http://localhost:9090`).
  - La Gateway regarde le chemin (`/api/treatments`, `/api/community`, …) et **redirige** vers le bon microservice.
  - Elle **valide le token JWT** de Keycloak avant de laisser passer.
  - Elle gère le **CORS** globalement.
- **Exemple :**
  - `GET /api/community/posts` → `MemorIA-communaute`
  - `GET /api/treatments/1` → `MemorIA-backend2`
  - `GET /api/donations` → `MemorIA-donation` (Node.js)
- Dossier : [Gateway/](Gateway/) — config des routes : [Gateway/Gateway/src/main/resources/application.properties](Gateway/Gateway/src/main/resources/application.properties)

### 🔐 Keycloak (Identity & Access Management) — port 8282
- **C’est quoi ?** Un serveur d’**authentification** (login, rôles, tokens).
- **À quoi ça sert ?**
  - L’utilisateur se connecte → Keycloak renvoie un **JWT** (un jeton signé).
  - Le frontend ajoute ce JWT dans chaque requête (`Authorization: Bearer ...`).
  - La Gateway vérifie la signature auprès de Keycloak : si OK → la requête passe ; sinon → `401 Unauthorized`.
  - Gère aussi les **rôles** : `PATIENT`, `AIDANT`, `MEDECIN`, `ADMIN`…
- Realm : `Job_Board-Realm` — import auto depuis [keycloak/import/](keycloak/import/)

### 🔗 OpenFeign (communication entre microservices)
- **C’est quoi ?** Une librairie Spring qui permet d’appeler un autre microservice **comme si c’était une simple méthode Java**.
- **À quoi ça sert ?** Quand `backend2` a besoin d’infos sur un utilisateur (qui vit dans `backend-main`), il utilise Feign au lieu de bricoler un HTTP client.
- **Exemple :** [MemorIA_Backend2/src/main/java/MemorIA/client/UserFeignClient.java](MemorIA_Backend2/src/main/java/MemorIA/client/UserFeignClient.java)
  ```java
  @FeignClient(name = "MemorIA-backend", path = "/api/users/internal")
  public interface UserFeignClient {
      @GetMapping("/{id}")
      UserSummaryDTO findById(@PathVariable("id") Long id);
  }
  ```
  Derrière, Feign + Eureka trouvent tout seuls où se trouve `MemorIA-backend`.

### 🐰 RabbitMQ (messagerie asynchrone) — ports 5672 / 15672
- **C’est quoi ?** Un **broker de messages**.
- **À quoi ça sert ?** Quand un service veut envoyer un événement sans bloquer (ex: nouvelle alerte géolocalisation, publication d’activité), il dépose un message dans RabbitMQ. Les autres services consomment à leur rythme.
- Utilisé par `backend-2` et `backend-activite`.

### 🐳 Docker & docker-compose
- **C’est quoi ?** Docker met chaque service dans un **conteneur isolé**. `docker-compose.yml` lance tout l’écosystème d’**une seule commande**.
- **À quoi ça sert ?** Pas besoin d’installer PostgreSQL, Keycloak, Java, Node… en local. Une commande = tout démarre et se parle via le réseau Docker `memoria-net`.
- Fichier : [docker-compose.yml](docker-compose.yml)

### 🌱 Spring Boot
- **C’est quoi ?** Le **framework Java** utilisé pour tous les backends (sauf donation en Node et launcher en Python).
- **À quoi ça sert ?** REST APIs (`@RestController`), JPA (BDD), sécurité JWT, Eureka client, Feign client… Chaque backend suit le même squelette : `controller / service / repository / entity / dto / config`.

---

## Les microservices — rôle de chacun

| Service | Techno | Port | Rôle simple |
|---|---|---|---|
| **MemorIA_Backend** (`backend-main`) | Spring Boot | 8080 | Utilisateurs, auth interne, notifications — **catch-all** `/api/**` |
| **MemorIA_Backend2** | Spring Boot | 8081 | Traitements médicaux, alertes, géolocalisation (positions, zones autorisées, historique), disponibilités |
| **MemorIA_Backendgestioncommunaute** | Spring Boot | 8082 | Communauté (posts, forum) + WebSocket présence (`/ws/presence`) |
| **MemorIA_Backendgestionactivitepublication** | Spring Boot | 8083 | Activités, séances, abonnements, réservations, dashboard, stats, soignants, WebSocket STOMP |
| **MemorIA_BackendJesser** | Spring Boot | 8084 | Dossiers médicaux, accompagnants, patients (vue Jesser), administrateurs |
| **MemorIA_BackendFatma** | Spring Boot | 8085 | Planning patient, planning médecin, chat, caregivers |
| **memoria-backendOS** | Spring Boot | 8087 | Rendez-vous / appointments |
| **cognitive-test-module-beckend** | Spring Boot | 8090 | Tests cognitifs (5 mots, mots croisés, reconnaissance de visages), recommandations, assignations |
| **MemorIA_NodeDonation** | Node.js | 8086 | Module donations (enregistré sur Eureka en tant que `MemorIA-donation`) |
| **python code** | Python Flask | 5000 | Lanceur Python (scripts auxiliaires) |
| **MemorIA_Frontend** | Angular (nginx) | 4200 | Interface utilisateur |

---

## Démarrage rapide

### Pré-requis
- Docker Desktop
- ~8 Go de RAM libres

### Lancer tout l’écosystème

```bash
docker compose up --build
```

### URLs utiles une fois démarré

| Service | URL |
|---|---|
| Frontend | http://localhost:4200 |
| Gateway (unique point d’entrée API) | http://localhost:9090 |
| Eureka Dashboard | http://localhost:8761 |
| Keycloak Admin | http://localhost:8282 (admin / admin) |
| RabbitMQ Management | http://localhost:15672 (guest / guest) |
| PostgreSQL | `localhost:5432` (postgres / postgres) |

### Arrêter

```bash
docker compose down
```

Pour tout nettoyer (volumes inclus) :
```bash
docker compose down -v
```

---

## Variables d’environnement principales

Dans [docker-compose.yml](docker-compose.yml) :

| Variable | Défaut | Rôle |
|---|---|---|
| `DB_USER` / `DB_PASSWORD` / `DB_NAME` | `postgres / postgres / Memorias_db` | PostgreSQL |
| `RABBITMQ_USER` / `RABBITMQ_PASSWORD` | `guest / guest` | RabbitMQ |
| `KEYCLOAK_ADMIN` / `KEYCLOAK_ADMIN_PASSWORD` | `admin / admin` | Console Keycloak |

---

## Flux typique d’une requête

1. L’utilisateur se connecte sur le frontend → **Keycloak** renvoie un JWT.
2. Le frontend appelle `GET http://localhost:9090/api/patients/42` avec le JWT.
3. La **Gateway** valide le JWT (signature + issuer), regarde le chemin → route vers `MemorIA-backend-jesser`.
4. **Eureka** indique à la Gateway l’adresse réelle du service.
5. Le backend répond. Si besoin, il appelle un autre service via **Feign** (ex: pour récupérer l’utilisateur).
6. La Gateway renvoie la réponse au frontend.

---

## Structure du dépôt

```
.
├── docker-compose.yml          # Orchestration de tout
├── EurekaServ/                 # Service registry
├── Gateway/                    # API Gateway + SecurityConfig JWT
├── keycloak/import/            # Export realm Keycloak (auto-import)
├── MemorIA_Backend/            # Service users/auth/notifications
├── MemorIA_Backend2/           # Traitements, géoloc, alertes
├── MemorIA_Backendgestioncommunaute/
├── MemorIA_Backendgestionactivitepublication/
├── MemorIA_BackendJesser/      # Dossiers médicaux
├── MemorIA_BackendFatma/       # Planning, chat
├── memoria-backendOS/          # Rendez-vous
├── cognitive-test-module-beckend/
├── MemorIA_NodeDonation/       # Node.js
├── python code/                # Flask
├── MemorIA_Frontend/           # Angular
└── uploads/                    # Fichiers uploadés
```
