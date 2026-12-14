package com.architecture.service;

import com.architecture.exception.ContratNonModifiableException;
import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.exception.VehiculeDejaEnLocationException;
import com.architecture.exception.VehiculeEnPanneException;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Implémentation du cas d'utilisation métier des contrats.
 * <p>
 * <b>Concurrence.</b> La règle « un véhicule n'est loué que par un seul client sur une période »
 * se vérifie en deux temps : lecture des contrats du véhicule, puis enregistrement. Sans protection,
 * deux réservations simultanées sur le même véhicule passent toutes les deux la vérification.
 * La création et la modification d'un contrat sont donc exécutées sous un verrou propre au véhicule :
 * deux réservations du même véhicule sont traitées l'une après l'autre, celles de véhicules différents
 * restent parallèles. Le verrou est en mémoire (Java pur, aucune dépendance technique) : il protège
 * une instance de l'application. Avec plusieurs instances, il faudrait une garantie côté base
 * (par exemple un index unique par véhicule et par jour réservé).
 */
public class ContractService implements ContractUseCase {
    private static final long DELAI_TOLERE_AVANT_ANNULATION_JOURS = 0;

    private final ContratPersistenceProvider contratPersistenceProvider;
    private final ClientPersistenceProvider clientPersistenceProvider;
    private final VehiculePersistenceProvider vehiculePersistenceProvider;
    private final ContratValidator validator;
    private final Clock clock;
    private final ConcurrentMap<Immatriculation, Object> verrousParVehicule = new ConcurrentHashMap<>();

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
        synchronized (verrou(contrat.getVehiculeId())) {
            return creer(contrat);
        }
    }

    private Contrat creer(Contrat contrat) {
        LocalDate aujourdhui = dateActuelle();
        validerDateDebut(contrat.getDateDebut(), aujourdhui);
        trouverClient(contrat.getClientId());
        Vehicule vehicule = trouverVehicule(contrat.getVehiculeId());
        Contrat nouveauContrat = new Contrat(
                ContractId.generate(),
                contrat.getClientId(),
                contrat.getVehiculeId(),
                contrat.getDateDebut(),
                contrat.getDateFin(),
                StatutContrat.EN_ATTENTE);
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
        synchronized (verrou(contrat.getVehiculeId())) {
            return modifier(contrat);
        }
    }

    private Contrat modifier(Contrat contrat) {
        Contrat existant = trouverContrat(contrat.getId());
        if (existant.getStatutContrat() != StatutContrat.EN_ATTENTE) {
            throw new ContratNonModifiableException("Seul un contrat EN_ATTENTE peut être modifié");
        }

        LocalDate aujourdhui = dateActuelle();
        validerDateDebut(contrat.getDateDebut(), aujourdhui);
        trouverClient(contrat.getClientId());
        Vehicule vehicule = trouverVehicule(contrat.getVehiculeId());
        Contrat contratModifie = existant.modifierDetails(
                contrat.getClientId(),
                contrat.getVehiculeId(),
                contrat.getDateDebut(),
                contrat.getDateFin());
        validator.validerCreation(contratModifie, vehicule, Optional.empty(), aujourdhui);
        validerAbsenceChevauchement(contratModifie, aujourdhui);
        return contratPersistenceProvider.save(contratModifie);
    }

    @Override
    public void delete(ContractId id) {
        Contrat contrat = trouverContrat(id);
        if (contrat.getStatutContrat() == StatutContrat.EN_COURS
                || contrat.getStatutContrat() == StatutContrat.EN_RETARD) {
            throw new ContratNonModifiableException(
                    "Un contrat EN_COURS ou EN_RETARD ne peut pas être supprimé");
        }
        contratPersistenceProvider.deleteById(id);
    }

    @Override
    public Contrat start(ContractId id) {
        Contrat contrat = trouverContrat(id);
        Vehicule vehicule = trouverVehicule(contrat.getVehiculeId());

        if (contrat.getStatutContrat() != StatutContrat.EN_ATTENTE) {
            throw new ContratNonModifiableException("Seul un contrat EN_ATTENTE peut être démarré");
        }
        LocalDate aujourdhui = dateActuelle();
        if (aujourdhui.isBefore(contrat.getDateDebut())) {
            throw new ContratNonModifiableException(
                    "Un contrat ne peut pas démarrer avant sa date de début");
        }
        if (aujourdhui.isAfter(contrat.getDateFin())) {
            throw new ContratNonModifiableException(
                    "Un contrat ne peut pas démarrer après sa date de fin");
        }
        if (vehicule.getStatut() == StatutVehicule.EN_PANNE) {
            throw new VehiculeEnPanneException("Impossible de louer un véhicule en panne");
        }
        if (vehicule.getStatut() == StatutVehicule.EN_LOCATION) {
            throw new VehiculeDejaEnLocationException("Le véhicule est déjà en location");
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
            throw new ContratNonModifiableException(
                    "Seul un contrat EN_COURS ou EN_RETARD peut être terminé");
        }

        contrat.terminer();
        if (vehicule.getStatut() == StatutVehicule.EN_LOCATION) {
            vehicule.terminerLocation();
        }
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
        List<Contrat> contratsMisEnRetard = contratPersistenceProvider.findByStatut(StatutContrat.EN_COURS).stream()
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
        List<Contrat> contratsEnRetard = contratPersistenceProvider.findByStatut(StatutContrat.EN_RETARD).stream()
                .filter(contrat -> aujourdhui.isAfter(
                        contrat.getDateFin().plusDays(DELAI_TOLERE_AVANT_ANNULATION_JOURS)))
                .toList();

        List<Contrat> contratsABloquer = contratPersistenceProvider.findByStatut(StatutContrat.EN_ATTENTE).stream()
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

    @Override
    public List<Contrat> cancelPendingContractsOfDamagedVehicle(Immatriculation immatriculation) {
        Objects.requireNonNull(immatriculation, "L'immatriculation est obligatoire");
        Vehicule vehicule = trouverVehicule(immatriculation);
        if (vehicule.getStatut() != StatutVehicule.EN_PANNE) {
            return List.of();
        }

        return annuler(contratPersistenceProvider.findByVehiculeId(immatriculation).stream()
                .filter(contrat -> contrat.getStatutContrat() == StatutContrat.EN_ATTENTE)
                .toList());
    }

    @Override
    public List<Contrat> cancelPendingContractsOfDamagedVehicles() {
        Map<Immatriculation, Boolean> vehiculeEnPanne = new HashMap<>();
        List<Contrat> contratsABloquer = contratPersistenceProvider.findByStatut(StatutContrat.EN_ATTENTE).stream()
                .filter(contrat -> vehiculeEnPanne.computeIfAbsent(contrat.getVehiculeId(), this::estEnPanne))
                .toList();
        return annuler(contratsABloquer);
    }

    private boolean estEnPanne(Immatriculation immatriculation) {
        return vehiculePersistenceProvider.findByImmatriculation(immatriculation)
                .map(vehicule -> vehicule.getStatut() == StatutVehicule.EN_PANNE)
                .orElse(false);
    }

    private List<Contrat> annuler(List<Contrat> contrats) {
        List<Contrat> contratsAnnules = new ArrayList<>(contrats.size());
        for (Contrat contrat : contrats) {
            contrat.annuler();
            contratsAnnules.add(contratPersistenceProvider.save(contrat));
        }
        return contratsAnnules;
    }

    private void validerAbsenceChevauchement(Contrat contrat, LocalDate aujourdhui) {
        for (Contrat existant : contratPersistenceProvider.findByVehiculeId(contrat.getVehiculeId())) {
            validator.validerAbsenceChevauchement(contrat, existant, aujourdhui);
        }
    }

    /**
     * Verrou d'un véhicule : le même objet est toujours renvoyé pour une même immatriculation.
     */
    private Object verrou(Immatriculation immatriculation) {
        return verrousParVehicule.computeIfAbsent(immatriculation, cle -> new Object());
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

    private void validerDateDebut(LocalDate dateDebut, LocalDate aujourdhui) {
        if (dateDebut.isBefore(aujourdhui)) {
            throw new IllegalArgumentException(
                    "La date de début du contrat ne peut pas être antérieure à aujourd'hui");
        }
    }
}
