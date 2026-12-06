# 2. Tester les tokens avec Postman

Ce document couvre l'étape 9 de la **Partie 1** : tester l'authentification avec Postman, analyser les JWT, utiliser le Refresh Token, utiliser Client ID + Client Secret, changer la durée des tokens.

Les fichiers sont dans le dossier `postman/` : la collection `TP5-Keycloak.postman_collection.json` et un environnement d'exemple. Le vrai environnement `ecom-realm.local.postman_environment.json` contient le secret : il est **ignoré par Git**. Les tests ont été lancés avec Newman. La sortie est dans `docs/outputs/02-newman-part1.txt`.

# Partie A : les tokens

## Les types de grant

| Grant | Qui l'utilise | Paramètres envoyés | Refresh token ? | Testé |
|---|---|---|---|---|
| `password` | Test rapide avec un utilisateur (Postman) | client_id, client_secret, username, password | Oui | Oui (dossier 1) |
| `refresh_token` | Obtenir un nouvel Access Token sans redemander le mot de passe | client_id, client_secret, refresh_token | Oui (nouveau) | Oui (dossier 2) |
| `client_credentials` | Une application parle à une autre, sans utilisateur | client_id, client_secret | Non | Oui (dossier 3) |
| `authorization_code` + PKCE | Application Angular (Partie 2), navigateur | code, code_verifier, client_id | Oui | Oui, dans le navigateur (doc 04) |

Le grant `password` est pratique pour un TP, mais il est déconseillé en production : l'application voit le mot de passe.

### Grant password

```mermaid
sequenceDiagram
    participant P as Postman
    participant K as Keycloak
    P->>K: POST /token (password, username, password, client_id, client_secret)
    K->>K: Vérifie le client et l'utilisateur
    K-->>P: access_token, refresh_token, expires_in
```

### Grant refresh_token

```mermaid
sequenceDiagram
    participant P as Postman
    participant K as Keycloak
    P->>K: POST /token (refresh_token, client_id, client_secret)
    K->>K: Vérifie que la session est active
    K-->>P: nouvel access_token et nouveau refresh_token
```

### Grant client_credentials

```mermaid
sequenceDiagram
    participant P as Postman (le client)
    participant K as Keycloak
    P->>K: POST /token (client_credentials, client_id, client_secret)
    K->>K: Vérifie le secret
    K-->>P: access_token du compte de service (pas de refresh token)
```

## Les requêtes Postman

Toutes les adresses commencent par `{{keycloak_url}}/realms/{{realm}}/protocol/openid-connect`. Le résultat réel vient de Newman (35 tests, 0 échec).

| Requête | Méthode et chemin | Champs du formulaire | Résultat attendu | Résultat réel |
|---|---|---|---|---|
| 1.1 user1 password | POST `/token` | grant_type=password, client_id, client_secret, username, password | 200, tokens, rôles USER et ADMIN | 200, OK |
| 1.2 user2 password | POST `/token` | idem avec user2 | 200, rôle USER seulement | 200, OK |
| 1.3 user1 avec openid | POST `/token` | idem + scope=openid | 200, un `id_token` en plus | 200, OK |
| 1.4 mauvais mot de passe | POST `/token` | mot de passe faux | 401 `invalid_grant` | 401, OK |
| 2.1 refresh | POST `/token` | grant_type=refresh_token, refresh_token | 200, nouveau token différent | 200, OK |
| 3.1 client credentials | POST `/token` | grant_type=client_credentials, client_id, client_secret | 200, pas de refresh token, `service-account-ecom-client` | 200, OK |
| 3.2 mauvais secret | POST `/token` | secret faux | 401 | 401 `unauthorized_client`, OK |
| 4.1 UserInfo | GET `/userinfo` | en-tête Bearer | 200, infos de user1 | 200, OK |
| 4.2 Introspection | POST `/token/introspect` | token, Basic auth client | `active: true` | 200, `active: true`, OK |
| 5.1 Logout | POST `/logout` | client_id, client_secret, refresh_token | 204 | 204, OK |
| 5.2 refresh après logout | POST `/token` | le même refresh_token | 400 `invalid_grant`, session not active | 400, OK |

