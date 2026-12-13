package com.architecture.rest.client;

import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.port.in.ClientUseCase;
import com.architecture.rest.client.dto.ClientRequest;
import com.architecture.rest.client.dto.ClientResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;
import java.util.UUID;

/**
 * Adapter in REST : expose les cas d'utilisation {@link ClientUseCase} sur {@value #BASE_PATH}.
 * Aucune règle métier ici : conversion DTO &lt;-&gt; domaine puis délégation au port in.
 */
@RestController
@RequestMapping(ClientController.BASE_PATH)
public class ClientController {

    static final String BASE_PATH = "/api/v1/clients";

    private final ClientUseCase clientUseCase;

    public ClientController(ClientUseCase clientUseCase) {
        this.clientUseCase = clientUseCase;
    }

    @GetMapping
    public List<ClientResponse> getAll() {
        return clientUseCase.readAll().stream()
                .map(ClientRestMapper::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public ClientResponse getOne(@PathVariable UUID id) {
        return ClientRestMapper.toResponse(clientUseCase.read(new ClientId(id)));
    }

    @PostMapping
    public ResponseEntity<ClientResponse> create(@Valid @RequestBody ClientRequest request) {
        Client created = clientUseCase.create(ClientRestMapper.toNewDomain(request));
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId().valeur())
                .toUri();
        return ResponseEntity.created(location).body(ClientRestMapper.toResponse(created));
    }

    @PutMapping("/{id}")
    public ClientResponse update(@PathVariable UUID id, @Valid @RequestBody ClientRequest request) {
        Client updated = clientUseCase.update(ClientRestMapper.toDomain(new ClientId(id), request));
        return ClientRestMapper.toResponse(updated);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        clientUseCase.delete(new ClientId(id));
    }
}
