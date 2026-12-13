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
     * Construit la nouvelle version d'un contrat existant : le statut courant est conservé,
     * le domaine décidant si l'état du contrat autorise la modification.
     */
    static Contrat toUpdatedDomain(Contrat existant, ContratRequest request) {
        return new Contrat(
                existant.getId(),
                new ClientId(request.clientId()),
                new Immatriculation(request.immatriculation()),
                request.dateDebut(),
                request.dateFin(),
                existant.getStatutContrat());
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
