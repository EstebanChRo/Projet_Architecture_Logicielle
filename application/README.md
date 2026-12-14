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

## Lancer l'application

```bash
docker compose up -d                       # MongoDB local (compose.yaml à la racine)
mvn -pl application -am spring-boot:run    # ou : mvn package puis java -jar application/target/application-*.jar
```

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
