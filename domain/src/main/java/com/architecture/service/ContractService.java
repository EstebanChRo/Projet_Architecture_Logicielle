package com.architecture.service;

import com.architecture.exception.ContratNonModifiableException;
import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.model.Immatriculation;
import com.architecture.model.StatutContrat;
import com.architecture.model.StatutVehicule;
import com.architecture.model.Vehicule;
import com.architecture.port.in.ContractUseCase;
import com.architecture.port.out.ClientPersistenceProvider;
import com.architecture.port.out.ContratPersistenceProvider;
import com.architecture.port.out.VehiculePersistenceProvider;
import com.architecture.validation.ContratValidator;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Implémentation du cas d'utilisation métier des contrats.
 */
public class ContractService implements ContractUseCase {
    private static final long DELAI_TOLERE_AVANT_ANNULATION_JOURS = 0;

    private final ContratPersistenceProvider contratPersistenceProvider;
    private final ClientPersistenceProvider clientPersistenceProvider;
    private final VehiculePersistenceProvider vehiculePersistenceProvider;
    private final ContratValidator validator;
    private final Clock clock;

    public ContractService(
            ContratPersistenceProvider contratPersistenceProvider,
            ClientPersistenceProvider clientPersistenceProvider,
            VehiculePersistenceProvider vehiculePersistenceProvider,
            ContratValidator validator,
            Clock clock) {
        this.contratPersistenceProvider = Objects.requireNonNull(
                contratPersistenceProvider, "Le fournisseur de persistance des contrats est obligatoire");
        this.clientPersistenceProvider = Objects.requireNonNull(
                clientPersistenceProvider, "Le fournisseur de persistance des clients est obligatoire");
        this.vehiculePersistenceProvider = Objects.requireNonNull(
                vehiculePersistenceProvider, "Le fournisseur de persistance des véhicules est obligatoire");
        this.validator = Objects.requireNonNull(validator, "Le validateur des contrats est obligatoire");
        this.clock = Objects.requireNonNull(clock, "L'horloge du domaine est obligatoire");
    }

    @Override
    public Contrat create(Contrat contrat) {
        Objects.requireNonNull(contrat, "Le contrat à créer est obligatoire");
        trouverClient(contrat.getClientId());
        Vehicule vehicule = trouverVehicule(contrat.getVehiculeId());
        Contrat nouveauContrat = new Contrat(
                ContractId.generate(),
                contrat.getClientId(),
                contrat.getVehiculeId(),
                contrat.getDateDebut(),
                contrat.getDateFin(),
                StatutContrat.EN_ATTENTE);
        LocalDate aujourdhui = dateActuelle();
        validator.validerCreation(nouveauContrat, vehicule, Optional.empty(), aujourdhui);
        validerAbsenceChevauchement(nouveauContrat, aujourdhui);
        return contratPersistenceProvider.save(nouveauContrat);
    }

    @Override
    public Contrat read(ContractId id) {
        return trouverContrat(id);
    }

    @Override
    public List<Contrat> readAll() {
        return contratPersistenceProvider.findAll();
    }

    @Override
    public Contrat update(Contrat contrat) {
        Objects.requireNonNull(contrat, "Le contrat à modifier est obligatoire");
        Contrat existant = trouverContrat(contrat.getId());
        if (existant.getStatutContrat() != StatutContrat.EN_ATTENTE) {
            throw new ContratNonModifiableException("Seul un contrat EN_ATTENTE peut être modifié");
        }

        trouverClient(contrat.getClientId());
        Vehicule vehicule = trouverVehicule(contrat.getVehiculeId());
        Contrat contratModifie = existant.modifierDetails(
                contrat.getClientId(),
                contrat.getVehiculeId(),
                contrat.getDateDebut(),
                contrat.getDateFin());
        LocalDate aujourdhui = dateActuelle();
        validator.validerCreation(contratModifie, vehicule, Optional.empty(), aujourdhui);
        validerAbsenceChevauchement(contratModifie, aujourdhui);
        return contratPersistenceProvider.save(contratModifie);
    }

    @Override
    public void delete(ContractId id) {
        Contrat contrat = trouverContrat(id);
        if (contrat.getStatutContrat() == StatutContrat.EN_COURS) {
            throw new ContratNonModifiableException("Un contrat EN_COURS ne peut pas être supprimé");
        }
        contratPersistenceProvider.deleteById(id);
    }

    @Override
    public Contrat start(ContractId id) {
        Contrat contrat = trouverContrat(id);
        Vehicule vehicule = trouverVehicule(contrat.getVehiculeId());

        if (contrat.getStatutContrat() != StatutContrat.EN_ATTENTE) {
            contrat.demarrer();
        }
        if (vehicule.getStatut() == StatutVehicule.EN_PANNE
                || vehicule.getStatut() == StatutVehicule.EN_LOCATION) {
            vehicule.demarrerLocation();
        }

        contrat.demarrer();
        vehicule.demarrerLocation();
        Contrat contratEnregistre = contratPersistenceProvider.save(contrat);
        vehiculePersistenceProvider.save(vehicule);
        return contratEnregistre;
    }

