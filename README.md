# Projet_Architecture_Logicielle

## Lancer le projet

```bash
docker compose up -d --build     # MongoDB (non exposé, réseau interne) + application (image construite par le Dockerfile)
```

API : `http://localhost:8080/api/v1/{clients,vehicules,contrats}`. Documentation interactive (Swagger UI) : `http://localhost:8080/swagger-ui.html` ; description OpenAPI 3.1 : `http://localhost:8080/v3/api-docs` (`.yaml` pour le format YAML). Détails (mode développement, configuration,
image) : [application/README.md](application/README.md). Tests : `mvn test` (JDK 21 ; Docker requis pour les
tests Testcontainers, ignorés sinon).

Couverture de tests (JaCoCo) : `mvn clean verify` génère un rapport agrégé de tous les modules, à ouvrir dans un
navigateur : `application/target/site/jacoco-aggregate/index.html`.

## architecture hexagonale :
**Un Module domain**
* Un service pour chacun (client, contrat, véhicule) (**implements des interfaces in**)
* Validators
* Exceptions métiers
* Définition de l'event panne véhicule
* Model domains réutilisé dans les autres modules
* Les interfaces des ports in et out
    * (in) : 3 Ports in (ClientUseCase, ContractUseCase, VehiculeUseCase)
    * (out) : 3 port out BBD (ClientPersistenceProvider, ContratPersistenceProvider, VehiculePersistenceProvider)
    * (out) : 1 port out (VehiculeStatutEventPublisher)

**Adapter REST API (in) :**
* ends points basiques (client, véhicule, contrat) delete, create, update, etc -> 3 controller (appelle les UseCase de domaine)
* DTO et Mappers

**Adapter BDD MongoBD (out) :**
* Implements les 3 interfaces out de domain
* Les 3 repositories
* Entities et Mappers

**Adapter listeners (in) :**
* EventListeners Cas où un véhicule est en panne véhicule (appelle les UseCase de domaine)

**Adapter Writer (out) :**
* implémenté l'interface VehiculeStatutEventPublisher
* EventPublisher

**Adapters scheduler (in) :**
* clock toutes les X minites et appelle UseCase

**application**
* Configuration des beans (services du domaine, ports out, clock)
* Classe main (scan des adapters, activation du scheduler)


## Todo Cahier des Charges par Module
### Module domain (Cœur métier — 0 dépendance technique)
[DOM-01] Modèles du domaine
* [X] Modéliser Client (id technique optionnel, nom, prénom, dateNaissance, numPermis, adresse).
* [X] Modéliser Vehicule (id ou immatriculation, marque, modèle, motorisation, couleur, immatriculation, dateAcquisition, statut : DISPONIBLE, EN_LOCATION, EN_PANNE).
* [X] Modéliser Contrat (id, clientId / Client, vehiculeId / Vehicule, dateDebut, dateFin, statut : EN_ATTENTE, EN_COURS, TERMINE, EN_RETARD, ANNULE).
* [X] Encapsuler les transitions d'état et invariants directement dans les modèles/services du domaine.
* [X] Value Objects (records) pour les identifiants : ClientId et ContractId (UUID, générés par le domaine), Immatriculation (format SIV AB-123-CD, normalisée), NumPermis (normalisé en majuscules). Les entités et les ports in les utilisent à la place de String.

[DOM-02] Règles métier & Validators
* [x] Unicité d'un client par (nom, prénom, dateNaissance).
* [x] Unicité du numPermis entre deux clients distincts.
* [x] Unicité d'un véhicule par immatriculation.
* [x] Autoriser un client à louer plusieurs véhicules sur une même période, mais interdire qu'un véhicule soit loué par plusieurs clients sur une période qui se chevauche.
* [x] Interdire la location/réservation d'un véhicule EN_PANNE.

[DOM-03] Exceptions métier
* [X] Créer des exceptions explicites non vérifiées sous une classe de base commune (ClientDejaExistantException, PermisDejaUtiliseException, VehiculeDejaExistantException, VehiculeEnPanneException, ChevauchementLocationException, ContratNonModifiableException, RessourceIntrouvableException, ClientAvecContratsActifsException, VehiculeAvecContratsActifsException, ainsi que les erreurs de transition de véhicule).

[DOM-04] Événement métier
* [X] Définir l'événement VehiculeEnPanneEvent (Immatriculation du véhicule, horodatage, contexte utile) : `com.architecture.event.VehiculeEnPanneEvent(immatriculation, statutPrecedent, dateDeclaration)` ; `statutPrecedent` = EN_LOCATION signale un contrat EN_COURS impacté (`impacteUneLocationEnCours()`).
* [X] L'événement est un POJO/record Java pur (il n'étend pas ApplicationEvent) : le domain reste sans dépendance Spring et le bus Spring le transporte quand même.

