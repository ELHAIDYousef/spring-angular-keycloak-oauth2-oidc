# 3. Sécuriser les micro-services Spring

Ce document couvre la **Partie 2** côté serveur : deux micro-services Spring Boot protégés par Keycloak. Nous suivons le dépôt du professeur (`spring-angular-keycloak-master-IIBDCC`) : mêmes noms de classes, mêmes ports, mêmes chemins. Les packages sont au singulier (`entity`, `repository`, `client`, `interceptor`) : c'est notre convention.

## Architecture

```mermaid
graph LR
    A[Angular :4200] -->|Bearer token| O[order-service :8088]
    A -->|Bearer token| I[inventory-service :8087]
    O -->|Feign + même token| I
    A -->|login| K[Keycloak :8080 ecom-realm]
    O -.->|clés publiques JWKS, une fois| K
    I -.->|clés publiques JWKS, une fois| K
```

| Service | Port | Rôle | Base de données |
|---|---|---|---|
| `inventory-service` | 8087 | Les produits (P01 à P03) | H2 en mémoire |
| `order-service` | 8088 | Les commandes, avec les produits lus chez inventory | H2 en mémoire |

## Ce que fait un resource server

Un resource server est une API qui accepte seulement les requêtes avec un token valide. Pour chaque requête, Spring Security :

1. lit l'en-tête `Authorization: Bearer <token>` ;
2. vérifie la **signature** avec la clé publique du realm ;
3. vérifie la **date d'expiration** ;
4. vérifie l'**émetteur** (`iss` doit être le realm `ecom-realm`).

Il **n'appelle pas Keycloak à chaque requête**. Il télécharge les clés publiques (adresse `jwk-set-uri`) et les garde. C'est rapide, et l'API reste disponible même si Keycloak est lent.

Si le token manque ou est faux, la réponse est **401**. Si le token est valide mais le rôle manque, la réponse est **403**.

## La classe JwtAuthConverter

Elle transforme le token en droits Spring Security.

| Source dans le token | Droit créé | Exemple |
|---|---|---|
| `scope` | `SCOPE_` + nom | `SCOPE_email` |
| `realm_access.roles` | le nom du rôle, **sans** préfixe `ROLE_` | `USER`, `ADMIN` |
| `preferred_username` | nom de l'utilisateur (principal) | `user1` |

C'est pourquoi on écrit `hasAuthority('ADMIN')` et non `hasRole('ADMIN')`.

## Les règles d'accès

| Service | Endpoint | Rôle exigé | Sans token | `user1` (USER + ADMIN) | `user2` (USER) |
|---|---|---|---|---|---|
| inventory | GET `/api/products` | `ADMIN` | 401 | 200 | **403** |
| inventory | GET `/api/products/{id}` | `USER` | 401 | 200 | 200 |
| inventory | GET `/api/auth` | connecté | 401 | 200 | 200 |
| order | GET `/api/orders` | `USER` (notre ajout) | 401 | 200 | 200 |
| order | GET `/api/orders/{id}` | `USER` (notre ajout) | 401 | 200 | 200 |

Le professeur laissait les annotations `@PreAuthorize` en commentaire. Nous les avons activées. Le service des commandes n'avait pas de règle de rôle chez lui : c'est notre ajout.

## Le relais du token (token relay)

Quand `user2` demande les commandes, `order-service` doit lire les produits dans `inventory-service`. Cette API est aussi protégée. Il faut donc **passer le même token**. C'est le rôle de `FeignInterceptor`.

```mermaid
sequenceDiagram
    participant A as Angular
    participant O as order-service
    participant I as inventory-service
    A->>O: GET /api/orders (Bearer token)
    O->>O: Vérifie le token, rôle USER
    O->>I: GET /api/products/P01 (Feign + même Bearer token)
    I->>I: Vérifie le token, rôle USER
    I-->>O: Produit P01
    O-->>A: Commandes avec le nom des produits
```

Notre petite correction par rapport au professeur : l'intercepteur ajoute l'en-tête seulement si l'authentification est un `JwtAuthenticationToken`. Sinon (appel sans utilisateur) il ne plante pas.

