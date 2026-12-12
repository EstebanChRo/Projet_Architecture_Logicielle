package com.architecture.service;

import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.exception.VehiculeAvecContratsActifsException;
import com.architecture.exception.VehiculeEnLocationException;
import com.architecture.model.Immatriculation;
import com.architecture.model.StatutContrat;
import com.architecture.model.StatutVehicule;
import com.architecture.model.Vehicule;
import com.architecture.port.in.VehiculeUseCase;
import com.architecture.port.out.ContratPersistenceProvider;
import com.architecture.port.out.VehiculePersistenceProvider;
import com.architecture.validation.VehiculeValidator;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Implémentation du cas d'utilisation métier des véhicules.
 */
public class VehiculeService implements VehiculeUseCase {
    private static final Set<StatutContrat> STATUTS_CONTRAT_ACTIFS = Set.of(
            StatutContrat.EN_ATTENTE, StatutContrat.EN_COURS, StatutContrat.EN_RETARD);

    private final VehiculePersistenceProvider persistenceProvider;
    private final ContratPersistenceProvider contratPersistenceProvider;
    private final VehiculeValidator validator;

    public VehiculeService(
            VehiculePersistenceProvider persistenceProvider,
            ContratPersistenceProvider contratPersistenceProvider,
            VehiculeValidator validator) {
        this.persistenceProvider = Objects.requireNonNull(
                persistenceProvider, "Le fournisseur de persistance des véhicules est obligatoire");
        this.contratPersistenceProvider = Objects.requireNonNull(
                contratPersistenceProvider, "Le fournisseur de persistance des contrats est obligatoire");
        this.validator = Objects.requireNonNull(validator, "Le validateur des véhicules est obligatoire");
    }

    @Override
    public Vehicule create(Vehicule vehicule) {
        Objects.requireNonNull(vehicule, "Le véhicule à créer est obligatoire");
        validator.validerUniciteImmatriculation(
                vehicule, persistenceProvider.findByImmatriculation(vehicule.getImmatriculation()));
        return persistenceProvider.save(vehicule);
    }

    @Override
    public Vehicule read(Immatriculation immatriculation) {
        Objects.requireNonNull(immatriculation, "L'immatriculation est obligatoire");
        return persistenceProvider.findByImmatriculation(immatriculation)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Véhicule introuvable : " + immatriculation));
    }

    @Override
    public List<Vehicule> readAll() {
        return persistenceProvider.findAll();
    }

    @Override
    public Vehicule update(Vehicule vehicule) {
        Objects.requireNonNull(vehicule, "Le véhicule à modifier est obligatoire");
        Vehicule existant = read(vehicule.getImmatriculation());
        existant.modifierCaracteristiques(
                vehicule.getMarque(),
                vehicule.getModele(),
                vehicule.getMotorisation(),
                vehicule.getCouleur(),
                vehicule.getdateAcquisition());
        return persistenceProvider.save(existant);
    }

    @Override
    public void delete(Immatriculation immatriculation) {
        Vehicule vehicule = read(immatriculation);
        if (vehicule.getStatut() == StatutVehicule.EN_LOCATION) {
            throw new VehiculeEnLocationException(
                    "Impossible de supprimer un véhicule actuellement en location");
        }

        boolean contratActif = contratPersistenceProvider.findAll().stream()
                .filter(contrat -> contrat.getVehiculeId().equals(immatriculation))
                .anyMatch(contrat -> STATUTS_CONTRAT_ACTIFS.contains(contrat.getStatutContrat()));
        if (contratActif) {
            throw new VehiculeAvecContratsActifsException(
                    "Impossible de supprimer un véhicule associé à un contrat actif");
        }

        persistenceProvider.deleteByImmatriculation(immatriculation);
    }

    @Override
    public Vehicule declareDamaged(Immatriculation immatriculation) {
        throw new UnsupportedOperationException("La déclaration de panne sera implémentée ultérieurement");
    }

    @Override
    public Vehicule declareRepaired(Immatriculation immatriculation) {
        Vehicule vehicule = read(immatriculation);
        vehicule.remettreDisponible();
        return persistenceProvider.save(vehicule);
    }
}
