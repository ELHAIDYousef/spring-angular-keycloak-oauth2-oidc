# 4. Angular et Keycloak

Ce document explique le front Angular `ecom-app-angular` et sa connexion à Keycloak. Il suit les deux vidéos du professeur, avec les versions récentes : **Angular 21**, **keycloak-angular 21** et **keycloak-js 26** (le professeur utilise Angular 17 à 19 et keycloak-angular 15 à 19).

Notre ajout : l'application tourne sur le port **4300**, car le port 4200 est pris par un autre projet sur cette machine. Si le port 4200 est libre chez vous, changez-le dans `angular.json`, dans le client Keycloak `ecom-client-ang` (redirect URI et web origin) et dans le script `setup-realm.sh` (variable `ANGULAR_URL`).

## Le client public ecom-client-ang

Angular tourne dans le navigateur. Tout le code est visible par l'utilisateur. Un **secret** y serait donc public : ce serait inutile. Le client est donc **public** (Client authentication Off), sans secret. La sécurité vient de **PKCE**.

| Réglage | Valeur | Pourquoi |
|---|---|---|
| Client authentication | Off (client public) | Pas de secret dans le navigateur |
| Standard flow | Activé | Authorization Code |
| Direct access grants | Désactivé | Le mot de passe ne passe jamais par Angular |
| Valid redirect URIs | `http://localhost:4300/*` | Keycloak renvoie l'utilisateur seulement ici |
| Valid post logout redirect URIs | `+` | Mêmes adresses que les redirect URIs après la déconnexion |
| Web origins | `http://localhost:4300` | Autorise les appels du navigateur (CORS) |
| PKCE Code Challenge Method | `S256` | Protège le code d'autorisation |

![Capacités du client Angular](images/25-angular-client-capability.png)

![Accès du client Angular](images/26-angular-client-access-settings.png)

![PKCE S256](images/27-angular-client-pkce.png)

## Authorization Code + PKCE

PKCE (Proof Key for Code Exchange) ajoute une preuve au flux. Angular invente un mot secret **à usage unique** (`code_verifier`), envoie son empreinte (`code_challenge`) au début, puis le mot lui-même à la fin. Si quelqu'un vole le code d'autorisation en route, il ne peut pas l'échanger : il n'a pas le mot secret.

```mermaid
sequenceDiagram
    participant U as Utilisateur
    participant A as Angular (navigateur)
    participant K as Keycloak
    participant O as order-service
    U->>A: Clique sur Login
    A->>A: Crée code_verifier et code_challenge (S256)
    A->>K: Redirection /auth (client_id, code_challenge, redirect_uri)
    K->>U: Page de connexion
    U->>K: user1 / 1234
    K->>A: Redirection avec un code
    A->>K: POST /token (code, code_verifier)
    K->>K: Compare l'empreinte du code_verifier
    K-->>A: access_token, refresh_token, id_token
    A->>O: GET /api/orders (Bearer access_token)
    O-->>A: Les commandes
```

## Les pièces de keycloak-angular

| Pièce | Fichier | Rôle |
|---|---|---|
| `provideKeycloak` | `app.config.ts` | Donne l'adresse de Keycloak, le realm, le client. Lance l'initialisation au démarrage |
| `onLoad: 'check-sso'` | `app.config.ts` | Vérifie en silence si l'utilisateur est déjà connecté, sans le forcer à se connecter. La page d'accueil reste publique |
| `silentCheckSsoRedirectUri` | `public/silent-check-sso.html` | Petite page chargée dans un iframe caché pour faire cette vérification |
| `withAutoRefreshToken` | `app.config.ts` | Renouvelle l'Access Token avant son expiration avec le Refresh Token |
| `includeBearerTokenInterceptor` | `app.config.ts` | Ajoute `Authorization: Bearer …` aux appels HTTP |
| `createInterceptorCondition` | `app.config.ts` | Limite l'intercepteur aux adresses `http://localhost:8087` et `http://localhost:8088`. Le token n'est jamais envoyé ailleurs |
| `createAuthGuard` | `guards/authorization.guard.ts` | Garde de route : voir ci-dessous |
| `KEYCLOAK_EVENT_SIGNAL` | `ui/navbar/navbar.ts` | Signal des événements Keycloak : la barre de navigation se met à jour après connexion ou déconnexion |

### La garde de route

La garde `canActivateAuthRole` lit le rôle demandé dans les données de la route :

1. si l'utilisateur n'est pas connecté, elle appelle `keycloak.login` avec l'adresse demandée comme retour ;
2. s'il est connecté et que `grantedRoles.realmRoles` contient le rôle, elle laisse passer ;
3. sinon, elle redirige vers `/not-authorized`.

## Pages et rôles

| Page | Adresse | Rôle exigé | Menu |
|---|---|---|---|
| Accueil | `/` | aucun | Home |
| Produits | `/products` | `ADMIN` | Products (visible seulement pour `ADMIN`) |
| Commandes | `/orders` | `USER` | Orders (visible si connecté) |
| Détails d'une commande | `/order-details/:id` | `USER` | lien depuis Orders |
| Non autorisé | `/not-authorized` | aucun | |

La barre de navigation cache le lien Products avec `hasRealmRole('ADMIN')`. Mais cacher un lien ne protège rien : la vraie protection est la garde de route côté Angular, et surtout les règles `@PreAuthorize` côté Spring.

## Captures d'écran

Accueil sans connexion, puis la page de connexion Keycloak :

![Accueil anonyme](images/28-home-anonymous.png)

![Page de connexion Keycloak](images/29-keycloak-login-page.png)

`user1` connecté (menu Products visible car il a le rôle `ADMIN`) :

![Accueil user1](images/30-home-user1.png)

![Commandes de user1](images/31-orders-user1.png)

![Détails d'une commande](images/32-order-details.png)

![Produits (ADMIN)](images/33-products-admin.png)

`user2` n'a que le rôle `USER` : pas de menu Products, et l'adresse `/products` mène à la page non autorisée :

![Barre de navigation de user2](images/34-navbar-user2-no-products.png)

![Page non autorisée pour user2](images/35-not-authorized-user2.png)

Après la déconnexion :

![Après déconnexion](images/36-after-logout.png)

Test automatique avec Playwright : chaque appel vers les ports 8087 et 8088 portait bien l'en-tête `Authorization: Bearer …`.

## Changements entre keycloak-angular 15 (professeur) et 21

| Sujet | Version 15 (professeur) | Version 21 (nous) |
|---|---|---|
| Initialisation | `KeycloakService` + `APP_INITIALIZER` | `provideKeycloak(...)` dans `app.config.ts` |
| Accès à Keycloak | `KeycloakService` | l'objet `Keycloak` de `keycloak-js`, injecté avec `inject(Keycloak)` |
| Intercepteur du token | `KeycloakBearerInterceptor` (classe) | `includeBearerTokenInterceptor` avec `INCLUDE_BEARER_TOKEN_INTERCEPTOR_CONFIG` |
| Garde | classe `KeycloakAuthGuard` | fonction `createAuthGuard` |
| Rôles | `roles` dans `data` | `role` dans `data`, test sur `grantedRoles.realmRoles` |
| Renouvellement du token | à faire à la main | `withAutoRefreshToken` |
| Composants | modules (`NgModule`) | composants autonomes (standalone), `inject()`, signaux |
| keycloak-js | 21 | 26 (fonctionne avec Keycloak 19 dans ce TP) |