    @Override
    public Contrat finish(ContractId id) {
        Contrat contrat = trouverContrat(id);
        Vehicule vehicule = trouverVehicule(contrat.getVehiculeId());

        if (contrat.getStatutContrat() != StatutContrat.EN_COURS
                && contrat.getStatutContrat() != StatutContrat.EN_RETARD) {
            contrat.terminer();
        }
        if (vehicule.getStatut() != StatutVehicule.EN_LOCATION) {
            vehicule.terminerLocation();
        }

        contrat.terminer();
        vehicule.terminerLocation();
        Contrat contratEnregistre = contratPersistenceProvider.save(contrat);
        vehiculePersistenceProvider.save(vehicule);
        return contratEnregistre;
    }

    @Override
    public Contrat cancel(ContractId id) {
        Contrat contrat = trouverContrat(id);
        contrat.annuler();
        return contratPersistenceProvider.save(contrat);
    }

    @Override
    public List<Contrat> markLateContracts() {
        LocalDate aujourdhui = dateActuelle();
        List<Contrat> contratsMisEnRetard = contratPersistenceProvider.findAll().stream()
                .filter(contrat -> contrat.getStatutContrat() == StatutContrat.EN_COURS)
                .filter(contrat -> aujourdhui.isAfter(contrat.getDateFin()))
                .toList();

        List<Contrat> contratsEnregistres = new ArrayList<>(contratsMisEnRetard.size());
        for (Contrat contrat : contratsMisEnRetard) {
            contrat.marquerEnRetard(aujourdhui);
            contratsEnregistres.add(contratPersistenceProvider.save(contrat));
        }
        return contratsEnregistres;
    }

    @Override
    public List<Contrat> cancelContractsWithUnreturnedVehicle() {
        LocalDate aujourdhui = dateActuelle();
        List<Contrat> contrats = contratPersistenceProvider.findAll();
        List<Contrat> contratsEnRetard = contrats.stream()
                .filter(contrat -> contrat.getStatutContrat() == StatutContrat.EN_RETARD)
                .filter(contrat -> aujourdhui.isAfter(
                        contrat.getDateFin().plusDays(DELAI_TOLERE_AVANT_ANNULATION_JOURS)))
                .toList();

        List<Contrat> contratsABloquer = contrats.stream()
                .filter(contrat -> contrat.getStatutContrat() == StatutContrat.EN_ATTENTE)
                .filter(contrat -> !contrat.getDateDebut().isAfter(aujourdhui))
                .filter(contrat -> contratsEnRetard.stream().anyMatch(enRetard ->
                        enRetard.getVehiculeId().equals(contrat.getVehiculeId())
                                && enRetard.getDateFin().isBefore(contrat.getDateDebut())))
                .toList();

        List<Contrat> contratsAnnules = new ArrayList<>(contratsABloquer.size());
        for (Contrat contrat : contratsABloquer) {
            contrat.annuler();
            contratsAnnules.add(contratPersistenceProvider.save(contrat));
        }
        return contratsAnnules;
    }

    private void validerAbsenceChevauchement(Contrat contrat, LocalDate aujourdhui) {
        List<Contrat> contratsCandidats =
                contratPersistenceProvider.findOverlappingByVehiculeAndPeriod(
                        contrat.getVehiculeId(), contrat.getDateDebut(), contrat.getDateFin());
        List<Contrat> contratsEnRetardPourCeVehicule = contratPersistenceProvider.findAll().stream()
                .filter(existant -> existant.getVehiculeId().equals(contrat.getVehiculeId()))
                .filter(existant -> existant.getStatutContrat() == StatutContrat.EN_RETARD)
                .toList();

        Map<ContractId, Contrat> contratsParId = new LinkedHashMap<>();
        contratsCandidats.forEach(existant -> contratsParId.put(existant.getId(), existant));
        contratsEnRetardPourCeVehicule.forEach(existant -> contratsParId.put(existant.getId(), existant));
        for (Contrat existant : contratsParId.values()) {
            validator.validerAbsenceChevauchement(contrat, existant, aujourdhui);
        }
    }

    private Client trouverClient(ClientId id) {
        return clientPersistenceProvider.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Client introuvable : " + id));
    }

    private Vehicule trouverVehicule(Immatriculation immatriculation) {
        return vehiculePersistenceProvider.findByImmatriculation(immatriculation)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Véhicule introuvable : " + immatriculation));
    }

    private Contrat trouverContrat(ContractId id) {
        Objects.requireNonNull(id, "L'identifiant contrat est obligatoire");
        return contratPersistenceProvider.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Contrat introuvable : " + id));
    }

    private LocalDate dateActuelle() {
        return LocalDate.now(clock);
    }
}
