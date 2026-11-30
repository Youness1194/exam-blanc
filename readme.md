# Rapport : Système distribué CQRS / Event Sourcing avec Spring Boot, Axon, Kafka et Keycloak

**Filière :** GLSID — Génie du Logiciel et des Systèmes Informatiques Distribués  
**Encadrant :** Mohamed YOUSSFI  
**Étudiant :** Youness HATTABI

<div style="page-break-after: always;"></div>

## Table des matières

1. [Introduction](#1-introduction)
2. [Architecture technique](#2-architecture-technique)
3. [Modèle de données](#3-modèle-de-données)
4. [Mise en place d'Axon Server](#4-mise-en-place-daxon-server)
5. [Microservices métier (CQRS et Event Sourcing)](#5-microservices-métier-cqrs-et-event-sourcing)
6. [Infrastructure : Config, Eureka et Gateway](#6-infrastructure--config-eureka-et-gateway)
7. [Sécurité avec Keycloak](#7-sécurité-avec-keycloak)
8. [Analytique temps réel avec Kafka Streams](#8-analytique-temps-réel-avec-kafka-streams)
9. [Front-end React](#9-front-end-react)
10. [Conteneurisation avec Docker Compose](#10-conteneurisation-avec-docker-compose)
11. [Tests et résultats](#11-tests-et-résultats)
12. [Conclusion](#12-conclusion)

---

## 1. Introduction

Une application de gestion de commandes se prête bien à une architecture distribuée : les clients, le stock et les commandes évoluent à des rythmes différents et n'ont pas les mêmes contraintes de charge. Ce projet découpe l'application en **microservices indépendants** et applique deux patrons d'architecture :

- **CQRS** (_Command Query Responsibility Segregation_) : l'écriture (commandes) et la lecture (requêtes) sont séparées, chacune avec son propre modèle.
- **Event Sourcing** : l'état d'un objet n'est pas stocké directement ; on conserve la **suite des événements** qui l'ont fait évoluer. L'état courant se reconstruit en rejouant ces événements.

Le framework **Axon** fournit l'infrastructure de ces deux patrons (bus de commandes, magasin d'événements, bus de requêtes) via **Axon Server**.

Le projet couvre :

- trois microservices métier : `customer-service`, `inventory-service` et `order-service` ;
- les services d'infrastructure : `discovery-service` (Eureka), `config-service` et `gateway-service` ;
- la sécurisation par **Keycloak** (OAuth 2.0 / OpenID Connect, JWT) ;
- un service d'analytique, `analytics-service`, basé sur **Kafka Streams** ;
- un front-end **React** et un déploiement par **Docker Compose**.

## 2. Architecture technique

![Architecture technique](screenshots/13-architecture.png)

L'utilisateur passe par le front-end, qui s'adresse uniquement à l'**API Gateway**. La Gateway valide le jeton JWT émis par Keycloak puis route la requête vers le bon microservice, retrouvé grâce à Eureka. Chaque microservice sépare son **côté commande** (contrôleur, agrégat) de son **côté requête** (projection, requête), et communique avec Axon Server.

| Composant           | Port            | Rôle                                                           |
| ------------------- | --------------- | -------------------------------------------------------------- |
| Axon Server         | `8024` / `8124` | Tableau de bord / Event Store et bus de messages.              |
| `customer-service`  | `8081`          | Gestion des clients.                                           |
| `inventory-service` | `8082`          | Gestion des catégories et des produits.                        |
| `order-service`     | `8083`          | Gestion des commandes, publie les commandes créées dans Kafka. |
| `analytics-service` | `8084`          | Kafka Streams, statistiques par fenêtre de 5 secondes (SSE).   |
| `discovery-service` | `8761`          | Annuaire des services (Eureka).                                |
| `config-service`    | `8888`          | Configuration centralisée (Spring Cloud Config).               |
| `gateway-service`   | `9999`          | Point d'entrée unique, validation des JWT.                     |
| Keycloak            | `8080`          | Serveur d'identité.                                            |
| Front-end React     | `4200`          | Interface Web.                                                 |

### Choix technologiques

| Composant       | Version / choix                                                                |
| --------------- | ------------------------------------------------------------------------------ |
| Java            | 21                                                                             |
| Spring Boot     | 3.2.5                                                                          |
| Spring Cloud    | 2023.0.1                                                                       |
| Axon Framework  | 4.10 (sérialisation **Jackson**, car XStream ne gère pas les `record` Java)    |
| Base de données | H2 en mémoire pour le développement, MySQL 8 avec Docker, sans changer le code |
| Documentation   | springdoc-openapi (Swagger UI)                                                 |
| Messagerie      | Apache Kafka 3.8 (mode KRaft)                                                  |

<div style="page-break-after: always;"></div>

## 3. Modèle de données

![Diagramme de classes](screenshots/14-class-diagram.png)

Chaque service possède son propre modèle, et **les références entre services se font uniquement par identifiant** : `Order` référence un client par `customerId` et chaque `OrderLine` référence un produit par `productId`. Il n'y a donc aucune clé étrangère entre bases de données, ce qui garde les services indépendants.

| Service   | Entités               | Énumération                                                                                   |
| --------- | --------------------- | --------------------------------------------------------------------------------------------- |
| Customer  | `Customer`            | —                                                                                             |
| Inventory | `Category`, `Product` | `ProductState` : `AVAILABLE`, `OUT_OF_STOCK`, `IN_PRODUCTION`, `DISCONTINUED`                 |
| Order     | `Order`, `OrderLine`  | `OrderStatus` : `CREATED`, `ACTIVATED`, `ABANDONED`, `IN_PREPARATION`, `SHIPPED`, `DELIVERED` |

Une catégorie contient plusieurs produits (`1` vers `0..*`), et une commande contient au moins une ligne (`1` vers `1..*`).

## 4. Mise en place d'Axon Server

Axon Server joue deux rôles : il stocke les événements (**Event Store**) et achemine les commandes, événements et requêtes entre les services (**bus de messages**). Il est lancé avec Docker :

```bash
docker run -d --name axonserver -p 8024:8024 -p 8124:8124 axoniq/axonserver
```

![Téléchargement et démarrage d'Axon Server](screenshots/01-axon-docker.png)

Le port `8024` expose le tableau de bord Web et le port `8124` est celui utilisé par les services (gRPC). Lors du premier accès à `http://localhost:8024`, une installation neuve demande comment initialiser le nœud ; l'option **Start standalone node** est choisie, puis _Complete_.

![Tableau de bord d'Axon Server](screenshots/02-axon-dashboard.png)

> Le bandeau rouge indique un mode non enregistré, limité à 12 heures d'accès d'essai. C'est suffisant pour le développement et les tests.

<div style="page-break-after: always;"></div>

## 5. Microservices métier (CQRS et Event Sourcing)

### 5.1. Structure commune

Les trois services suivent le même schéma, illustré ici avec `customer-service` :

| Élément                 | Rôle                                                                                            |
| ----------------------- | ----------------------------------------------------------------------------------------------- |
| `Api.java`              | Commandes, événements et requêtes sous forme de `record`.                                       |
| `*Aggregate`            | **Côté commande** : valide les règles métier et émet les événements.                            |
| `*Projection`           | **Côté requête** : écoute les événements, met à jour la base de lecture et répond aux requêtes. |
| `Customer` + repository | Modèle de lecture (entité JPA).                                                                 |
| `*Controller`           | Expose les points d'entrée REST `/commands/...` et `/queries/...`.                              |

Les propriétés importantes de chaque service :

```properties
axon.axonserver.servers=${AXON_SERVERS:localhost:8124}
axon.serializer.general=jackson
axon.serializer.events=jackson
axon.serializer.messages=jackson
spring.datasource.url=${DB_URL:jdbc:h2:mem:customer}
```

Les trois lignes `axon.serializer.*=jackson` sont indispensables : le sérialiseur par défaut (XStream) échoue sur les `record` Java.

### 5.2. Flux d'une écriture et d'une lecture

1. Le client appelle `POST /commands/customers`.
2. Le contrôleur envoie une commande `CreateCustomer` via le `CommandGateway`.
3. L'**agrégat** vérifie les règles et émet l'événement `CustomerCreated`, stocké dans Axon Server.
4. La **projection** reçoit l'événement et enregistre le client dans la base de lecture.
5. `GET /queries/customers` envoie une requête `GetAllCustomers` au `QueryGateway`, que la projection traite en lisant la base.

La lecture est donc **éventuellement cohérente** : la projection est mise à jour de façon asynchrone, avec un délai d'environ une seconde.

### 5.3. `customer-service` (port 8081)

Les commandes, événements et requêtes sont regroupés dans `Api.java` :

```java
public final class Api {
    public record CreateCustomer(@TargetAggregateIdentifier String id,
        String name, String address, String email, String phone) {}
    public record CustomerCreated(String id,
        String name, String address, String email, String phone) {}
    public record GetAllCustomers(int limit) {}
    public record GetCustomer(String id) {}
    // UpdateCustomer et CustomerUpdated suivent le même modèle
}
```

L'agrégat applique les règles de validation avant d'émettre l'événement :

```java
@CommandHandler
public CustomerAggregate(Api.CreateCustomer c) {
    if (c.name() == null || c.name().isBlank())
        throw new IllegalArgumentException("name is required");
    if (c.email() == null || !c.email().contains("@"))
        throw new IllegalArgumentException("valid email is required");
    AggregateLifecycle.apply(new Api.CustomerCreated(
        c.id(), c.name(), c.address(), c.email(), c.phone()));
}
```

La projection met à jour la base de lecture et répond aux requêtes :

```java
@EventHandler
public void on(Api.CustomerCreated e) {
    repo.save(new Customer(e.id(), e.name(), e.address(), e.email(), e.phone()));
}

@QueryHandler
public List<Customer> on(Api.GetAllCustomers q) {
    return repo.findAll().stream().limit(q.limit()).toList();
}
```

Un point d'entrée supplémentaire, `GET /commands/customers/{id}/events`, retourne la liste des événements d'un client. Il sert de **preuve de l'Event Sourcing** : on voit l'historique et non l'état final.

![Swagger UI de customer-service](screenshots/03-swagger-customer.png)

### 5.4. `inventory-service` (port 8082)

Ce service gère les catégories et les produits. Sa particularité est la **règle métier sur l'état d'un produit** : la quantité en stock pilote les états `AVAILABLE` et `OUT_OF_STOCK`, tandis que `IN_PRODUCTION` et `DISCONTINUED` sont posés manuellement et conservés.

```java
private static Api.ProductState state(Api.ProductState s, int qty) {
    if (s == null || s == AVAILABLE || s == OUT_OF_STOCK)
        return qty > 0 ? AVAILABLE : OUT_OF_STOCK;
    return s;
}
```

L'agrégat refuse aussi un nom vide, un prix négatif et une quantité négative.

![Swagger UI de inventory-service](screenshots/04-swagger-inventory.png)

<div style="page-break-after: always;"></div>

### 5.5. `order-service` (port 8083)

Une commande est composée de lignes (`Line` : produit, quantité, prix unitaire, remise en pourcentage). Son total est calculé par :

```java
public static double total(List<Line> lines) {
    return lines.stream()
        .mapToDouble(l -> l.quantity() * l.unitPrice() * (1 - l.discount() / 100))
        .sum();
}
```

**Cycle de vie de la commande.** Les changements de statut passent par une seule commande, `ChangeStatus`, qui consulte une **table de transitions autorisées**. Toute autre transition est rejetée avec `IllegalStateException`.

| Statut actuel    | Statuts suivants autorisés    |
| ---------------- | ----------------------------- |
| `CREATED`        | `ACTIVATED`, `ABANDONED`      |
| `ACTIVATED`      | `IN_PREPARATION`, `ABANDONED` |
| `IN_PREPARATION` | `SHIPPED`                     |
| `SHIPPED`        | `DELIVERED`                   |

Règles de création : l'identifiant du client est obligatoire, la commande contient au moins une ligne, avec une quantité strictement positive et un prix positif ou nul. La date de commande est fixée par l'agrégat, et les dates sont manipulées sous forme de chaînes ISO (`"2026-12-10"`) pour éviter les problèmes de modules de dates entre Jackson et Axon.

Lorsque Kafka est activé (`app.kafka.enabled=true`), un composant publie chaque événement `OrderCreated` dans le topic `orders` (voir section 8).

![Swagger UI de order-service](screenshots/05-swagger-order.png)

### 5.6. Tests unitaires de l'agrégat

Les règles métier sont testées sans Axon Server grâce à l'`AggregateTestFixture` :

```java
@Test void cannotShipAnOrderThatIsOnlyCreated() {
    fx.given(created).when(new Api.ChangeStatus("o1", SHIPPED))
      .expectException(IllegalStateException.class);
}

@Test void activatingEmitsAnEvent() {
    fx.given(created).when(new Api.ChangeStatus("o1", ACTIVATED))
      .expectEvents(new Api.OrderStatusChanged("o1", ACTIVATED));
}
```

Le style _given / when / then_ décrit directement l'Event Sourcing : on part d'événements passés, on envoie une commande, on vérifie les événements produits.

<div style="page-break-after: always;"></div>

## 6. Infrastructure : Config, Eureka et Gateway

### 6.1. Configuration centralisée (`config-service`, port 8888)

Le service de configuration est un serveur Spring Cloud Config en mode `native` : les fichiers sont lus dans le dossier `classpath:/config`.

```properties
spring.application.name=config-service
server.port=8888
spring.profiles.active=native
spring.cloud.config.server.native.search-locations=classpath:/config
```

Le fichier partagé `config/application.properties` est servi à tous les clients :

```properties
management.endpoints.web.exposure.include=health,info
info.project=exam-distributed-systems
```

Chaque microservice le récupère au démarrage grâce à `spring.config.import=optional:configserver:...`. Le mot-clé `optional` permet de démarrer même si le serveur de configuration est arrêté.

Le test se fait sur `http://localhost:8888/customer-service/defaults` : la réponse contient bien les deux propriétés partagées.

![Configuration servie pour customer-service](screenshots/06-config-server.png)

### 6.2. Annuaire des services (`discovery-service`, port 8761)

Eureka permet aux services de se retrouver par leur **nom** plutôt que par une adresse fixe. Le serveur est démarré avec `@EnableEurekaServer`, et les microservices s'y enregistrent via `eureka.client.enabled=true`.

Le tableau de bord confirme que les trois services métier sont enregistrés et à l'état **UP**.

![Instances enregistrées dans Eureka](screenshots/07-eureka.png)

### 6.3. API Gateway (`gateway-service`, port 9999)

La Gateway est le **point d'entrée unique**. Sa découverte automatique de routes s'appuie sur Eureka : il n'y a aucune route à écrire à la main.

```yaml
server.port: 9999
spring:
  cloud.gateway:
    discovery.locator: { enabled: true, lower-case-service-id: true }
```

Une requête vers `http://localhost:9999/customer-service/queries/customers` est ainsi routée vers `customer-service`. La configuration CORS est centralisée à ce niveau, ce qui évite de la dupliquer dans chaque microservice.

<div style="page-break-after: always;"></div>

## 7. Sécurité avec Keycloak

Comme dans le TP précédent, l'identité est déléguée à **Keycloak**. Ici, la validation des jetons est faite **une seule fois, à la Gateway**, qui joue le rôle de _Resource Server_.

### 7.1. Création du realm

Le realm **`ecom-realm`** est créé depuis _Manage realms_, puis _Create realm_.

![Création du realm ecom-realm](screenshots/08-create-realm.png)

### 7.2. Création du client

Le client `ecom-client` représente le front-end. C'est un **client public** : une application dans le navigateur ne peut pas garder un secret.

![Création du client : paramètres généraux](screenshots/09-create-client.png)

| Paramètre             | Valeur                                       |
| --------------------- | -------------------------------------------- |
| Client type           | OpenID Connect                               |
| Client ID             | `ecom-client`                                |
| Client authentication | Off (client public)                          |
| Standard flow         | Activé                                       |
| Direct access grants  | Activé (pour les tests en ligne de commande) |

![Configuration des capacités du client](screenshots/10-client-capability.png)

Les paramètres de connexion limitent les redirections au front-end :

| Paramètre           | Valeur                      |
| ------------------- | --------------------------- |
| Valid redirect URIs | `http://localhost:4200/*`   |
| Web origins         | `*` (environnement de test) |

![Paramètres de connexion du client](screenshots/11-client-login-settings.png)

> `Web origins = *` convient pour un test local. En production, il faut le remplacer par l'origine exacte du front-end.

### 7.3. Rôles et utilisateurs

Deux rôles de realm sont créés, `ADMIN` et `USER`, ainsi que deux utilisateurs :

| Utilisateur | Rôle    |
| ----------- | ------- |
| `admin1`    | `ADMIN` |
| `user1`     | `USER`  |

Les mots de passe sont définis avec l'option _Temporary_ désactivée.

### 7.4. Sécurisation de la Gateway

La Gateway est un projet **réactif** (WebFlux). Elle valide la signature du JWT avec les clés publiques de Keycloak :

```yaml
spring.security.oauth2.resourceserver.jwt.jwk-set-uri: http://localhost:8080/realms/ecom-realm/protocol/openid-connect/certs
```

On utilise `jwk-set-uri` plutôt que `issuer-uri` : dans Docker, l'émetteur inscrit dans le jeton est `localhost:8080`, alors que la Gateway joint Keycloak par `keycloak:8080`. La vérification de l'émetteur rejetterait tous les jetons.

Keycloak place les rôles dans le claim `realm_access.roles`. Un convertisseur les transforme en autorités Spring avec le préfixe `ROLE_` :

```java
private static Collection<GrantedAuthority> keycloakRoles(Jwt jwt) {
    Map<String, Object> realm = jwt.getClaim("realm_access");
    Collection<String> roles = realm == null ? List.of()
        : (Collection<String>) realm.getOrDefault("roles", List.of());
    return roles.stream()
        .map(r -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + r))
        .toList();
}
```

Les règles d'accès sont ensuite :

| Requête               | Droit exigé          |
| --------------------- | -------------------- |
| `OPTIONS`             | Libre (pré-vol CORS) |
| `GET`                 | `USER` ou `ADMIN`    |
| `POST`, `PUT`, autres | `ADMIN`              |

La sécurité est **activable par une variable** : `SECURITY_ENABLED=false` (défaut) laisse tout ouvert pour le développement, et `SECURITY_ENABLED=true` active la validation des jetons.

<div style="page-break-after: always;"></div>

## 8. Analytique temps réel avec Kafka Streams

### 8.1. Principe

À chaque création de commande, `order-service` publie un message JSON dans le topic Kafka `orders`, avec l'identifiant et le total de la commande. `analytics-service` consomme ce topic avec **Kafka Streams** et calcule, par **fenêtre de 5 secondes** (_tumbling window_), le nombre de commandes et leur montant cumulé.

```java
orders.mapValues(v -> JSON.readTree(v).get("total").asDouble())
    .groupBy((k, v) -> "all", Grouped.with(Serdes.String(), Serdes.Double()))
    .windowedBy(TimeWindows.ofSizeWithNoGrace(Duration.ofSeconds(5)))
    .aggregate(() -> new Analytics.Stats(0, 0),
               (k, v, agg) -> new Analytics.Stats(agg.count() + 1, agg.total() + v))
    .toStream()
    .foreach((window, stats) -> store.push(window.window().start(), stats));
```

### 8.2. Exposition des résultats

Les résultats sont exposés de deux manières :

| Point d'entrée       | Contenu                                                   |
| -------------------- | --------------------------------------------------------- |
| `/analytics/windows` | Les 12 dernières fenêtres, en JSON.                       |
| `/analytics/stream`  | Flux **SSE** (_Server-Sent Events_) poussé en temps réel. |

Le test se fait avec `curl -N localhost:8084/analytics/stream` pendant la création de commandes.

### 8.3. Test sans broker

Le comportement est vérifié sans Kafka grâce au `TopologyTestDriver` : trois commandes sont injectées (aux instants 1 s, 2 s et 6 s), et le test vérifie que la première fenêtre contient 2 commandes pour 15,5 au total, et la seconde 1 commande pour 4,0.

## 9. Front-end React

Le front-end est une page React chargée depuis un CDN, sans étape de compilation, et servie sur le port `4200` :

```bash
cd frontend && python -m http.server 4200
```

Elle n'appelle que la Gateway (`http://localhost:9999`), et propose :

- une carte **Live (5s window)** alimentée par le flux SSE de l'analytique ;
- des formulaires de création de **client** et de **commande** ;
- les listes **Customers**, **Products** et **Orders**, rafraîchies toutes les 3 secondes.

![Console de commandes (état initial)](screenshots/12-frontend.png)

La capture montre l'état initial : la carte Live attend une première commande et les listes sont vides, puisqu'aucune donnée n'a encore été créée. Un paramètre optionnel `?token=...` permet d'ajouter le jeton Keycloak à chaque requête lorsque la sécurité est activée.

<div style="page-break-after: always;"></div>

## 10. Conteneurisation avec Docker Compose

Un seul `Dockerfile` sert pour tous les modules ; le module à empaqueter est passé en argument :

```dockerfile
FROM eclipse-temurin:21-jre
ARG MODULE
COPY ${MODULE}/target/*.jar /app.jar
ENTRYPOINT ["java","-jar","/app.jar"]
```

Le fichier `docker-compose.yml` lance l'ensemble de l'architecture :

| Service Compose                     | Image / module       | Remarque                                                          |
| ----------------------------------- | -------------------- | ----------------------------------------------------------------- |
| `axonserver`                        | `axoniq/axonserver`  | Event Store et bus.                                               |
| `mysql`                             | `mysql:8`            | Une base par service (`customer_db`, `inventory_db`, `order_db`). |
| `kafka`                             | `apache/kafka:3.8.0` | Mode KRaft, sans ZooKeeper.                                       |
| `keycloak`                          | `keycloak:25.0`      | Mode `start-dev`.                                                 |
| `discovery`, `config`               | modules du projet    | Démarrés avant les services métier.                               |
| services métier, analytics, gateway | modules du projet    | Configurés par variables d'environnement.                         |

La même base de code fonctionne en local et dans Docker : seules les **variables d'environnement** changent (`DB_URL`, `AXON_SERVERS`, `EUREKA_URL`, `KAFKA_SERVERS`, etc.). Pour le développement, on peut ne lancer que l'infrastructure :

```bash
docker compose up -d axonserver kafka keycloak
```

puis démarrer les services Java depuis l'IDE.

## 11. Tests et résultats

### 11.1. Tests unitaires

```bash
mvn -q test
```

Ils exécutent `OrderAggregateTest` (3 tests, règles métier de l'agrégat) et `AnalyticsTest` (1 test, fenêtres Kafka Streams), sans aucune infrastructure.

### 11.2. Scénario fonctionnel

| Étape | Requête                                                       | Résultat attendu                              |
| ----- | ------------------------------------------------------------- | --------------------------------------------- |
| 1     | `POST /commands/customers` avec un nom vide                   | **400** `name is required`                    |
| 2     | `POST /commands/customers` valide                             | **200**, retourne l'identifiant               |
| 3     | `GET /queries/customers`                                      | Le client apparaît (délai de projection ~1 s) |
| 4     | `GET /commands/customers/{id}/events`                         | Liste d'événements `CustomerCreated`          |
| 5     | `POST /commands/products` avec quantité `0`                   | Produit créé à l'état `OUT_OF_STOCK`          |
| 6     | `POST /commands/products` avec prix négatif                   | **400**                                       |
| 7     | `POST /commands/orders` (150 × 2, remise 10 %)                | Commande créée, total **270.0**               |
| 8     | `PUT /commands/orders/{id}/status/SHIPPED` (depuis `CREATED`) | **400** `CREATED -> SHIPPED is not allowed`   |
| 9     | `PUT /commands/orders/{id}/status/ACTIVATED`                  | **200**, statut `ACTIVATED`                   |

### 11.3. Tests de sécurité

Avec `SECURITY_ENABLED=true` sur la Gateway :

| Test                                                   | Utilisateur | Résultat attendu     |
| ------------------------------------------------------ | ----------- | -------------------- |
| `GET /customer-service/queries/customers` sans jeton   | aucun       | **401 Unauthorized** |
| `GET /customer-service/queries/customers` avec jeton   | `user1`     | **200 OK**           |
| `POST /customer-service/commands/customers` avec jeton | `user1`     | **403 Forbidden**    |
| `POST /customer-service/commands/customers` avec jeton | `admin1`    | **200 OK**           |

Le jeton s'obtient par :

```bash
TOKEN=$(curl -s -d "client_id=ecom-client&grant_type=password&username=user1&password=user1" \
  http://localhost:8080/realms/ecom-realm/protocol/openid-connect/token \
  | sed 's/.*"access_token":"\([^"]*\)".*/\1/')
```

## 12. Conclusion

Ce projet a permis de construire une architecture distribuée complète autour de **CQRS** et de l'**Event Sourcing** :

- les écritures passent par des **agrégats** qui portent les règles métier (états de produit, transitions de statut de commande, validations) et produisent des événements stockés dans Axon Server ;
- les lectures sont servies par des **projections** indépendantes, ce qui sépare clairement les deux responsabilités ;
- l'historique des événements d'un objet reste consultable, ce qui apporte une traçabilité complète ;
- Eureka, Spring Cloud Config et la Gateway apportent la découverte de services, la configuration centralisée et un point d'entrée unique ;
- Keycloak sécurise l'accès par des jetons JWT et des rôles `ADMIN` / `USER` ;
- Kafka Streams ajoute une analytique temps réel par fenêtres de 5 secondes, diffusée au front-end en SSE ;
- Docker Compose reproduit toute l'architecture avec la même base de code.

Parmi les pistes d'amélioration : une vraie connexion `keycloak-js` dans le front-end, la propagation du jeton entre services, la vérification du stock lors d'une commande (une _saga_ entre `order-service` et `inventory-service`), et le passage des _snapshots_ d'agrégats pour les longs historiques d'événements.
