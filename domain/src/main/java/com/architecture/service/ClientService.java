package com.architecture.service;

import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.exception.ClientAvecContratsActifsException;
import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.model.StatutContrat;
import com.architecture.port.in.ClientUseCase;
import com.architecture.port.out.ClientPersistenceProvider;
import com.architecture.port.out.ContratPersistenceProvider;
import com.architecture.validation.ClientValidator;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Implémentation du cas d'utilisation métier des clients.
 */
public class ClientService implements ClientUseCase {
    private static final Set<StatutContrat> STATUTS_CONTRAT_ACTIFS = Set.of(
            StatutContrat.EN_ATTENTE, StatutContrat.EN_COURS, StatutContrat.EN_RETARD);

    private final ClientPersistenceProvider persistenceProvider;
    private final ContratPersistenceProvider contratPersistenceProvider;
    private final ClientValidator validator;

    public ClientService(
            ClientPersistenceProvider persistenceProvider,
            ContratPersistenceProvider contratPersistenceProvider,
            ClientValidator validator) {
        this.persistenceProvider = Objects.requireNonNull(
                persistenceProvider, "Le fournisseur de persistance des clients est obligatoire");
        this.contratPersistenceProvider = Objects.requireNonNull(
                contratPersistenceProvider, "Le fournisseur de persistance des contrats est obligatoire");
        this.validator = Objects.requireNonNull(validator, "Le validateur des clients est obligatoire");
    }

    @Override
    public Client create(Client client) {
        Objects.requireNonNull(client, "Le client à créer est obligatoire");
        Client nouveauClient = new Client(
                ClientId.generate(),
                client.getPrenom(),
                client.getNom(),
                client.getDateNaissance(),
                client.getNumPermis(),
                client.getAdresse());
        validator.validerUnicite(
                nouveauClient,
                persistenceProvider.findByIdentity(
                        nouveauClient.getNom(), nouveauClient.getPrenom(), nouveauClient.getDateNaissance()),
                persistenceProvider.findByNumPermis(nouveauClient.getNumPermis()));
        return persistenceProvider.save(nouveauClient);
    }

    @Override
    public Client read(ClientId id) {
        Objects.requireNonNull(id, "L'identifiant client est obligatoire");
        return persistenceProvider.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Client introuvable : " + id));
    }

    @Override
    public List<Client> readAll() {
        return persistenceProvider.findAll();
    }

    @Override
    public Client update(Client client) {
        Objects.requireNonNull(client, "Le client à modifier est obligatoire");
        read(client.getId());
        validator.validerUnicite(
                client,
                persistenceProvider.findByIdentity(client.getNom(), client.getPrenom(), client.getDateNaissance()),
                persistenceProvider.findByNumPermis(client.getNumPermis()));
        return persistenceProvider.save(client);
    }

    @Override
    public void delete(ClientId id) {
        read(id);
        boolean contratActif = contratPersistenceProvider.findAll().stream()
                .filter(contrat -> contrat.getClientId().equals(id))
                .anyMatch(contrat -> STATUTS_CONTRAT_ACTIFS.contains(contrat.getStatutContrat()));
        if (contratActif) {
            throw new ClientAvecContratsActifsException(
                    "Impossible de supprimer un client associé à un contrat actif");
        }
        persistenceProvider.deleteById(id);
    }
}
