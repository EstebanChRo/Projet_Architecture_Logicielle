package com.architecture.adapter.mongo.mapper;

import com.architecture.adapter.mongo.entities.ClientEntity;
import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.model.NumPermis;

import java.time.LocalDate;
import java.util.Objects;

public final class ClientEntityMapper {
    private ClientEntityMapper() {
    }

    public static ClientEntity toDocument(Client client) {
        Objects.requireNonNull(client, "Le client est obligatoire");
        return new ClientEntity(
                client.getId().toString(),
                client.getPrenom(),
                client.getNom(),
                client.getDateNaissance().toString(),
                client.getNumPermis().toString(),
                client.getAdresse());
    }

    public static Client toDomain(ClientEntity entity) {
        Objects.requireNonNull(entity, "Le entity client est obligatoire");
        return new Client(
                ClientId.fromString(entity.getId()),
                entity.getPrenom(),
                entity.getNom(),
                LocalDate.parse(entity.getDateNaissance()),
                new NumPermis(entity.getNumPermis()),
                entity.getAdresse());
    }
}
