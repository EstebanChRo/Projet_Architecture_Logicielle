# Adapter in — Listeners

Ce module reçoit les événements métier publiés sur le bus d'événements Spring en mémoire et délègue
leur traitement aux ports in du domaine. Il dépend uniquement de `domain` et de Spring Context ; il ne
connaît pas l'adapter `writer` qui publie les événements.

## `VehiculeEnPanneEventListener`

Écoute `VehiculeEnPanneEvent` (record pur du domaine, transporté par Spring dans un
`PayloadApplicationEvent`) via `@EventListener`.

1. `VehiculeUseCase.declareDamaged` passe le véhicule EN_PANNE et publie l'événement.
2. Le listener extrait l'immatriculation et appelle `ContractUseCase.cancelPendingContractsOfDamagedVehicle`.
3. Le domaine annule les contrats EN_ATTENTE du véhicule. Les contrats EN_COURS/EN_RETARD sont conservés.
4. Si l'événement signale une location en cours impactée (`impacteUneLocationEnCours()`), une alerte est journalisée.

Aucune règle métier n'est portée par le listener : le filtrage des contrats, l'idempotence et la
vérification que le véhicule est toujours EN_PANNE sont faits dans `ContractService`.

## Choix techniques

- **Synchrone** (pas de `@Async`) : la réaction s'exécute dans le fil de la déclaration de panne, et la
  réponse de l'appel déclencheur reflète l'état final (contrats EN_ATTENTE déjà annulés).
- **Ce que le synchrone ne garantit pas** : il ordonne les étapes dans *un* fil, pas entre plusieurs
  requêtes. Un démarrage de contrat (`ContractUseCase.start`) reçu *après* l'enregistrement de la panne
  est bien refusé, car il relit le véhicule EN_PANNE. En revanche, un démarrage déjà en cours dans un
  autre fil, qui a lu le véhicule avant la panne, peut encore écrire après elle : il n'y a ni transaction
  ni verrou entre les deux requêtes. C'est une limite connue de l'application, pas un effet du
  choix synchrone/asynchrone.
- **Erreurs** : une exception du cas d'utilisation est journalisée puis relancée telle quelle. Elle
  remonte à l'émetteur, qui conserve le type de l'exception métier (utile pour le mapping HTTP).
- Le bean est un `@Component` détecté par le scan du module `application` ; il ne dépend que de
  l'interface `ContractUseCase`.

## Tests

- `VehiculeEnPanneEventListenerTest` : délégation au port in (Mockito) et propagation des erreurs.
- `VehiculeEnPanneEventListenerIntegrationTest` : un événement publié via `ApplicationEventPublisher`
  atteint bien le listener dans un contexte Spring minimal.