[DOM-05] Ports in (Use Cases)
* [X] ClientUseCase (créer, consulter, mettre à jour, supprimer un client) : `create`, `read`, `readAll`, `update`, `delete`.
* [X] ContractUseCase (créer/réserver, démarrer/activer, clôturer/terminer, annuler, traiter les retards/impacts temporels) : CRUD + `start`, `finish`, `cancel`, `markLateContracts` (passage EN_RETARD), `cancelContractsWithUnreturnedVehicle` (annulation des contrats EN_ATTENTE bloqués par un retard), `cancelExpiredPendingContracts` (annulation des réservations jamais démarrées dont la date de fin est passée), `cancelPendingContractsOfDamagedVehicle` (annulation des contrats EN_ATTENTE d'un véhicule en panne, appelée par le listener), `cancelPendingContractsOfDamagedVehicles` (même annulation pour tous les véhicules EN_PANNE, filet de sécurité appelé par le scheduler).
* [X] VehiculeUseCase (ajouter, consulter, mettre à jour, supprimer, déclarer en panne / remettre disponible) : CRUD + `declareDamaged`, `declareRepaired`.
* [X] Décision : `ContractUseCase.delete` refuse un contrat EN_COURS ou EN_RETARD (sinon on perd le lien entre le client et le véhicule non restitué).
* [X] Décision : `VehiculeUseCase.declareDamaged` passe le véhicule EN_PANNE puis publie un VehiculeEnPanneEvent via le port out VehiculeStatutEventPublisher (voir DOM-04, DOM-07). L'annulation des contrats EN_ATTENTE est la réaction à cet événement (LISTENER-01) : le service véhicule ne modifie plus les contrats.

[DOM-06] Services du domaine (implémentations des ports in)
* [X] Implémenter ClientService, ContractService, VehiculeService en orchestrant validators, règles métier et ports out (les comportements différés sont listés ci-dessous).
* [X] Les services sont des classes Java pures : aucune annotation Spring (@Service, @Component, @Autowired), injection par constructeur uniquement. Leur instanciation est faite dans le module application (voir APP-01).
Cas "Véhicule en panne" :
* [X] `VehiculeService.declareDamaged` : passer le véhicule EN_PANNE et publier un VehiculeEnPanneEvent via VehiculeStatutEventPublisher.
* [X] Lorsqu'un véhicule passe EN_PANNE, annuler automatiquement les contrats associés EN_ATTENTE : `ContractService.cancelPendingContractsOfDamagedVehicle`, déclenché par le listener à réception de l'événement (idempotent, sans effet si le véhicule n'est plus EN_PANNE). Un contrat EN_COURS reste inchangé ; l'événement signale au listener qu'une location est impactée.
* [X] Filet de sécurité : `ContractService.cancelPendingContractsOfDamagedVehicles` rattrape les contrats EN_ATTENTE de véhicules EN_PANNE si le listener a échoué (pas de transaction MongoDB, et `declareDamaged` ne republie pas l'événement pour un véhicule déjà EN_PANNE).
* [X] `ContractService.finish` accepte un véhicule tombé en panne pendant la location : le contrat passe TERMINE, le véhicule reste EN_PANNE.
* [X] `VehiculeService.declareRepaired` remet le véhicule EN_LOCATION si un contrat EN_COURS ou EN_RETARD existe, DISPONIBLE sinon.
Cas "Suppressions" (un contrat est actif s'il est EN_ATTENTE, EN_COURS ou EN_RETARD) :
* [X] `ContractService.delete` refuse un contrat EN_COURS ou EN_RETARD (ContratNonModifiableException).
* [X] `ClientService.delete` refuse un client ayant un contrat actif (ClientAvecContratsActifsException).
* [X] `VehiculeService.delete` refuse un véhicule EN_LOCATION (VehiculeEnLocationException) ou ayant un contrat actif (VehiculeAvecContratsActifsException).
Cas "Contrôles de dates et de statut" (la date du jour vient du Clock injecté) :
* [X] `ContractService.create` et `update` refusent une dateDebut antérieure à aujourd'hui.
* [X] `ContractService.start` n'est possible qu'entre dateDebut et dateFin incluses.
* [X] La date de naissance d'un client et la date d'acquisition d'un véhicule ne peuvent pas être dans le futur (contrôle fait dans les services, à la création et à la modification).
* [X] `VehiculeService.create` refuse un véhicule créé EN_LOCATION.
Cas "Temps qui passe" :
* [X] Si la dateFin d'un contrat EN_COURS est dépassée sans restitution, passer le contrat EN_RETARD (`markLateContracts`).
* [X] Si ce retard empêche le démarrage d'un contrat suivant (EN_ATTENTE) sur le même véhicule, passer ce contrat suivant ANNULE (`cancelContractsWithUnreturnedVehicle`) à partir de sa dateDebut. La tolérance est de 0 jour après dateFin.
* [X] Règle ajoutée (le sujet invite à en proposer) : une réservation jamais démarrée dont la dateFin est passée (client absent) passe ANNULE (`cancelExpiredPendingContracts`). Elle ne pourrait plus démarrer (`start` refuse après dateFin) et, restée EN_ATTENTE, elle bloquerait la suppression du client et du véhicule.


[DOM-07] Ports out
* [X] Persistance : ClientPersistenceProvider, ContratPersistenceProvider, VehiculePersistenceProvider.
* [X] ContratPersistenceProvider expose `findByVehiculeId` et `findByStatut` pour ne pas charger tous les contrats.
* [X] Événements : port VehiculeStatutEventPublisher pour publier VehiculeEnPanneEvent, appelé par `VehiculeService.declareDamaged`.
---
### Module application (Composition root — assemblage Spring Boot)

[APP-01] Configuration des beans
* [X] Créer une classe @Configuration qui déclare ClientService, ContractService et VehiculeService en @Bean, en leur injectant les ports out (ClientPersistenceProvider, ContratPersistenceProvider, VehiculePersistenceProvider, VehiculeStatutEventPublisher). ClientService a aussi besoin de ContratPersistenceProvider et du Clock. Déclarer également les validators : `DomainConfiguration`.
* [X] Exposer chaque service sous son interface in (ClientUseCase, ContractUseCase, VehiculeUseCase) : les adapters in (REST, Listeners, Scheduler) ne dépendent que des ports. Les méthodes @Bean renvoient le type du port in.
* [X] Déclarer un Clock en @Bean et l'injecter dans les services du domaine (tests du temps sans attente réelle). Fuseau explicite configurable (`location.fuseau-horaire`, défaut Europe/Paris).

[APP-02] Point d'entrée & configuration
* [X] Classe main annotée @SpringBootApplication : scan des adapters (controllers, listeners, scheduler, providers) et activation de @EnableScheduling : `LocationApplication` (package racine `com.architecture`) et `SchedulingConfiguration` (désactivable par `scheduler.actif=false`).
* [X] application.yml : URI MongoDB (`MONGODB_URI`), fréquence X du scheduler et autres paramètres techniques. MongoDB local : `docker compose up -d` (`compose.yaml`). MongoDB tourne en replica set à un nœud (`rs0`, initialisé par le healthcheck) : les transactions l'exigent.

[APP-03] Règles de dépendance
* [X] domain ne dépend de rien ; chaque adapter ne dépend que de domain (jamais d'un autre adapter) ; seul application dépend de domain et de tous les adapters. Le faire respecter par la structure des modules Maven/Gradle (ArchUnit en option) : structure Maven + `ArchitectureTest` (ArchUnit), qui vérifie aussi que les adapters passent par les ports et jamais par les services concrets.
* [X] Ajouter un test de démarrage du contexte Spring (@SpringBootTest) qui vérifie que tous les ports sont bien câblés : `ApplicationWiringTest`, plus `VehiculeEnPanneFlowTest` (chaîne panne → writer → listener dans le vrai contexte) et `LocationApplicationEndToEndTest` (REST + MongoDB via Testcontainers, ignoré sans Docker).

### Adapter REST API (Port in — Exposition HTTP)

[REST-01] Controllers
* [X] ClientController : endpoints CRUD (création, lecture, mise à jour, suppression).
* [X] VehiculeController : endpoints CRUD + action dédiée de déclaration de panne / changement d'état (`declareDamaged`, `declareRepaired`).
* [X] ContratController : endpoints de création, consultation, mise à jour/clôture/annulation (`start`, `finish`, `cancel`).
* [X] Les controllers ne dépendent que des ports in (ClientUseCase, VehiculeUseCase, ContractUseCase), injectés par constructeur.

| Méthode | URI | Port in | Succès |
|---|---|---|---|
| GET | `/api/v1/clients` | `ClientUseCase.readAll` | 200 |
| GET | `/api/v1/clients/{id}` | `ClientUseCase.read` | 200 |
| POST | `/api/v1/clients` | `ClientUseCase.create` | 201 + `Location` |
| PUT | `/api/v1/clients/{id}` | `ClientUseCase.update` | 200 |
| DELETE | `/api/v1/clients/{id}` | `ClientUseCase.delete` | 204 |
| GET | `/api/v1/vehicules` | `VehiculeUseCase.readAll` | 200 |
| GET | `/api/v1/vehicules/{immatriculation}` | `VehiculeUseCase.read` | 200 |
| POST | `/api/v1/vehicules` | `VehiculeUseCase.create` | 201 + `Location` |
| PUT | `/api/v1/vehicules/{immatriculation}` | `VehiculeUseCase.update` (statut conservé) | 200 |
| DELETE | `/api/v1/vehicules/{immatriculation}` | `VehiculeUseCase.delete` | 204 |
| POST | `/api/v1/vehicules/{immatriculation}/panne` | `VehiculeUseCase.declareDamaged` | 200 |
| POST | `/api/v1/vehicules/{immatriculation}/reparation` | `VehiculeUseCase.declareRepaired` | 200 |
| GET | `/api/v1/contrats` | `ContractUseCase.readAll` | 200 |
| GET | `/api/v1/contrats/{id}` | `ContractUseCase.read` | 200 |
| POST | `/api/v1/contrats` | `ContractUseCase.create` (EN_ATTENTE) | 201 + `Location` |
| PUT | `/api/v1/contrats/{id}` | `ContractUseCase.update` (statut conservé) | 200 |
| DELETE | `/api/v1/contrats/{id}` | `ContractUseCase.delete` | 204 |
| POST | `/api/v1/contrats/{id}/demarrage` | `ContractUseCase.start` | 200 |
| POST | `/api/v1/contrats/{id}/cloture` | `ContractUseCase.finish` | 200 |
| POST | `/api/v1/contrats/{id}/annulation` | `ContractUseCase.cancel` | 200 |

Les statuts ne sont jamais saisis par le client de l'API : ils évoluent uniquement via les actions (sous-ressources POST) ou les traitements du domaine (événement panne, scheduler).

[REST-02] DTOs & Mappers
* [X] Créer les DTOs de requête et de réponse (records `ClientRequest/Response`, `VehiculeRequest/VehiculeUpdateRequest/Response`, `ContratRequest/Response`) afin de ne pas exposer directement les modèles du domaine.
* [X] Implémenter les mappers DTO <-> Domain (`*RestMapper`) et la validation syntaxique des entrées (Jakarta Bean Validation : `@NotBlank`, `@NotNull`, `@Size`...). Les invariants et règles métier (format SIV, cohérence des dates, dates non futures évaluées avec le `Clock` du domaine...) restent vérifiés par le domaine uniquement.
* [X] Pas de lecture préalable dans les controllers : un `PUT` transmet directement la demande au port in, qui conserve le statut enregistré (`Contrat.modifierDetails`, `Vehicule.modifierCaracteristiques`).

[REST-03] Gestion globale des erreurs
* [X] Mapper les exceptions métier du domaine vers des codes HTTP cohérents via `RestExceptionHandler` (réponses au format Problem Details, RFC 9457, avec une propriété `code`) :
    * 400 : validation Bean Validation (détail par champ dans `erreurs`), JSON illisible, identifiant mal formé, `IllegalArgumentException` levée par le domaine (saisie violant ses règles)
    * 404 : `RessourceIntrouvableException`
    * 409 : `ClientDejaExistantException`, `PermisDejaUtiliseException`, `VehiculeDejaExistantException`, `ChevauchementLocationException`, `ClientAvecContratsActifsException`, `VehiculeAvecContratsActifsException`
    * 422 : autres `ExceptionMetier` (transitions d'état interdites : `ContratNonModifiableException`, `VehiculeEnPanneException`, `VehiculeEnLocationException`...)
    * 500 : erreur inattendue (y compris une `IllegalArgumentException` levée hors du domaine, ex. par un adapter), journalisée, message générique sans détail technique
* [X] Tests `@WebMvcTest` des 3 controllers (use cases mockés) et test unitaire de `RestExceptionHandler` : `mvn -pl adapter-rest -am test`.
* [X] Toute nouvelle exception métier fait échouer `RestExceptionHandlerTest` tant que son statut HTTP n'y est pas déclaré explicitement.

[REST-04] Documentation de l'API
* [X] Description OpenAPI 3.1 générée depuis les controllers par springdoc-openapi (`/v3/api-docs`), consultable et testable avec Swagger UI (`/swagger-ui.html`).
* [X] `OpenApiConfiguration` : informations générales, tags, format d'erreur Problem Details déclaré une fois (réponses 400, 404, 409, 422, 500 réutilisables) ; 400 et 500 ajoutés à toutes les opérations.
* [X] Chaque opération documente son résumé, ses règles métier et ses codes d'erreur ; les DTOs de requête portent des exemples valides. Test : `OpenApiDocumentationTest`.
---

### Adapter BDD MongoDB (Port out — Persistance)

[MONGO-01] Entities & Mappers
* [x] Créer les Entitys/entities MongoDB (ClientEntity, VehiculeEntity, ContratEntity).
* [x] Implémenter les mappers Domain <-> MongoEntity (en veillant à la conversion des dates, statuts et références).

[MONGO-02] Repositories & Providers
* [X] Créer les interfaces Spring Data Mongo / repositories dédiés.
* [X] Implémenter ClientPersistenceProvider, ContratPersistenceProvider, VehiculePersistenceProvider en traduisant les opérations métier vers la base.
---

### Adapter Listeners (Port in — Réception d'événements)

[LISTENER-01] Event Listener
* [X] Implémenter le listener écoutant les événements de panne véhicule (VehiculeEnPanneEvent reçu via @EventListener sur le bus Spring en mémoire) : `VehiculeEnPanneEventListener`, exécution synchrone.
* [X] Mapper l'événement entrant et déléguer l'action au port in approprié (ContractUseCase / VehiculeUseCase) plutôt que de dupliquer la logique métier dans le listener : délégation à `ContractUseCase.cancelPendingContractsOfDamagedVehicle`, alerte journalisée si une location EN_COURS est impactée.
---

### Adapter Writer (Port out — Émission d'événements)
[WRITER-01] Event Publisher

* [X] Implémenter VehiculeStatutEventPublisher (publication via l'ApplicationEventPublisher de Spring : bus d'événements en mémoire, sans broker externe) : `VehiculeStatutSpringEventPublisher`, qui publie le record du domaine tel quel.
* [X] Aucune sérialisation (bus en mémoire) : gérer la journalisation et les erreurs levées par les listeners (exécution synchrone par défaut : une exception remonte à l'émetteur ; @Async en option). Choix : synchrone, l'exception d'un listener est journalisée avec le contexte de l'événement puis relancée sans être enveloppée.
---

### Adapter Scheduler (Port in — Tâches planifiées)

[SCHEDULER-01] Job planifié ("Clock")
* [X] Configurer une exécution périodique toutes les X minutes (paramétrable via configuration).
* [X] Appeler le port in (ContractUseCase) pour détecter les contrats dépassant dateFin (EN_RETARD, `markLateContracts`) puis annuler les contrats suivants incompatibles (ANNULE, `cancelContractsWithUnreturnedVehicle`), dans cet ordre.
* [X] Étape indépendante : annuler les réservations jamais démarrées dont la dateFin est passée (`cancelExpiredPendingContracts`), journalisées en INFO.
* [X] Garantir l'idempotence (relancer le scheduler plusieurs fois ne doit pas corrompre les états ni déclencher d'effets de bord indésirables).
* [X] Filet de sécurité "Véhicule en panne" : à chaque cycle, étape indépendante appelant `ContractUseCase.cancelPendingContractsOfDamagedVehicles`. Sans transaction MongoDB, si le listener échoue, le véhicule reste EN_PANNE mais ses contrats EN_ATTENTE ne sont pas annulés, et `declareDamaged` ne republie pas l'événement (retour anticipé si le véhicule est déjà EN_PANNE). Toute annulation faite par ce filet est journalisée en WARN.
---

## 3. Qualité, Tests & Préparation Soutenance
* [ ] [QUAL-01] Tests unitaires sur le domain : Tester chaque règle métier et chaque transition d'état sans démarrer MongoDB ni le contexte web (ex. JUnit 5 + mocks des ports out). En cours : des tests avec fournisseurs en mémoire couvrent déjà les services, validators et modèles.
* [ ] [QUAL-02] Tests d'intégration sur les adapters : Tester les repositories MongoDB, les endpoints REST et le déclenchement du scheduler/listener.
* [ ] [QUAL-03] Argumentaire d'architecture : Préparer vos justifications pour la soutenance (pourquoi isoler le domaine, comment gérer le chevauchement de dates et la concurrence sur un véhicule, et comment gérer les cas limites non encore tranchés par le métier).