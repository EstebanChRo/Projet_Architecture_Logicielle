# Gestion de locations de véhicules

Application Java de gestion de clients, de véhicules et de contrats de location. Le projet met en œuvre une
architecture hexagonale : le domaine porte les règles métier et reste indépendant de Spring, de MongoDB et
de l'API HTTP.

## Fonctionnalités

- Gestion des clients, des véhicules et des contrats de location.
- Réservation, démarrage, clôture et annulation de contrats.
- Vérification des chevauchements de location et des transitions d'état des véhicules.
- Gestion des retards et des réservations expirées par un traitement planifié.
- Déclaration de panne d'un véhicule et annulation des réservations en attente concernées.
- API REST JSON documentée avec OpenAPI et Swagger UI.
- Persistance MongoDB, avec transactions activées par un replica set à un nœud.

## Technologies

- Java 21 et Maven
- Spring Boot 3.4
- MongoDB 7
- Docker Compose
- JUnit 5, ArchUnit et Testcontainers

## Démarrer avec Docker

Prérequis : Docker avec le plugin Docker Compose.

À la racine du dépôt :

```bash
docker compose up -d --build
```

Cette commande construit l'image de l'application et démarre MongoDB et l'API. MongoDB est initialisé en
replica set pour prendre en charge les transactions ; son port n'est pas publié sur l'hôte.

- API : <http://localhost:8080>
- Swagger UI : <http://localhost:8080/swagger-ui.html>
- Spécification OpenAPI JSON : <http://localhost:8080/v3/api-docs>
- Spécification OpenAPI YAML : <http://localhost:8080/v3/api-docs.yaml>

Commandes utiles :

```bash
docker compose logs -f application  # suivre les journaux
docker compose down                 # arrêter les services
docker compose down -v              # arrêter les services et supprimer les données MongoDB
```

## Développement local

Prérequis : JDK 21, Maven 3.9 ou ultérieur et Docker. Pour lancer l'application depuis Maven ou un IDE, démarrez
MongoDB avec la configuration de développement, qui expose la base uniquement sur la boucle locale :

```bash
docker compose -f compose.yaml -f compose.dev.yaml up -d mongodb
mvn -pl application -am spring-boot:run
```

L'API est alors accessible sur `http://localhost:8080`. Pour arrêter MongoDB :

```bash
docker compose -f compose.yaml -f compose.dev.yaml down
```

## API

Les ressources sont préfixées par `/api/v1`.

| Ressource | Opérations |
|---|---|
| `/clients` | `GET` liste et détail, `POST` création, `PUT` modification, `DELETE` suppression |
| `/vehicules` | `GET` liste et détail, `POST` création, `PUT` modification, `DELETE` suppression |
| `/contrats` | `GET` liste et détail, `POST` réservation, `PUT` modification, `DELETE` suppression |

Actions spécifiques :

- `POST /vehicules/{immatriculation}/panne` : déclarer une panne.
- `POST /vehicules/{immatriculation}/reparation` : déclarer une réparation.
- `POST /contrats/{id}/demarrage` : démarrer une location.
- `POST /contrats/{id}/cloture` : clôturer une location.
- `POST /contrats/{id}/annulation` : annuler une réservation.

Les statuts ne sont pas modifiables directement par les requêtes. Les erreurs sont retournées au format
Problem Details (RFC 9457) : `400` pour les entrées invalides, `404` pour une ressource absente, `409` pour
un conflit, `422` pour une règle métier non satisfaite et `500` pour une erreur inattendue.

## Règles métier principales

- Un client ne peut pas partager son identité ou son numéro de permis avec un autre client.
- Un client doit être majeur le jour où il réserve, donc aussi au début de la location.
- L'immatriculation identifie un véhicule ; un véhicule en panne ne peut pas être réservé.
- Les périodes de contrats actifs d'un même véhicule ne peuvent pas se chevaucher.
- Un contrat en cours ou en retard ne peut pas être supprimé ou annulé comme une réservation en attente.
- Un client ou un véhicule ayant des contrats actifs ne peut pas être supprimé.
- Le scheduler détecte les retards, traite les réservations expirées et rattrape certaines annulations
  liées aux véhicules en panne.

## Architecture

Le dépôt est organisé en modules Maven :

| Module | Responsabilité |
|---|---|
| `domain` | Modèle métier, règles, services et ports in/out, sans dépendance de production à un framework |
| `adapter-rest` | Contrôleurs HTTP, DTO, validation des requêtes et documentation OpenAPI |
| `adapter-mongo` | Persistance MongoDB et conversion entre entités et modèle métier |
| `adapter-listener` | Réaction aux événements de panne |
| `adapter-writer` | Publication des événements métier via le bus Spring en mémoire |
| `adapter-scheduler` | Traitements périodiques des contrats |
| `application` | Point d'entrée Spring Boot et assemblage des modules et des ports |

Les adapters entrants utilisent les ports in du domaine ; les adapters de persistance et d'événements
implémentent ses ports out. Les événements sont transmis de façon synchrone dans le processus, sans broker
externe. Les règles plus détaillées par module sont décrites dans les README de chaque module.

## Configuration

Les valeurs par défaut sont définies dans `application/src/main/resources/application.yml`.

| Paramètre | Valeur par défaut | Description |
|---|---|---|
| `MONGODB_URI` | `mongodb://localhost:27017/location?directConnection=true` | URI de connexion MongoDB |
| `location.fuseau-horaire` | `Europe/Paris` | Fuseau utilisé par l'horloge des règles métier |
| `scheduler.actif` | `true` | Active ou désactive le traitement planifié |
| `scheduler.contrats.intervalle` | `PT5M` | Intervalle du scheduler, au format durée ISO-8601 |

En mode Docker Compose, l'URI MongoDB est configurée automatiquement pour joindre le conteneur de base de
données. Sur une instance secondaire, désactivez le scheduler avec `scheduler.actif=false` : il n'est pas
coordonné entre plusieurs instances.

## Tests et couverture

Lancer les tests :

```bash
mvn test
```

Les tests d'intégration utilisant Testcontainers nécessitent Docker ; ils sont ignorés si Docker n'est pas
disponible. Pour construire tous les modules, exécuter les vérifications Maven et générer le rapport JaCoCo
agrégé :

```bash
mvn clean verify
```

Le rapport est généré dans
`application/target/site/jacoco-aggregate/index.html`.
