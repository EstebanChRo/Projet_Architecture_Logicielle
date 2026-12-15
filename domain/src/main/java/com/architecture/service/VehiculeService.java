package com.architecture.service;

import com.architecture.event.VehiculeEnPanneEvent;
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
import com.architecture.port.out.VehiculeStatutEventPublisher;
import com.architecture.validation.VehiculeValidator;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Implémentation du cas d'utilisation métier des véhicules.
 * <p>
 * Sujet du pattern Observer : la déclaration de panne publie un {@link VehiculeEnPanneEvent} par le port
 * {@link VehiculeStatutEventPublisher}, sans connaître les observateurs qui y réagissent.
 */
public class VehiculeService implements VehiculeUseCase {
    private static final Set<StatutContrat> STATUTS_CONTRAT_ACTIFS = Set.of(
            StatutContrat.EN_ATTENTE, StatutContrat.EN_COURS, StatutContrat.EN_RETARD);

    private final VehiculePersistenceProvider persistenceProvider;
    private final ContratPersistenceProvider contratPersistenceProvider;
    private final VehiculeStatutEventPublisher eventPublisher;
    private final VehiculeValidator validator;
    private final Clock clock;

    public VehiculeService(
            VehiculePersistenceProvider persistenceProvider,
            ContratPersistenceProvider contratPersistenceProvider,
            VehiculeStatutEventPublisher eventPublisher,
            VehiculeValidator validator,
            Clock clock) {
        this.persistenceProvider = Objects.requireNonNull(
                persistenceProvider, "Le fournisseur de persistance des véhicules est obligatoire");
        this.contratPersistenceProvider = Objects.requireNonNull(
                contratPersistenceProvider, "Le fournisseur de persistance des contrats est obligatoire");
        this.eventPublisher = Objects.requireNonNull(
                eventPublisher, "Le fournisseur de publication des événements est obligatoire");
        this.validator = Objects.requireNonNull(validator, "Le validateur des véhicules est obligatoire");
        this.clock = Objects.requireNonNull(clock, "L'horloge du domaine est obligatoire");
    }

    @Override
    public Vehicule create(Vehicule vehicule) {
        Objects.requireNonNull(vehicule, "Le véhicule à créer est obligatoire");
        if (vehicule.getStatut() == StatutVehicule.EN_LOCATION) {
            throw new VehiculeEnLocationException(
                    "Impossible de créer un véhicule actuellement en location");
        }
        validerDateAcquisition(vehicule.getdateAcquisition());
        validator.validerUniciteImmatriculation(
                vehicule, persistenceProvider.findByImmatriculation(vehicule.getImmatriculation()));
        return persistenceProvider.create(vehicule);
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
        validerDateAcquisition(vehicule.getdateAcquisition());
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

        boolean contratActif = contratPersistenceProvider.findByVehiculeId(immatriculation).stream()
                .anyMatch(contrat -> STATUTS_CONTRAT_ACTIFS.contains(contrat.getStatutContrat()));
        if (contratActif) {
            throw new VehiculeAvecContratsActifsException(
                    "Impossible de supprimer un véhicule associé à un contrat actif");
        }

        persistenceProvider.deleteByImmatriculation(immatriculation);
    }

    @Override
    public Vehicule declareDamaged(Immatriculation immatriculation) {
        Vehicule vehicule = read(immatriculation);
        StatutVehicule statutPrecedent = vehicule.getStatut();
        if (statutPrecedent == StatutVehicule.EN_PANNE) {
            return vehicule;
        }

        vehicule.declarerEnPanne();
        Vehicule vehiculeEnPanne = persistenceProvider.save(vehicule);
        // L'annulation des contrats EN_ATTENTE est une réaction à l'événement,
        // portée par ContractUseCase.cancelPendingContractsOfDamagedVehicle (adapter listener).
        eventPublisher.publish(new VehiculeEnPanneEvent(
                vehiculeEnPanne.getImmatriculation(), statutPrecedent, clock.instant()));
        return vehiculeEnPanne;
    }

    @Override
    public Vehicule declareRepaired(Immatriculation immatriculation) {
        Vehicule vehicule = read(immatriculation);
        boolean contratEnCours = contratPersistenceProvider.findByVehiculeId(immatriculation).stream()
                .anyMatch(contrat -> contrat.getStatutContrat() == StatutContrat.EN_COURS
                        || contrat.getStatutContrat() == StatutContrat.EN_RETARD);
        vehicule.remettreDisponible();
        if (contratEnCours) {
            vehicule.demarrerLocation();
        }
        return persistenceProvider.save(vehicule);
    }

    private void validerDateAcquisition(LocalDate dateAcquisition) {
        if (dateAcquisition.isAfter(LocalDate.now(clock))) {
            throw new IllegalArgumentException("La date d'acquisition ne peut pas être dans le futur");
        }
    }
}
