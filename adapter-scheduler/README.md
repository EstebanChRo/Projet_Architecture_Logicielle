# Adapter in — Scheduler

Ce module déclenche périodiquement les traitements de contrats du domaine. Il dépend uniquement de
`domain` et de Spring Context : aucune règle métier ni accès à la persistance n'est porté par le
scheduler. L'activation de `@EnableScheduling` appartient au module `application`.

## `ContratScheduler`

À chaque cycle, le scheduler appelle le port in `ContractUseCase` dans cet ordre :

1. `markLateContracts` passe EN_RETARD les contrats EN_COURS dont la date de fin est dépassée.
2. `cancelContractsWithUnreturnedVehicle` annule les contrats EN_ATTENTE qui ne peuvent pas démarrer
   parce que le véhicule n'a pas été restitué.

L'ordre est important : le second traitement doit pouvoir prendre en compte les contrats que le
premier vient de passer EN_RETARD. Le scheduler journalise le nombre de contrats passés EN_RETARD ;
les annulations sont journalisées en WARN avec leurs identifiants afin que les clients concernés
puissent être prévenus.

## Choix techniques

- **Intervalle** : `scheduler.contrats.intervalle` accepte une durée ISO-8601 et vaut `PT5M` par
  défaut. La valeur peut être définie dans `application.yml` ou remplacée par la configuration de
  l'environnement.
- **`fixedDelay`** : le délai est compté après la fin d'un cycle. Les exécutions ne se chevauchent
  donc pas sur une même instance du scheduler.
- **Erreurs** : une `RuntimeException` est journalisée au niveau ERROR avec sa stacktrace et n'est
  pas relancée. Si `markLateContracts` échoue, l'annulation n'est pas appelée pendant ce cycle ; le
  cycle suivant réessaiera.
- **Idempotence** : elle est garantie par les opérations du domaine, pas par l'adapter. Les appels
  répétés ne retraitent pas les contrats déjà passés EN_RETARD ou annulés.
- **Limites** : `fixedDelay` ne coordonne pas plusieurs instances de l'application ; chacune peut
  exécuter son propre cycle. Il n'y a pas non plus de verrouillage avec les requêtes concurrentes de
  l'API REST. L'idempotence du domaine facilite les reprises, mais ne constitue pas une coordination
  entre ces accès concurrents.

## Tests

- `ContratSchedulerTest` : ordre des appels, gestion des erreurs et reprise au cycle suivant
  (JUnit 5, Mockito).
- `ContratSchedulerIntegrationTest` : exécution périodique dans un contexte Spring minimal avec
  `@EnableScheduling`, vérifiée par Awaitility.
- `ContratSchedulerIdempotenceTest` : transitions et absence de nouveaux appels à `save` après des
  cycles répétés, avec le vrai `ContractService`, des ports mémoire et un `Clock.fixed`.
