# 1. Installer et configurer Keycloak 19

Ce document suit la **Partie 1** de l'énoncé, étapes 1 à 8. Les captures d'écran viennent de la vraie installation faite dans ce projet.

## C'est quoi Keycloak ?

Keycloak est un serveur d'**identité et de gestion des accès** (IAM). Il gère qui est l'utilisateur et ce qu'il a le droit de faire. Il offre aussi le **SSO** (Single Sign-On) : on se connecte une seule fois, puis on accède à plusieurs applications.

Une image de la vie de tous les jours : Keycloak est le **guichet de sécurité d'un aéroport**. Il vérifie ta pièce d'identité une seule fois, puis te donne une **carte d'embarquement** (le token). Ensuite, chaque porte (chaque application) regarde seulement la carte. Elle n'a plus besoin de te redemander ton passeport.

## OAuth2 et OpenID Connect en mots simples

| Sujet | OAuth2 | OpenID Connect (OIDC) |
|---|---|---|
| Question | « Que peut faire cette application ? » | « Qui est cet utilisateur ? » |
| Rôle | **Autorisation** (délégation d'accès) | **Authentification** (identité) |
| Token principal | Access Token | ID Token (en plus de l'Access Token) |
| Lien | Base du protocole | Couche ajoutée **au-dessus** d'OAuth2 |

## Vocabulaire du projet

| Mot | Sens simple | Dans ce projet |
|---|---|---|
| Realm | Un espace isolé avec ses propres utilisateurs, rôles et clients | `ecom-realm` |
| Client | Une application qui demande à Keycloak de sécuriser l'accès | `ecom-client` (Partie 1), `ecom-client-ang` (Angular) |
| Rôle | Un droit donné à un utilisateur | `USER`, `ADMIN` |
| Utilisateur | Une personne qui se connecte | `user1`, `user2` |

```mermaid
graph TD
    KC[Keycloak 19]
    KC --> M[Realm master - compte admin]
    KC --> R[Realm ecom-realm]
    R --> C1[Client ecom-client - confidentiel]
    R --> C2[Client ecom-client-ang - public, Angular]
    R --> RO1[Rôle USER]
    R --> RO2[Rôle ADMIN]
    R --> U1[user1 Ahmed ALAMI]
    R --> U2[user2 Sara BENNANI]
    U1 --> RO1
    U1 --> RO2
    U2 --> RO1
```

## Étape 1 : télécharger Keycloak 19

Le professeur télécharge le zip. Nous, nous utilisons **Docker Compose** (notre ajout). Télécharger l'image `quay.io/keycloak/keycloak:19.0.3` revient à télécharger Keycloak 19. L'image contient sa propre Java 17, car Keycloak 19 ne supporte pas Java 21.

## Étape 2 : démarrer Keycloak

Le fichier `docker-compose.yml` est à la racine. Le service s'appelle `keycloak` et le conteneur `tp5-keycloak`. Il démarre en mode `start-dev`. Les données sont dans un volume Docker : le realm reste après un redémarrage.

Notre ajout : `network_mode: host`. La page d'accueil de Keycloak propose « créer un admin » seulement aux requêtes locales. Avec le réseau hôte, Keycloak voit une requête locale, comme sur le portable du professeur.

On lance avec la commande `docker compose up -d`. Keycloak est prêt quand l'adresse `http://localhost:8080/realms/master/.well-known/openid-configuration` répond. La preuve du démarrage (version 19.0.3, profil dev) est dans `docs/outputs/01-keycloak-start.txt`.

## Étape 3 : créer un compte Admin

Ouvrir `http://localhost:8080`. Sur la page d'accueil, remplir le formulaire : utilisateur `admin`, mot de passe `admin` (donnée de test locale).

![Formulaire de création de l'admin](images/01-welcome-create-admin.png)

Après la validation, le message « User created » apparaît.

![Admin créé](images/02-admin-user-created.png)

Ensuite, cliquer sur « Administration Console » et se connecter.

![Connexion à la console d'administration](images/03-admin-console-login.png)

## Étape 4 : créer un Realm

Menu : liste des realms en haut à gauche, puis **Create Realm**. Champ : **Realm name** = `ecom-realm`. Cliquer sur **Create**.

![Création du realm](images/04-create-realm.png)

![Realm créé](images/05-realm-created.png)

## Étape 5 : créer un client à sécuriser

Menu : **Clients**, puis **Create client**. L'assistant a deux écrans.

1. **General settings** : Client type `OpenID Connect`, Client ID `ecom-client`.

![Réglages généraux du client](images/06-client-general-settings.png)

2. **Capability config** : Client authentication **On** (client confidentiel, il a un secret), Authorization Off. Cases cochées : Standard flow, Direct access grants et **Service accounts roles** (nécessaire pour le test Client ID + Client Secret).

![Capacités du client](images/07-client-capability-config.png)

Ensuite, sur la page du client, onglet **Settings**, section Access settings : Valid redirect URIs = `https://oauth.pstmn.io/v1/callback`. Cette adresse permet d'essayer le flux Authorization Code dans Postman.

![Réglages d'accès du client](images/08-client-access-settings.png)

L'onglet **Credentials** montre le **Client secret**. Il est masqué sur la capture. Il ne doit **jamais** être publié ni mis dans Git.

![Onglet Credentials, secret masqué](images/09-client-credentials.png)

## Étape 6 : créer des utilisateurs

Menu : **Users**, puis **Add user**. Pour `user1` : Username `user1`, Email `user1@gmail.com`, First name `Ahmed`, Last name `ALAMI`, Email verified **On**.

![Création de user1](images/10-create-user1.png)

Puis onglet **Credentials**, bouton **Set password** : mot de passe `1234`, **Temporary Off**. Si Temporary reste On, Keycloak exige un changement de mot de passe et la réponse du token est « Account is not fully set up ». Nous avons rencontré ce cas pendant le travail.

![Définir le mot de passe](images/11-set-password.png)

`user2` est créé de la même façon : `user2@gmail.com`, Sara BENNANI, mot de passe `1234`.

![Liste des utilisateurs](images/12-users-list.png)

## Étape 7 : créer des rôles

Menu : **Realm roles**, puis **Create role**. Créer `USER` puis `ADMIN`.

![Création d'un rôle](images/13-create-role.png)

![Rôles du realm](images/14-realm-roles.png)

## Étape 8 : affecter les rôles aux utilisateurs

Menu : **Users**, choisir l'utilisateur, onglet **Role mapping**, bouton **Assign role**. On coche les rôles puis **Assign**.

| Utilisateur | Rôles |
|---|---|
| `user1` | `USER` et `ADMIN` |
| `user2` | `USER` |

![user1 : choix des rôles](images/15-user1-assign-roles.png)

![user1 : rôles affectés](images/16-user1-role-mapping.png)

![user2 : rôle affecté](images/17-user2-role-mapping.png)

## Refaire toute la configuration avec le script

Le script `keycloak/setup-realm.sh` recrée le realm, les rôles, le client `ecom-client` et les deux utilisateurs avec `kcadm.sh` (par `docker exec`). Il saute ce qui existe déjà : on peut le relancer sans risque.

Variables possibles (avec valeurs par défaut) : `KC_CONTAINER` (`tp5-keycloak`), `KC_ADMIN` (`admin`), `KC_ADMIN_PASSWORD` (`admin`), `DEMO_PASSWORD` (`1234`), `REALM` (`ecom-realm`).

Le script **n'affiche jamais** le secret du client. On le lit dans la console : Clients, `ecom-client`, Credentials.

Notre ajout par rapport au professeur : le script, Docker Compose et le réseau hôte. Le professeur fait tout à la main avec le zip.
