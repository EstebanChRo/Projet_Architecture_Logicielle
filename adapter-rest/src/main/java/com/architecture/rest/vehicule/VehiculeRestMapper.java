package com.architecture.rest.vehicule;

import com.architecture.model.Immatriculation;
import com.architecture.model.Vehicule;
import com.architecture.rest.vehicule.dto.VehiculeRequest;
import com.architecture.rest.vehicule.dto.VehiculeResponse;
import com.architecture.rest.vehicule.dto.VehiculeUpdateRequest;

/**
 * Conversions entre les DTO REST et le modèle {@link Vehicule} du domaine.
 */
final class VehiculeRestMapper {

    private VehiculeRestMapper() {
    }

    /** Un véhicule ajouté au parc démarre DISPONIBLE (statut par défaut du domaine). */
    static Vehicule toNewDomain(VehiculeRequest request) {
        return new Vehicule(
                new Immatriculation(request.immatriculation()),
                request.marque(),
                request.modele(),
                request.motorisation(),
                request.couleur(),
                request.dateAcquisition(),
                null);
    }

    /**
     * Construit la demande de modification d'un véhicule identifié par l'URI.
     * Le statut n'est pas transmis : {@code VehiculeUseCase.update} ne modifie que les caractéristiques
     * et conserve le statut enregistré.
     */
    static Vehicule toDomain(Immatriculation immatriculation, VehiculeUpdateRequest request) {
        return new Vehicule(
                immatriculation,
                request.marque(),
                request.modele(),
                request.motorisation(),
                request.couleur(),
                request.dateAcquisition(),
                null);
    }

    static VehiculeResponse toResponse(Vehicule vehicule) {
        return new VehiculeResponse(
                vehicule.getImmatriculation().valeur(),
                vehicule.getMarque(),
                vehicule.getModele(),
                vehicule.getMotorisation(),
                vehicule.getCouleur(),
                vehicule.getdateAcquisition(),
                vehicule.getStatut());
    }
}
