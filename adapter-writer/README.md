# Adapter out — Writer (publication d'événements)

Ce module implémente le port out `VehiculeStatutEventPublisher` du domaine en publiant les événements
sur le bus d'événements Spring en mémoire (`ApplicationEventPublisher`), sans broker externe. Il dépend
uniquement de `domain` et de Spring Context ; il ne connaît pas les listeners qui consomment les événements.

## `VehiculeStatutSpringEventPublisher`

1. `VehiculeService.declareDamaged` passe le véhicule EN_PANNE, le sauvegarde, puis appelle le port
   `VehiculeStatutEventPublisher.publish`.
2. L'adapter publie le `VehiculeEnPanneEvent` tel quel sur le bus : c'est un record pur du domaine,
   que Spring enveloppe dans un `PayloadApplicationEvent`. Aucune sérialisation n'est nécessaire.
3. Les `@EventListener` abonnés (ex. `VehiculeEnPanneEventListener` du module `adapter-listener`)
   s'exécutent avant le retour de `publish`.

## Choix techniques

- **Synchrone** (pas de `@Async` ni de multicaster asynchrone) : la réaction à la panne (annulation des
  contrats EN_ATTENTE) est terminée quand `declareDamaged` rend la main.
- **Erreurs** : une exception levée par un listener est journalisée (niveau ERROR, avec l'immatriculation)
  puis relancée telle quelle. L'appelant conserve le type de l'exception métier, utile pour le mapping
  HTTP. La pile d'appels n'est pas rejournalisée ici : le listener qui a échoué l'a déjà fait.
- Le bean est un `@Component` détecté par le scan du module `application`, exposé sous l'interface
  du port out.

## Tests

- `VehiculeStatutSpringEventPublisherTest` : publication de l'événement tel quel, propagation des erreurs,
  refus d'un événement nul (Mockito).
- `VehiculeStatutSpringEventPublisherIntegrationTest` : dans un contexte Spring minimal, un listener reçoit
  l'événement dans le même fil, et son exception remonte à l'émetteur.
