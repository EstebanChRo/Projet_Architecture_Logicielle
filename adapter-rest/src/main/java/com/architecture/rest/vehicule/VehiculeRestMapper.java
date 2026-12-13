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
     * Applique les attributs modifiables sur le véhicule existant : l'immatriculation
     * et le statut sont conservés, le statut n'évoluant que par les transitions métier.
     */
    static Vehicule applyUpdate(Vehicule existant, VehiculeUpdateRequest request) {
        existant.setMarque(request.marque());
        existant.setModele(request.modele());
        existant.setMotorisation(request.motorisation());
        existant.setCouleur(request.couleur());
        existant.setdateAcquisition(request.dateAcquisition());
        return existant;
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
