# Relais

[![CI](https://github.com/gherriy/relais/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/gherriy/relais/actions/workflows/ci.yml)

Relais est un service de notifications pour développeurs. Une application envoie un email avec un seul appel `POST /v1/notifications`. Relais met le message en file dans Kafka, l'envoie, réessaie en cas d'échec et garde l'historique de chaque tentative. Un tableau de bord Angular permet de suivre les envois, de relancer un envoi en échec et de gérer les clés d'API.

![Un envoi en échec relancé depuis le tableau de bord, puis envoyé à la tentative 4](docs/demo-relance.gif)

*Le serveur d'emails était coupé : les 3 essais automatiques ont échoué. Une fois le serveur rétabli, un clic sur « Réessayer maintenant » relance l'envoi, qui réussit à la tentative 4.*

## Fonctionnalités

- **API publique** `/v1/notifications` authentifiée par clé d'API, documentée avec OpenAPI (Swagger UI).
- **Envoi asynchrone** par Kafka, avec 3 essais espacés de 2 puis 4 secondes, puis le statut `ECHEC`.
- **Historique** de chaque tentative, avec la date et le type d'erreur.
- **Tableau de bord** : chiffres du jour, liste filtrable des envois, détail d'un envoi, relance d'un envoi en échec, création et révocation des clés d'API.
- **Comptes isolés** : chaque compte ne voit que ses propres envois et ses propres clés.

## Architecture

```mermaid
flowchart LR
    app([Application cliente]) -- "POST /v1/notifications<br>clé d'API" --> api
    web[relais-web<br>Angular] -- "/dashboard, JWT" --> api
    api[relais-api<br>Spring Boot] <--> db[(PostgreSQL)]
    api -- notifications.demandees --> kafka{{Kafka}}
    kafka -- notifications.demandees --> envoi[relais-envoi<br>Spring Boot]
    envoi -- SMTP --> mail[Serveur d'emails<br>Mailpit en local]
    envoi -- notifications.statuts --> kafka
    kafka -- notifications.statuts --> api
```

Le parcours d'une notification :

1. **relais-api** vérifie la clé d'API, enregistre la notification `EN_ATTENTE` dans PostgreSQL et répond `202 Accepted`.
2. Une fois la transaction validée, relais-api publie le message sur le topic `notifications.demandees`. La clé du message est l'id de la notification : tous les messages d'une notification vont dans la même partition, donc dans l'ordre.
3. **relais-envoi** lit le message et envoie l'email. En cas d'erreur, il réessaie après 2 secondes, puis 4 secondes.
4. Après chaque essai, relais-envoi publie le résultat sur `notifications.statuts`.
5. relais-api enregistre la tentative et met à jour le statut : `ENVOYEE`, ou `ECHEC` après le troisième essai raté.

Quelques choix techniques :

- **Enregistrer avant de publier.** Le message part dans Kafka seulement après le commit en base. Kafka ne reçoit donc jamais l'id d'une notification qui n'existe pas.
- **Consommateurs idempotents.** Kafka peut livrer deux fois le même message. relais-api ignore une tentative déjà enregistrée, grâce à une contrainte unique sur (notification, numéro).
- **Relance sûre.** La relance passe l'envoi de `ECHEC` à `EN_ATTENTE` en une seule requête SQL conditionnelle : deux clics simultanés ne peuvent pas relancer deux fois. Les tentatives continuent la numérotation (4, 5, 6).
- **Clés d'API.** Seuls un préfixe (`rl_live_`, `rl_test_`) et un hash sont stockés. La clé complète n'est affichée qu'une fois, à sa création.

## Démarrage rapide

Il suffit de Docker et Docker Compose.

```bash
cp .env.example .env    # puis choisir un mot de passe PostgreSQL et un secret JWT
docker compose --profile complet up --build
```

| Service | Adresse |
|---|---|
| Tableau de bord | http://localhost:4200 |
| API | http://localhost:8080 |
| Documentation de l'API (Swagger UI) | http://localhost:8080/swagger-ui.html |
| Emails reçus (Mailpit) | http://localhost:8025 |

## Essayer l'API

Créez un compte (ou inscrivez-vous dans le tableau de bord). La réponse contient votre première clé d'API, affichée une seule fois :

```bash
curl -s http://localhost:8080/auth/inscription \
  -H "Content-Type: application/json" \
  -d '{"nomProjet": "Mon appli", "email": "vous@exemple.fr", "motDePasse": "un-mot-de-passe-solide"}'
```

Envoyez une notification avec cette clé :

```bash
curl -s http://localhost:8080/v1/notifications \
  -H "Authorization: Bearer rl_test_..." \
  -H "Content-Type: application/json" \
  -d '{"canal": "EMAIL", "destinataire": "client@exemple.fr", "sujet": "Bienvenue", "contenu": "Merci pour votre inscription."}'
```

```json
{"id": "9de190bf-797f-4fa9-9e60-22cf9c1240ca", "statut": "EN_ATTENTE"}
```

Suivez son statut :

```bash
curl -s http://localhost:8080/v1/notifications/9de190bf-797f-4fa9-9e60-22cf9c1240ca \
  -H "Authorization: Bearer rl_test_..."
```

L'email arrive dans Mailpit (http://localhost:8025) et le statut passe à `ENVOYEE`. Le détail de chaque endpoint, avec ses codes de réponse, est dans Swagger UI.

## Captures

| Envois | Détail d'un envoi |
|---|---|
| ![Liste des envois avec les chiffres du jour](docs/envois.png) | ![Détail d'un envoi réussi à la troisième tentative](docs/detail.png) |

| Clés d'API | Connexion |
|---|---|
| ![Liste des clés d'API](docs/cles.png) | ![Écran de connexion](docs/connexion.png) |

## Développement

Prérequis : Java 25, Node.js 24, Docker. Maven n'est pas nécessaire, le projet fournit le Maven Wrapper (`./mvnw`).

Démarrer seulement PostgreSQL, Kafka et Mailpit :

```bash
docker compose up -d
```

Puis chaque application dans un terminal séparé, depuis la racine du projet :

| Application | Commande | Adresse |
|---|---|---|
| relais-api | `./mvnw -pl relais-api spring-boot:run` | http://localhost:8080 |
| relais-envoi | `./mvnw -pl relais-envoi spring-boot:run` | http://localhost:8081/actuator/health |
| relais-web | `cd relais-web && npm install && npm start` | http://localhost:4200 |

## Tests

```bash
./mvnw verify                                  # services Java, puis parcours de bout en bout
cd relais-web && npm test -- --watch=false     # tableau de bord
```

- **Tests unitaires** (JUnit 5, Mockito, AssertJ) pour les services, et `@WebMvcTest` pour les contrôleurs.
- **Tests d'intégration** avec Testcontainers : PostgreSQL et Kafka réels, sans simulation.
- **relais-e2e** lance relais-api et relais-envoi depuis leurs jars dans Docker, avec PostgreSQL, Kafka et Mailpit. Il vérifie un envoi réussi, un envoi en échec après 3 tentatives et une relance réussie.
- **Tableau de bord** : tests des composants et des services Angular.

La CI GitHub Actions lance tous ces tests à chaque pull request.

## Stack

- **Back-end** : Java 25, Spring Boot 4, Spring Data JPA, Flyway, Spring Security (JWT et clés d'API), Spring for Apache Kafka, springdoc-openapi
- **Front-end** : Angular 22 (composants standalone, signals), TypeScript strict, SCSS
- **Infrastructure** : PostgreSQL 18, Apache Kafka 4 (KRaft), Mailpit, Docker Compose, GitHub Actions

## Structure

```
relais/
├── pom.xml              pom parent Maven
├── relais-api/          API REST : comptes, clés d'API, notifications, sécurité
├── relais-envoi/        lit Kafka, envoie les emails, réessaie, publie les statuts
├── relais-web/          tableau de bord Angular, servi par nginx dans Docker
├── relais-e2e/          tests de bout en bout
├── docs/                captures et démo du README
└── docker-compose.yml   infrastructure de développement, et Relais complet avec le profil complet
```
