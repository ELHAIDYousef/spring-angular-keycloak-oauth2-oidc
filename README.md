# Activité Pratique N°5 - Sécurité des systèmes distribués - Oauth2, OIDC, Keycloak

**Mohamed YOUSSFI**

Travail à faire (Voir vidéo : https://www.youtube.com/watch?v=GkdfhMiok3c)

**Partie 1 :**
1. Télécharger Keycloak 19
2. Démarrer Keycloak
3. Créer un compte Admin
4. Créer une Realm
5. Créer un client à sécuriser
6. Créer des utilisateurs
7. Créer des rôles
8. Affecter les rôles aux utilisateurs
9. Avec PostMan :
   - Tester l'authentification avec le mot de passe
   - Analyser les contenus des deux JWT Access Token et Refresh Token
   - Tester l'authentification avec le Refresh Token
   - Tester l'authentification avec Client ID et Client Secret
   - Changer les paramètres des Tokens Access Token et Refresh Token

**Part 2 :** Sécuriser une architecture micro-service Spring Angular avec Keycloak :
1. https://www.youtube.com/watch?v=33B_nQgQaSs
2. https://www.youtube.com/watch?v=YQRYMKbfJTA

---

## Architecture

```mermaid
graph LR
    U[Navigateur] --> A[Angular 21 :4300]
    A -->|login Authorization Code + PKCE| K[Keycloak 19 :8080<br/>ecom-realm]
    A -->|Bearer token| O[order-service :8088]
    A -->|Bearer token| I[inventory-service :8087]
    O -->|Feign + même token| I
    O -.->|clés publiques JWKS| K
    I -.->|clés publiques JWKS| K
    P[Postman / Newman] -->|password, refresh, client credentials| K
```

## Technologies et versions

| Élément | Version utilisée |
|---|---|
| Keycloak | 19.0.3 (image Docker `quay.io/keycloak/keycloak`) |
| Java | 21 |
| Spring Boot | 4.1.3 |
| Spring Cloud (OpenFeign) | 2025.1.5 |
| springdoc-openapi | 3.2.1 |
| Maven (wrapper) | 3.9.11 |
| Angular | 21.2 |
| keycloak-angular | 21.0.0 |
| keycloak-js | 26.2.5 |
| Bootstrap / bootstrap-icons | 5.3.9 / 1.13.2 |
| Tests | Postman, Newman, Playwright |

## Ports

| Service | Port |
|---|---|
| Keycloak | 8080 |
| inventory-service | 8087 |
| order-service | 8088 |
| Angular | 4300 (le port 4200 était pris par un autre projet) |

## Utilisateurs de démonstration

Ce sont des données de test locales.

| Compte | Mot de passe | Rôles |
|---|---|---|
| `admin` (console Keycloak) | `admin` | administrateur Keycloak |
| `user1` | `1234` | `USER` et `ADMIN` |
| `user2` | `1234` | `USER` |

## Comment lancer le projet

Ordre : Keycloak, script du realm, inventory-service, order-service, Angular.

1. **Keycloak** : à la racine, lancer `docker compose up -d`. Attendre que `http://localhost:8080` réponde. La première fois, créer le compte `admin` / `admin` sur la page d'accueil.
2. **Realm** : si le realm `ecom-realm` n'existe pas, lancer `keycloak/setup-realm.sh`. Il crée le realm, les rôles, les clients `ecom-client` et `ecom-client-ang` et les deux utilisateurs.
3. **inventory-service** : dans le dossier `inventory-service`, lancer `./mvnw spring-boot:run` (port 8087).
4. **order-service** : dans le dossier `order-service`, lancer `./mvnw spring-boot:run` (port 8088).
5. **Angular** : dans le dossier `ecom-app-angular`, lancer `npm install` puis `npx ng serve`. Ouvrir `http://localhost:4300`.

Les adresses ont des valeurs par défaut dans `application.properties` (variables `KEYCLOAK_ISSUER_URI`, `KEYCLOAK_JWK_SET_URI`, `INVENTORY_SERVICE_URL`).

### Le secret du client pour Postman

Le secret de `ecom-client` n'est **jamais** dans Git. Pour le lire : console Keycloak, realm `ecom-realm`, Clients, `ecom-client`, onglet Credentials, Client secret. Ensuite, importer dans Postman la collection `postman/TP5-Keycloak.postman_collection.json` et l'environnement `postman/ecom-realm.example.postman_environment.json`, puis remplacer `client_secret` par le vrai secret. Pour Newman, on peut copier l'environnement d'exemple en `ecom-realm.local.postman_environment.json` (ce fichier est ignoré par Git).

Le dossier 6 de la collection suppose les durées modifiées (2 minutes et 15 minutes, Revoke Refresh Token activé). Voir `docs/02-tokens-postman.md`.

## Checklist de l'énoncé

### Partie 1

| N° | Demande | Fait | Où | Document | Capture |
|---|---|---|---|---|---|
| 1 | Télécharger Keycloak 19 | Oui | `docker-compose.yml` (image 19.0.3) | `docs/01-keycloak-setup.md`, étape 1 | `docs/outputs/01-keycloak-start.txt` |
| 2 | Démarrer Keycloak | Oui | `docker compose up -d` | `docs/01-keycloak-setup.md`, étape 2 | `docs/outputs/01-keycloak-start.txt` |
| 3 | Créer un compte Admin | Oui | page d'accueil de Keycloak | étape 3 | `01`, `02`, `03` |
| 4 | Créer une Realm | Oui | `ecom-realm` | étape 4 | `04`, `05` |
| 5 | Créer un client à sécuriser | Oui | `ecom-client` | étape 5 | `06`, `07`, `08`, `09` |
| 6 | Créer des utilisateurs | Oui | `user1`, `user2` | étape 6 | `10`, `11`, `12` |
| 7 | Créer des rôles | Oui | `USER`, `ADMIN` | étape 7 | `13`, `14` |
| 8 | Affecter les rôles aux utilisateurs | Oui | Role mapping | étape 8 | `15`, `16`, `17` |
| 9a | Postman : authentification avec mot de passe | Oui | dossier 1 de la collection | `docs/02-tokens-postman.md` | sortie Newman `docs/outputs/02-newman-part1.txt` |
| 9b | Analyser les JWT Access Token et Refresh Token | Oui | tokens décodés | `docs/02-tokens-postman.md`, partie A | tableaux de claims |
| 9c | Authentification avec le Refresh Token | Oui | dossier 2 | partie A | `docs/outputs/02-newman-part1.txt` |
| 9d | Authentification avec Client ID et Client Secret | Oui | dossier 3 | partie A | `docs/outputs/02-newman-part1.txt` |
| 9e | Changer les paramètres des tokens | Oui | dossier 6, réglages du realm | partie B | `19` à `23` |

### Partie 2

| Demande | Fait | Où | Document | Capture |
|---|---|---|---|---|
| Micro-service inventory sécurisé | Oui | `inventory-service` | `docs/03-secured-microservices.md` | `docs/outputs/03-newman-microservices.txt` |
| Micro-service order sécurisé (Feign + relais du token) | Oui | `order-service` | `docs/03-secured-microservices.md` | `24` |
| Front Angular avec connexion Keycloak | Oui | `ecom-app-angular` | `docs/04-angular-keycloak.md` | `28` à `36` |
| Rôles dans Angular (ADMIN, USER) | Oui | garde de route et barre de navigation | `docs/04-angular-keycloak.md` | `33`, `34`, `35` |

## Documentation

| Document | Contenu |
|---|---|
| [docs/01-keycloak-setup.md](docs/01-keycloak-setup.md) | Installer et configurer Keycloak 19 |
| [docs/02-tokens-postman.md](docs/02-tokens-postman.md) | Tokens, Postman, durées des tokens |
| [docs/03-secured-microservices.md](docs/03-secured-microservices.md) | Micro-services Spring sécurisés |
| [docs/04-angular-keycloak.md](docs/04-angular-keycloak.md) | Angular et Keycloak |

## Quelques captures

![Création du realm](docs/images/05-realm-created.png)

![Les rôles](docs/images/14-realm-roles.png)

![Swagger de order-service](docs/images/24-swagger-order-service.png)

![Page de connexion Keycloak](docs/images/29-keycloak-login-page.png)

![Détails d'une commande](docs/images/32-order-details.png)

![user2 non autorisé sur Products](docs/images/35-not-authorized-user2.png)

---
**Réalisé par :** Yousef ELHAID  
Élève ingénieur en 3ᵉ année — Génie Logiciel et Systèmes d'Information Distribués (GLSID)  
École Normale Supérieure de l'Enseignement Technique (ENSET) Mohammedia — Université Hassan II de Casablanca  
Encadrant : Pr. Mohamed YOUSSFI — Année universitaire 2026–2027  
GitHub : [ELHAIDYousef](https://github.com/ELHAIDYousef)