Les scripts de test enregistrent les tokens dans des variables de la collection : `access_token`, `refresh_token`, `id_token`.

## Anatomie d'un JWT

Un JWT (JSON Web Token) a **trois parties** séparées par des points : **en-tête . charge utile . signature**.

| Partie | Contenu | Encodage |
|---|---|---|
| En-tête (header) | Algorithme (`alg`), type (`typ`), identifiant de clé (`kid`) | JSON puis Base64URL |
| Charge utile (payload) | Les « claims » : qui, pour qui, jusqu'à quand, quels rôles | JSON puis Base64URL |
| Signature | Preuve que le token n'a pas été modifié | Binaire en Base64URL |

Base64URL n'est **pas** du chiffrement : tout le monde peut lire le contenu (par exemple sur jwt.io). Seule la signature empêche de le modifier.

Dans notre Keycloak, l'Access Token et l'ID Token sont signés en **RS256** : Keycloak signe avec la **clé privée** du realm. Les applications vérifient avec la **clé publique** donnée par l'adresse `/protocol/openid-connect/certs`. Le Refresh Token observé est signé en **HS256** (clé secrète interne du realm) : seul Keycloak peut le vérifier. C'est normal, car il n'est destiné qu'à Keycloak.

## Les claims du vrai Access Token (user1)

Valeurs lues dans un vrai token (`typ` = `Bearer`, `alg` = RS256).

| Claim | Valeur réelle | Sens |
|---|---|---|
| `iss` | `http://localhost:8080/realms/ecom-realm` | L'émetteur : le realm |
| `sub` | `2d50c1a3-…-10f2` | Identifiant unique de l'utilisateur |
| `aud` | `account` | Pour qui est le token |
| `azp` | `ecom-client` | Le client qui a demandé le token |
| `typ` | `Bearer` | Type de token |
| `iat` | 2026-12-08 11:12:59 | Date de création |
| `exp` | 2026-12-08 11:17:59 | Date d'expiration (5 minutes plus tard) |
| `jti` | identifiant unique | Identifiant du token |
| `scope` | `openid email profile` | Droits demandés |
| `realm_access` | USER, ADMIN, offline_access, uma_authorization, default-roles-ecom-realm | Les rôles du realm. C'est ce que lit Spring |
| `resource_access` | `account`: manage-account, view-profile… | Rôles propres à un client |
| `preferred_username` | `user1` | Nom de connexion |
| `name`, `given_name`, `family_name` | Ahmed ALAMI | Nom |
| `email`, `email_verified` | user1@gmail.com, vrai | Email |
| `sid`, `session_state` | identifiant de session | Lien avec la session Keycloak |
| `acr` | 1 | Niveau d'authentification |

## Les claims du vrai Refresh Token

Signé en HS256. Il ne contient **pas** de rôles ni de nom.

| Claim | Valeur réelle | Sens |
|---|---|---|
| `iss` | `http://localhost:8080/realms/ecom-realm` | Émetteur |
| `aud` | `http://localhost:8080/realms/ecom-realm` | Destinataire : Keycloak lui-même |
| `sub` | identique à l'Access Token | L'utilisateur |
| `typ` | `Refresh` | Type de token |
| `azp` | `ecom-client` | Le client |
| `iat` / `exp` | 11:12:59 / 11:42:59 | Valable 30 minutes |
| `scope` | `openid email profile` | Droits |
| `sid`, `session_state` | identifiant de session | Session liée |
| `jti` | identifiant unique | Identifiant |

## Les claims du vrai ID Token

Obtenu avec `scope=openid`. Il dit **qui** est l'utilisateur.

| Claim | Valeur réelle | Sens |
|---|---|---|
| `typ` | `ID` | Type de token |
| `aud` | `ecom-client` | Destiné à l'application cliente |
| `azp` | `ecom-client` | Le client |
| `iss`, `sub` | comme ci-dessus | Émetteur, utilisateur |
| `at_hash` | valeur courte | Empreinte de l'Access Token associé |
| `preferred_username`, `name`, `email`, `email_verified` | user1, Ahmed ALAMI, user1@gmail.com, vrai | Identité |
| `iat`, `exp` | 11:12:59, 11:17:59 | Durée 5 minutes |
| `sid`, `acr` | session, 1 | Session et niveau |
| rôles | **absents** | L'ID Token ne porte pas `realm_access` |

