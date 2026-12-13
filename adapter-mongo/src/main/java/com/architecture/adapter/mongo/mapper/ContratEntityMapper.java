package com.architecture.adapter.mongo.mapper;

import com.architecture.adapter.mongo.entities.ContratEntity;
import com.architecture.model.ClientId;
import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;
import com.architecture.model.StatutContrat;

import java.time.LocalDate;
import java.util.Objects;

public final class ContratEntityMapper {
    private ContratEntityMapper() {
    }

    public static ContratEntity toDocument(Contrat contrat) {
        Objects.requireNonNull(contrat, "Le contrat est obligatoire");
        return new ContratEntity(
                contrat.getId().toString(),
                contrat.getClientId().toString(),
                contrat.getVehiculeId().toString(),
                contrat.getDateDebut().toString(),
                contrat.getDateFin().toString(),
                contrat.getStatutContrat().name());
    }

    public static Contrat toDomain(ContratEntity entity) {
        Objects.requireNonNull(entity, "Le entity contrat est obligatoire");
        return new Contrat(
                ContractId.fromString(entity.getId()),
                ClientId.fromString(entity.getClientId()),
                new Immatriculation(entity.getVehiculeId()),
                LocalDate.parse(entity.getDateDebut()),
                LocalDate.parse(entity.getDateFin()),
                StatutContrat.valueOf(entity.getStatut()));
    }
}
