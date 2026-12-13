package com.architecture.rest.contrat;

import com.architecture.model.ClientId;
import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;
import com.architecture.rest.contrat.dto.ContratRequest;
import com.architecture.rest.contrat.dto.ContratResponse;

/**
 * Conversions entre les DTO REST et le modèle {@link Contrat} du domaine.
 */
final class ContratRestMapper {

    private ContratRestMapper() {
    }

    /** Une réservation démarre EN_ATTENTE (statut par défaut du domaine), avec un identifiant généré. */
    static Contrat toNewDomain(ContratRequest request) {
        return new Contrat(
                ContractId.generate(),
                new ClientId(request.clientId()),
                new Immatriculation(request.immatriculation()),
                request.dateDebut(),
                request.dateFin(),
                null);
    }

    /**
     * Construit la demande de modification d'un contrat identifié par l'URI.
     * Le statut n'est pas transmis : {@code ContractUseCase.update} conserve le statut enregistré
     * et refuse la modification d'un contrat qui n'est plus EN_ATTENTE.
     */
    static Contrat toDomain(ContractId id, ContratRequest request) {
        return new Contrat(
                id,
                new ClientId(request.clientId()),
                new Immatriculation(request.immatriculation()),
                request.dateDebut(),
                request.dateFin(),
                null);
    }

    static ContratResponse toResponse(Contrat contrat) {
        return new ContratResponse(
                contrat.getId().valeur(),
                contrat.getClientId().valeur(),
                contrat.getVehiculeId().valeur(),
                contrat.getDateDebut(),
                contrat.getDateFin(),
                contrat.getStatutContrat());
    }
}
