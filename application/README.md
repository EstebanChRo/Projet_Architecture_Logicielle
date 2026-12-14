# Application — composition root

Ce module assemble le domaine et tous les adapters en une application Spring Boot. C'est le seul module
qui dépend de tous les autres ; il ne contient aucune règle métier.

## Contenu

- `LocationApplication` : classe main `@SpringBootApplication`, dans le package racine `com.architecture`.
  Le scan couvre les adapters (controllers REST, providers et repositories MongoDB, listener, writer,
  scheduler).
- `config/DomainConfiguration` : les services et validators du domaine n'ont aucune annotation Spring ; ils
  sont déclarés ici en `@Bean` et reçoivent les ports out par constructeur. Chaque service est exposé
  **uniquement sous son port in** (`ClientUseCase`, `ContractUseCase`, `VehiculeUseCase`) : un adapter ne
  peut pas injecter l'implémentation concrète. Le `Clock` du domaine est aussi déclaré ici.
- `config/SchedulingConfiguration` : active `@EnableScheduling`, désactivable par `scheduler.actif=false`.

## Configuration (`application.yml`)

| Propriété | Défaut | Rôle |
|---|---|---|
| `spring.data.mongodb.uri` | `${MONGODB_URI:mongodb://localhost:27017/location}` | Connexion MongoDB |
| `spring.data.mongodb.auto-index-creation` | `true` | Index uniques (client, permis, immatriculation) créés au démarrage |
| `location.fuseau-horaire` | `Europe/Paris` | Fuseau du `Clock` : fixe la « date du jour » des règles métier, indépendamment du serveur |
| `scheduler.actif` | `true` | Active le scheduler (à désactiver sur les instances secondaires : il ne se coordonne pas entre instances) |
| `scheduler.contrats.intervalle` | `PT5M` | Intervalle du traitement planifié (ISO-8601) |
| `springdoc.default-produces-media-type` | `application/json` | Type de contenu des réponses dans la documentation OpenAPI |

## Lancer l'application

**Tout en conteneurs** (seul Docker est nécessaire) :

```bash
docker compose up -d --build     # construit l'image puis démarre MongoDB et l'application
docker compose logs -f application
docker compose down              # arrêt ; ajouter -v pour effacer aussi les données MongoDB
```

**En développement** (MongoDB en conteneur, application depuis Maven ou l'IDE) : MongoDB n'étant pas
exposé par défaut, la surcharge `compose.dev.yaml` le publie, uniquement sur `127.0.0.1` :

```bash
docker compose -f compose.yaml -f compose.dev.yaml up -d mongodb
mvn -pl application -am spring-boot:run
```

L'API est servie sur `http://localhost:8080/api/v1/...` (clients, vehicules, contrats).

Documentation de l'API (springdoc-openapi, dépendance de `adapter-rest`) :
- Swagger UI : `http://localhost:8080/swagger-ui.html` (essai des requêtes depuis le navigateur)
- OpenAPI 3.1 : `http://localhost:8080/v3/api-docs` (JSON) ou `/v3/api-docs.yaml` (YAML), importable dans
  Postman, Insomnia ou un générateur de client.

En production, l'interface peut être désactivée avec `springdoc.swagger-ui.enabled=false` (et la description
avec `springdoc.api-docs.enabled=false`).

### Image Docker

- `Dockerfile` multi-étapes : build Maven (JDK) puis image d'exécution `eclipse-temurin:21-jre-alpine`
  (JRE seul, ~350 Mo contre ~510 Mo avec une base Ubuntu).
- Le jar Spring Boot est découpé en couches (`jarmode=tools extract --layers`) : dépendances, loader,
  modules SNAPSHOT, application. Une modification du code ne reconstruit que les couches qui changent.
- Les `pom.xml` sont copiés avant les sources : les dépendances Maven restent en cache entre deux builds.
- L'application tourne avec un utilisateur non root ; la mémoire de la JVM suit la limite du conteneur
  (`-XX:MaxRAMPercentage=75`).
- Les tests ne sont pas exécutés pendant le build de l'image (`-DskipTests`) : les tests Testcontainers ont
  besoin de Docker et s'exécutent avec `mvn test`.
- `compose.yaml` attend que MongoDB réponde (healthcheck) avant de démarrer l'application, et lui passe
  `MONGODB_URI=mongodb://mongodb:27017/location`.
- **Isolation réseau** : MongoDB n'a aucun port publié. Il est uniquement sur le réseau `backend`, déclaré
  `internal: true` (pas d'accès vers l'extérieur), partagé avec l'application. L'application est aussi sur le
  réseau `frontend`, qui permet de publier l'API sur le port 8080. Seule l'API est donc accessible depuis
  l'hôte. La surcharge `compose.dev.yaml` (développement uniquement) publie MongoDB sur `127.0.0.1:27017`.

## Tests

- `ApplicationWiringTest` : démarre le contexte complet (sans MongoDB) et vérifie que chaque port in est
  implémenté par son service, chaque port out par son adapter, et que les adapters in sont enregistrés.
- `VehiculeEnPanneFlowTest` : cas "véhicule en panne" dans le vrai contexte Spring (domaine → writer → bus →
  listener → `ContractUseCase`), persistance simulée.
- `ArchitectureTest` (ArchUnit) : le domaine ne dépend d'aucun framework ni adapter ; les adapters ne
  dépendent pas les uns des autres ni de l'application, et passent par les ports (jamais par
  `com.architecture.service` ou `com.architecture.validation`). Maven empêche déjà les dépendances entre
  modules ; ArchUnit couvre ce que Maven ne voit pas, puisque services et ports sont dans le même jar.
- `LocationApplicationEndToEndTest` : API REST → MongoDB réel (Testcontainers) → panne → contrat annulé.
  Ignoré automatiquement si Docker n'est pas disponible.
