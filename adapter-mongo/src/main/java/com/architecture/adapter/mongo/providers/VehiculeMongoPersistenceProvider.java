package com.architecture.adapter.mongo.providers;

import com.architecture.adapter.mongo.entities.VehiculeEntity;
import com.architecture.adapter.mongo.mapper.VehiculeEntityMapper;
import com.architecture.adapter.mongo.repositories.VehiculeMongoRepository;
import com.architecture.exception.RessourceIntrouvableException;
import com.architecture.exception.VehiculeDejaExistantException;
import com.architecture.model.Immatriculation;
import com.architecture.model.Vehicule;
import com.architecture.port.out.VehiculePersistenceProvider;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoOperations;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Adapter out MongoDB du port {@link VehiculePersistenceProvider}.
 * <p>
 * Pattern Adapter (GoF) : le domaine attend l'interface {@link VehiculePersistenceProvider} (la cible),
 * que Spring Data n'offre pas telle quelle. Cette classe l'implémente et délègue à
 * {@link VehiculeMongoRepository} et à {@link MongoOperations} (l'adapté), en traduisant les objets
 * ({@code Vehicule} / {@code VehiculeEntity}), les identifiants ({@code Immatriculation} / {@code String})
 * et les erreurs ({@code DuplicateKeyException} devient {@code VehiculeDejaExistantException}).
 * Changer de base de données revient à écrire un autre adapter, sans toucher au domaine.
 */
@Repository
public class VehiculeMongoPersistenceProvider implements VehiculePersistenceProvider {
    /**
     * Champ technique du document véhicule, absent de l'entité : il n'existe que pour être écrit par
     * {@link #verrouillerPourReservation(Immatriculation)}. Une sauvegarde complète du véhicule le
     * retire, ce qui est sans conséquence : seule compte l'écriture sur le document.
     */
    static final String CHAMP_VERROU_RESERVATION = "verrouReservation";

    private final VehiculeMongoRepository repository;
    private final MongoOperations mongoOperations;

    public VehiculeMongoPersistenceProvider(VehiculeMongoRepository repository, MongoOperations mongoOperations) {
        this.repository = repository;
        this.mongoOperations = mongoOperations;
    }

    @Override
    public Vehicule create(Vehicule vehicule) {
        try {
            VehiculeEntity created = repository.insert(VehiculeEntityMapper.toDocument(vehicule));
            return VehiculeEntityMapper.toDomain(created);
        } catch (DuplicateKeyException exception) {
            throw new VehiculeDejaExistantException(
                    "Un véhicule avec cette immatriculation existe déjà", exception);
        }
    }

    @Override
    public Vehicule save(Vehicule vehicule) {
        VehiculeEntity saved = repository.save(VehiculeEntityMapper.toDocument(vehicule));
        return VehiculeEntityMapper.toDomain(saved);
    }

    /**
     * Écrit sur le document du véhicule. Dans une transaction MongoDB (voir
     * {@link com.architecture.adapter.mongo.config.MongoTransactionConfiguration}), deux transactions
     * qui écrivent le même document entrent en conflit ({@code WriteConflict}, erreur transitoire) :
     * la seconde est annulée puis rejouée, et voit alors le contrat enregistré par la première.
     */
    @Override
    public void verrouillerPourReservation(Immatriculation immatriculation) {
        Query query = Query.query(Criteria.where("_id").is(immatriculation.toString()));
        long trouves = mongoOperations.updateFirst(
                query, new Update().inc(CHAMP_VERROU_RESERVATION, 1), VehiculeEntity.class)
                .getMatchedCount();
        if (trouves == 0) {
            throw new RessourceIntrouvableException("Véhicule introuvable : " + immatriculation);
        }
    }

    @Override
    public Optional<Vehicule> findByImmatriculation(Immatriculation immatriculation) {
        return repository.findById(immatriculation.toString()).map(VehiculeEntityMapper::toDomain);
    }

    @Override
    public List<Vehicule> findAll() {
        return repository.findAll().stream().map(VehiculeEntityMapper::toDomain).toList();
    }

    @Override
    public void deleteByImmatriculation(Immatriculation immatriculation) {
        repository.deleteById(immatriculation.toString());
    }
}
