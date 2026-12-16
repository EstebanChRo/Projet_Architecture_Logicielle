# Domain — cœur métier

Ce module porte le modèle et les règles métier de gestion de locations de véhicules. Il constitue le
cœur hexagonal de l'application : il ne dépend ni de Spring, ni de MongoDB, ni de l'API REST. Ses
dépendances de production se limitent au JDK ; les tests utilisent JUnit 5.

## Modèle métier

- `Client`, identifié par un `ClientId`, possède une identité, une date de naissance, un numéro de permis
  et une adresse. Une identité et un numéro de permis ne peuvent pas être partagés.
- `Vehicule`, identifié par son immatriculation, possède ses caractéristiques et un statut
  (`DISPONIBLE`, `EN_LOCATION` ou `EN_PANNE`). Ses changements d'état sont contrôlés par le modèle.
- `Contrat`, identifié par un `ContractId`, associe un client à un véhicule sur une période. Il suit les
  statuts `EN_ATTENTE`, `EN_COURS`, `EN_RETARD`, `TERMINE` et `ANNULE`.
- Les identifiants, immatriculations et numéros de permis sont représentés par des objets valeur.
  Les exceptions métier nommées rendent les refus explicites.

## Cas d'utilisation et règles

Les ports in `ClientUseCase`, `ContractUseCase` et `VehiculeUseCase` décrivent les opérations proposées
aux adaptateurs entrants. `ClientService`, `ContractService` et `VehiculeService` les implémentent en
coordonnant le modèle, les validateurs et les ports out.

- Les clients ne peuvent pas être supprimés tant qu'ils ont un contrat `EN_ATTENTE`, `EN_COURS` ou
  `EN_RETARD`. L'identité et le permis sont vérifiés lors de la création et de la mise à jour ; la date
  de naissance et la date d'acquisition ne peuvent pas être dans le futur.
- Les contrats requièrent un client et un véhicule existants, des dates cohérentes et un véhicule louable.
  Le client doit être majeur le jour de la réservation (création ou modification du contrat).
  Les périodes bloquantes (`EN_ATTENTE`, `EN_COURS`, `EN_RETARD`) d'un même véhicule ne peuvent pas se
  chevaucher ; un contrat `EN_RETARD` continue d'occuper le véhicule jusqu'à sa restitution.
- Le démarrage et la clôture d'une location mettent à jour le contrat et le statut du véhicule ensemble.
  Seuls les contrats en attente sont modifiables ; un contrat en cours ou en retard ne peut pas être
  supprimé ni simplement annulé.
- Les traitements de retard, d'annulation d'une réservation empêchée par une restitution manquante et
  d'annulation des réservations d'un véhicule en panne sont idempotents.
- Les opérations temporelles utilisent une `Clock` injectée, ce qui rend les règles de date déterministes
  dans les tests.

Les ports out `ClientPersistenceProvider`, `ContratPersistenceProvider` et `VehiculePersistenceProvider`
définissent les besoins de persistance sans imposer de technologie. `VehiculeStatutEventPublisher`
permet au service véhicule de publier `VehiculeEnPanneEvent` sans dépendance au mécanisme de transport.
Lors d'une panne, le véhicule est enregistré avant la publication ; les autres adaptateurs peuvent
réagir à l'événement, notamment pour annuler ses contrats `EN_ATTENTE`. Une nouvelle déclaration sur un
véhicule déjà en panne ne republie pas l'événement.

## Tests

- `ValueObjectsTest`, `EntitesIdentityTest` et `ExceptionsMetierTest` : objets valeur, identité des
  entités et exceptions métier.
- `ClientAndVehiculeValidatorTest` et `ContratValidatorTest` : contraintes d'unicité, majorité du client,
  louabilité et chevauchements de périodes.
- `EtapeValidationTest` : parcours de la chaîne de validation (ordre des étapes, arrêt au premier refus).
- `DomainServicesTest` : cas d'utilisation avec des ports de persistance et de publication en mémoire.
- `VehiculeEnPanneEventTest` : validation et comportement de l'événement métier.