## Comparaison

| | Access Token | Refresh Token | ID Token |
|---|---|---|---|
| Rôle | Appeler les API | Obtenir un nouvel Access Token | Dire qui est l'utilisateur |
| Qui le lit | Les services (resource servers) | Seulement Keycloak | L'application cliente |
| Durée (défaut) | 5 minutes | 30 minutes | 5 minutes |
| Algorithme observé | RS256 | HS256 | RS256 |
| Rôles dedans | Oui (`realm_access`) | Non | Non |

# Partie B : changer la durée des tokens

Menu : **Realm settings**, onglet **Tokens** (durée de l'Access Token, option Revoke Refresh Token) et onglet **Sessions** (durée du Refresh Token, via la session SSO).

## Avant et après

| Réglage | Où | Avant (défaut) | Après (test) | Effet observé |
|---|---|---|---|---|
| Access Token Lifespan | Tokens | 5 minutes | 2 minutes | `expires_in` passe de 300 à 120 |
| SSO Session Idle | Sessions | 30 minutes | 15 minutes | `refresh_expires_in` passe de 1800 à 900 |
| Revoke Refresh Token | Tokens | Off | On (Reuse 0) | Un ancien Refresh Token réutilisé est refusé |

![Réglages avant](images/19-tokens-settings-before.png)

![Durée de l'Access Token après](images/20-tokens-settings-after.png)

![Session SSO après](images/21-sessions-settings-after.png)

![Revoke Refresh Token activé](images/22-revoke-refresh-token.png)

## Ce que chaque réglage contrôle

| Réglage | Ce qu'il contrôle |
|---|---|
| Access Token Lifespan | Combien de temps l'Access Token est valable. Après, les API le refusent. |
| SSO Session Idle | Combien de temps la session peut rester sans activité. Ce temps limite la vie du Refresh Token. |
| Revoke Refresh Token | Chaque Refresh Token ne sert qu'une fois. Le refresh donne un nouveau Refresh Token. |
| Refresh Token Max Reuse | Nombre de réutilisations permises quand Revoke est On (0 = aucune). |

## Pourquoi un Access Token court et un Refresh Token plus long ?

Un Access Token est envoyé à chaque appel d'API. S'il est volé, il ne sert que quelques minutes. Le Refresh Token voyage rarement (seulement vers Keycloak) et permet de rester connecté sans retaper le mot de passe. On gagne en sécurité et en confort.

## La rotation avec Revoke Refresh Token

Avec Revoke On, chaque refresh donne un **nouveau** Refresh Token et l'ancien devient inutilisable. Si un voleur rejoue un ancien token, Keycloak le refuse. Le test Newman 6.3 le prouve : réutiliser le premier Refresh Token donne 400 `invalid_grant`.

## Résultats réels (Newman, dossier 6)

| Requête | Résultat |
|---|---|
| 6.1 password grant | `expires_in` = 120 et `refresh_expires_in` = 900 : OK |
| 6.2 refresh avec le premier token | 200, nouveau Refresh Token : OK |
| 6.3 réutilisation de l'ancien token | 400 `invalid_grant` : OK |
| 6.4 Access Token après 125 secondes | 401 : OK |

La sortie complète est dans `docs/outputs/02-newman-token-settings.txt`.

## Valeurs restaurées

Pour la suite du TP, les valeurs par défaut sont remises : Access Token 5 minutes, SSO Session Idle 30 minutes, Revoke Refresh Token Off.

![Réglages restaurés](images/23-tokens-settings-restored.png)

Piège rencontré : dans la console Keycloak 19, enregistrer l'onglet Sessions peut écraser la valeur de l'onglet Tokens modifiée juste avant. Il faut recharger la page entre deux enregistrements et vérifier le résultat.
