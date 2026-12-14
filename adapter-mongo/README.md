# Adapter out — MongoDB (persistance)

Ce module implémente les ports out de persistance du domaine avec Spring Data MongoDB. Il convertit
les objets du domaine en documents MongoDB et inversement ; les règles métier restent dans `domain`.
Il dépend de `domain` et de `spring-boot-starter-data-mongodb`.

## Collections et identifiants

- `clients` : identifiant UUID, identité, date de naissance, numéro de permis et adresse.
- `contrats` : identifiant UUID, identifiants client et véhicule, dates et statut.
- `vehicules` : immatriculation comme identifiant, caractéristiques, date d'acquisition et statut.

Les dates sont stockées sous forme de chaînes ISO-8601 (`LocalDate.toString()`), et les statuts sous
leur nom d'enum. Les mappers dédiés assurent ces conversions sans exposer les entités Mongo au domaine.

## Providers et contraintes

- `ClientMongoPersistenceProvider` implémente `ClientPersistenceProvider`. L'identité
  (nom, prénom, date de naissance) est protégée par un index composé unique avec collation française
  de force 2 ; le numéro de permis possède aussi un index unique. Les doublons sont traduits en
  `ClientDejaExistantException` ou `PermisDejaUtiliseException`.
- `ContratMongoPersistenceProvider` implémente `ContratPersistenceProvider` et fournit les recherches
  par véhicule et par statut utilisées par les cas d'utilisation métier.
- `VehiculeMongoPersistenceProvider` implémente `VehiculePersistenceProvider`. La création utilise
  `insert` pour refuser une immatriculation existante ; `save` sert à enregistrer les changements
  d'un véhicule existant. Un doublon à la création devient `VehiculeDejaExistantException`.

Les providers exposent les interfaces des ports out et sont détectés comme composants Spring
(`@Repository`). La déclaration d'index est portée par les entités Mongo ; leur création dépend de la
configuration Spring Data MongoDB de l'application.

## Tests

- `EntityMapperTest` et `DocumentMapperTest` : conversions entre objets métier et documents.
- `MongoPersistenceProviderTest` : comportement des providers avec des repositories simulés.
- `MongoPersistenceIntegrationTest` : contraintes d'unicité et persistance sur MongoDB 7 via Testcontainers
  (Docker requis).