### Sans l'intercepteur

Comme le professeur qui montre les erreurs exprès, nous avons testé une fois sans `FeignInterceptor` (état non committé). Résultat : `order-service` répond **500**. Dans ses logs : `FeignException$Unauthorized: [401] during [GET] to [http://localhost:8087/api/products/P01]`. L'inventaire a refusé l'appel car il n'y avait pas de token.

## Les classes principales

| Classe | Package | Rôle |
|---|---|---|
| `Product` | `entity` (inventory) et `model` (order) | Le produit : id, nom, prix, quantité |
| `Order`, `ProductItem`, `OrderState` | `entity` (order) | Commande (table `ORDERS`), ligne de commande, état |
| `InventoryRestClient` | `client` | Client Feign vers inventory (adresse dans `inventory.service.url`) |
| `FeignInterceptor` | `interceptor` | Ajoute le token aux appels Feign |
| `JwtAuthConverter`, `SecurityConfig` | `security` | Rôles du token, règles de sécurité, CORS |
| `ProductRestController`, `OrderRestController` | `web` | Les API REST |

Détails de `ProductItem` : le lien vers la commande est en écriture seule pour JSON (`WRITE_ONLY`) et exclu de `toString`, pour éviter une boucle infinie. Le champ `product` est `@Transient` : il n'est pas en base, il est rempli par Feign.

## Configuration

Dans `application.properties`, chaque adresse a une valeur par défaut :

| Propriété | Valeur par défaut |
|---|---|
| `spring.security.oauth2.resourceserver.jwt.issuer-uri` | `http://localhost:8080/realms/ecom-realm` (variable `KEYCLOAK_ISSUER_URI`) |
| `spring.security.oauth2.resourceserver.jwt.jwk-set-uri` | `…/protocol/openid-connect/certs` (variable `KEYCLOAK_JWK_SET_URI`) |
| `inventory.service.url` (order) | `http://localhost:8087` (variable `INVENTORY_SERVICE_URL`) |

Eureka et Config Server ne sont pas utilisés : le professeur les désactive.

## Changements Spring Boot 3 vers Spring Boot 4

| Sujet | Boot 3 (professeur) | Boot 4 (nous) |
|---|---|---|
| Starter web | `spring-boot-starter-web` | `spring-boot-starter-webmvc` |
| Resource server | `spring-boot-starter-oauth2-resource-server` | `spring-boot-starter-security-oauth2-resource-server` |
| Console H2 | incluse avec H2 | module `spring-boot-h2console` à ajouter |
| Constructeur `JwtAuthenticationToken` | accepte `getClaim(...)` | ambigu avec Security 7 : on utilise `getClaimAsString` |
| Réponse de `/api/auth` | on renvoie l'objet `Authentication` | Jackson 3 : on renvoie une `Map` (nom, droits, claims) |
| Feign `@PathVariable` | nom déduit | nom écrit : `@PathVariable("id")` |
| Packages | `entities`, `restclients`… | `entity`, `client`… (singulier) |

Versions : Spring Boot 4.1.3, Spring Cloud 2025.1.5, springdoc 3.2.1, Java 21.

## Résultats des tests

Sortie complète : `docs/outputs/03-newman-microservices.txt` (dossier 7 de la collection, 14 tests, 0 échec).

| Test | Résultat |
|---|---|
| inventory sans token | 401 |
| inventory `/api/products` avec `user2` | 403 |
| inventory `/api/products/P01` avec `user2` | 200, Computer |
| inventory `/api/products` avec `user1` | 200, 3 produits |
| order sans token | 401 |
| order `/api/orders` avec `user2` | 200, 5 commandes, chaque ligne a le nom du produit |
| order `/api/orders/{id}` avec `user2` | 200, 3 lignes avec détails |

Le dossier 6 (durées des tokens) demande les réglages modifiés dans Keycloak. Il échoue donc si on le rejoue avec les valeurs par défaut. Pour relancer seulement le dossier 7 avec Newman, on utilise l'option `--folder`.

Swagger de `order-service` (adresse `/swagger-ui/index.html`, public) :

![Swagger order-service](images/24-swagger-order-service.png)
