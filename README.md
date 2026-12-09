# Projet_Architecture_Logicielle
## Todo Cahier des Charges par Module

### Module `domain` (Cœur métier — 0 dépendance technique)

**[DOM-01] Modèles du domaine & Value Objects**
* [ ] Modéliser `Client` (`id` technique optionnel, `nom`, `prénom`, `dateNaissance`, `numPermis`, `adresse`).


* [ ] Modéliser `Vehicule` (`id` ou `immatriculation`, `marque`, `modèle`, `motorisation`, `couleur`, `immatriculation`, `dateAcquisition`, `statut` : `DISPONIBLE`, `EN_LOCATION`, `EN_PANNE`).


* [ ] Modéliser `Contrat` (`id`, `clientId` / `Client`, `vehiculeId` / `Vehicule`, `dateDebut`, `dateFin`, `statut` : `EN_ATTENTE`, `EN_COURS`, `TERMINE`, `EN_RETARD`, `ANNULE`).


* [ ] Encapsuler les transitions d'état et invariants directement dans les modèles/services du domaine.


**[DOM-02] Règles métier & Validators**
* [ ] Unicité d'un client par `(nom, prénom, dateNaissance)`.


* [ ] Unicité du `numPermis` entre deux clients distincts.


* [ ] Unicité d'un véhicule par `immatriculation`.


* [ ] Autoriser un client à louer plusieurs véhicules sur une même période, mais interdire qu'un véhicule soit loué par plusieurs clients sur une période qui se chevauche.


* [ ] Interdire la location/réservation d'un véhicule `EN_PANNE`.


**Cas "Véhicule en panne" :** Lorsqu'un véhicule passe `EN_PANNE`, annuler automatiquement les contrats associés `EN_ATTENTE` (et prévoir le traitement/alerte pour un contrat `EN_COURS` si pertinent).


**Cas "Temps qui passe" :**
* [ ] Si la `dateFin` d'un contrat `EN_COURS` est dépassée sans restitution, passer le contrat `EN_RETARD`.


* [ ] Si ce retard empêche le démarrage d'un contrat suivant (`EN_ATTENTE`) sur le même véhicule, passer ce contrat suivant `ANNULE`.






**[DOM-03] Exceptions métier**
* [ ] Créer des exceptions explicites (`ClientDejaExistantException`, `PermisDejaUtiliseException`, `VehiculeDejaExistantException`, `VehiculeEnPanneException`, `ChevauchementLocationException`, `ContratNonModifiableException`, `RessourceIntrouvableException`, etc.).


**[DOM-04] Événement métier**
* [ ] Définir l'événement `VehiculeEnPanneEvent` (identifiant/immatriculation du véhicule, horodatage, contexte utile).


**[DOM-05] Ports in (Use Cases)**
* [ ] `ClientUseCase` (créer, consulter, mettre à jour, supprimer un client).
* [ ] `ContractUseCase` (créer/réserver, démarrer/activer, clôturer/terminer, annuler, traiter les retards/impacts temporels).
* [ ] `VehiculeUseCase` (ajouter, consulter, mettre à jour, supprimer, déclarer en panne / remettre disponible).


**[DOM-06] Services du domaine (implémentations des ports in)**
* [ ] Implémenter `ClientService`, `ContractService`, `VehiculeService` en orchestrant validators, règles métier, ports `out` et publication d'événements.


**[DOM-07] Ports out**
* [ ] Persistance : `ClientPersistenceProvider`, `ContratPersistenceProvider`, `VehiculePersistenceProvider`, `EventPersistenceProvider`.
* [ ] Événements : `VehiculeStatutEventPublisher`.



---

### Adapter `REST API` (Port `in` — Exposition HTTP)

**[REST-01] Controllers**
* [ ] `ClientController` : endpoints CRUD (création, lecture, mise à jour, suppression).
* [ ] `VehiculeController` : endpoints CRUD + action dédiée de déclaration de panne / changement d'état.
* [ ] `ContratController` : endpoints de création, consultation, mise à jour/clôture/annulation.


**[REST-02] DTOs & Mappers**
* [ ] Créer les DTOs de requête et de réponse (`ClientRequest/Response`, `VehiculeRequest/Response`, `ContratRequest/Response`) afin de ne pas exposer directement les modèles du domaine.
* [ ] Implémenter les mappers `DTO <-> Domain` (et gérer la validation syntaxique des entrées API).


**[REST-03] Gestion globale des erreurs**
* [ ] Mapper les exceptions métier du domaine vers des codes HTTP cohérents (`400`, `404`, `409`, `422`) via un gestionnaire global d'erreurs.



---

### Adapter `BDD MongoDB` (Port `out` — Persistance)

**[MONGO-01] Entities & Mappers**
* [ ] Créer les documents/entities MongoDB (`ClientDocument`, `VehiculeDocument`, `ContratDocument`, et éventuellement `EventDocument` si `EventPersistenceProvider` écrit en base).
* [ ] Implémenter les mappers `Domain <-> MongoDocument` (en veillant à la conversion des dates, statuts et références).


**[MONGO-02] Repositories & Providers**
* [ ] Créer les interfaces Spring Data Mongo / repositories dédiés.
* [ ] Implémenter `ClientPersistenceProvider`, `ContratPersistenceProvider`, `VehiculePersistenceProvider` (et `EventPersistenceProvider`) en traduisant les opérations métier vers la base.



---

### Adapter `Listeners` (Port `in` — Réception d'événements)

**[LISTENER-01] Event Listener**
* [ ] Implémenter le listener écoutant les événements de panne véhicule (`VehiculeEnPanneEvent` / message reçu).
* [ ] Mapper l'événement entrant et déléguer l'action au port `in` approprié (`ContractUseCase` / `VehiculeUseCase`) plutôt que de dupliquer la logique métier dans le listener.



---

### Adapter `Writer` (Port `out` — Émission d'événements)

**[WRITER-01] Event Publisher**
* [ ] Implémenter `VehiculeStatutEventPublisher` (publication vers un bus/broker d'événements, événement applicatif ou flux de sortie configuré).
* [ ] Gérer la sérialisation et la journalisation/gestion d'erreur d'envoi.



---

### Adapter `Scheduler` (Port `in` — Tâches planifiées)

**[SCHEDULER-01] Job planifié ("Clock")**
* [ ] Configurer une exécution périodique toutes les `X` minutes (paramétrable via configuration).
* [ ] Appeler le port `in` (`ContractUseCase`) pour détecter les contrats dépassant `dateFin` (`EN_RETARD`) et annuler les contrats suivants incompatibles (`ANNULE`).
* [ ] Garantir l'idempotence (relancer le scheduler plusieurs fois ne doit pas corrompre les états ni déclencher d'effets de bord indésirables).



---

## 3. Qualité, Tests & Préparation Soutenance

* [ ] **[QUAL-01] Tests unitaires sur le `domain` :** Tester chaque règle métier et chaque transition d'état *sans* démarrer MongoDB ni le contexte web (ex. JUnit 5 + mocks des ports `out`).
* [ ] **[QUAL-02] Tests d'intégration sur les adapters :** Tester les repositories MongoDB, les endpoints REST et le déclenchement du scheduler/listener.
* [ ] **[QUAL-03] Argumentaire d'architecture :** Préparer vos justifications pour la soutenance (pourquoi isoler le domaine, comment gérer le chevauchement de dates et la concurrence sur un véhicule, et comment gérer les cas limites non encore tranchés par le métier).
