# Adapter in — REST API

Ce module expose les cas d'utilisation du domaine par une API HTTP JSON avec Spring MVC. Les contrôleurs
valident la forme des requêtes, convertissent les DTO en objets du domaine puis délèguent aux ports in ;
ils ne portent pas les règles métier. Le module dépend de `domain`, de Spring Web et de Bean Validation.

## Ressources

### Clients — `/api/v1/clients`

- `GET /` : liste les clients ; `GET /{id}` : lit un client par UUID.
- `POST /` : crée un client et renvoie `201 Created`, le corps créé et son URI dans `Location`.
- `PUT /{id}` : remplace les données modifiables du client.
- `DELETE /{id}` : supprime le client (`204 No Content`), sauf s'il est lié à des contrats actifs.

### Contrats — `/api/v1/contrats`

- `GET /` et `GET /{id}` : liste et lit les contrats.
- `POST /` : crée une réservation ; le statut initial est `EN_ATTENTE`.
- `PUT /{id}` : modifie une réservation encore `EN_ATTENTE`.
- `DELETE /{id}` : supprime un contrat ; les contrats `EN_COURS` ou `EN_RETARD` ne sont pas supprimables.
- `POST /{id}/demarrage` : démarre la location.
- `POST /{id}/cloture` : clôture une location `EN_COURS` ou `EN_RETARD`.
- `POST /{id}/annulation` : annule une réservation.

Les transitions métier utilisent des sous-ressources d'action plutôt que des mises à jour directes du
statut. Les traitements périodiques, comme le passage en retard, ne sont pas exposés par cette API.

### Véhicules — `/api/v1/vehicules`

- `GET /` et `GET /{immatriculation}` : liste et lit les véhicules (identifiés par leur immatriculation).
- `POST /` : ajoute un véhicule, initialement `DISPONIBLE`.
- `PUT /{immatriculation}` : modifie ses caractéristiques sans changer l'immatriculation ni le statut.
- `DELETE /{immatriculation}` : supprime le véhicule s'il n'est pas en location et n'a pas de contrat actif.
- `POST /{immatriculation}/panne` : déclare une panne.
- `POST /{immatriculation}/reparation` : remet le véhicule en disponibilité.

## Validation et erreurs HTTP

Les DTO appliquent les contraintes de forme (champs obligatoires, tailles, types et dates présentes).
Les invariants métier — par exemple chevauchements de location, transitions de statut, formats métier
et unicité — restent vérifiés dans le domaine. L'immatriculation et le numéro de permis sont convertis
par les mappers REST en objets valeur du domaine.

`RestExceptionHandler` traduit les erreurs en réponses Problem Details (RFC 9457) avec une propriété
`code` :

- `400` pour une requête invalide ou une erreur Bean Validation (`erreurs` détaille les champs concernés) ;
- `404` pour une ressource introuvable ;
- `409` pour les conflits d'unicité, de chevauchement ou de suppression de ressources liées ;
- `422` pour une règle métier qui refuse l'opération ;
- `500` pour les erreurs inattendues, journalisées sans révéler de détails techniques au client.

## Tests

- `ClientControllerTest`, `ContratControllerTest` et `VehiculeControllerTest` : délégation aux cas
  d'utilisation, codes HTTP et conversions des DTO.
- `RestExceptionHandlerTest` : mapping des exceptions et format des erreurs.
