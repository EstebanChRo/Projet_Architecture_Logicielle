package com.architecture.adapter.mongo.mapper;

import com.architecture.adapter.mongo.entities.VehiculeEntity;
import com.architecture.model.Immatriculation;
import com.architecture.model.StatutVehicule;
import com.architecture.model.Vehicule;

import java.time.LocalDate;
import java.util.Objects;

public final class VehiculeEntityMapper {
    private VehiculeEntityMapper() {
    }

    public static VehiculeEntity toDocument(Vehicule vehicule) {
        Objects.requireNonNull(vehicule, "Le véhicule est obligatoire");
        return new VehiculeEntity(
                vehicule.getImmatriculation().toString(),
                vehicule.getMarque(),
                vehicule.getModele(),
                vehicule.getMotorisation(),
                vehicule.getCouleur(),
                vehicule.getdateAcquisition().toString(),
                vehicule.getStatut().name());
    }

    public static Vehicule toDomain(VehiculeEntity entity) {
        Objects.requireNonNull(entity, "Le entity véhicule est obligatoire");
        return new Vehicule(
                new Immatriculation(entity.getImmatriculation()),
                entity.getMarque(),
                entity.getModele(),
                entity.getMotorisation(),
                entity.getCouleur(),
                LocalDate.parse(entity.getDateAcquisition()),
                StatutVehicule.valueOf(entity.getStatut()));
    }
}
