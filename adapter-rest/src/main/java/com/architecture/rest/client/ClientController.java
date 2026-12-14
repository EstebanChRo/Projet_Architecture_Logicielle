package com.architecture.rest.client;

import com.architecture.model.Client;
import com.architecture.model.ClientId;
import com.architecture.port.in.ClientUseCase;
import com.architecture.rest.client.dto.ClientRequest;
import com.architecture.rest.client.dto.ClientResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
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

import static com.architecture.rest.common.OpenApiConfiguration.CONFLICT;
import static com.architecture.rest.common.OpenApiConfiguration.NOT_FOUND;

/**
 * Adapter in REST : expose les cas d'utilisation {@link ClientUseCase} sur {@value #BASE_PATH}.
 * Aucune règle métier ici : conversion DTO &lt;-&gt; domaine puis délégation au port in.
 */
@RestController
@Tag(name = "Clients")
@RequestMapping(ClientController.BASE_PATH)
public class ClientController {

    static final String BASE_PATH = "/api/v1/clients";

    private final ClientUseCase clientUseCase;

    public ClientController(ClientUseCase clientUseCase) {
        this.clientUseCase = clientUseCase;
    }

    @Operation(summary = "Lister les clients")
    @GetMapping
    public List<ClientResponse> getAll() {
        return clientUseCase.readAll().stream()
                .map(ClientRestMapper::toResponse)
                .toList();
    }

    @Operation(summary = "Consulter un client")
    @ApiResponse(responseCode = "200", description = "Ressource trouvée", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", ref = NOT_FOUND)
    @GetMapping("/{id}")
    public ClientResponse getOne(@PathVariable UUID id) {
        return ClientRestMapper.toResponse(clientUseCase.read(new ClientId(id)));
    }

    @Operation(summary = "Créer un client",
            description = "Un client est unique par (nom, prénom, date de naissance) et par numéro de permis. La date de naissance ne peut pas être dans le futur.")
    @ApiResponse(responseCode = "201", description = "Client créé ; son URI est dans l'en-tête Location",
            content = @Content(schema = @Schema(implementation = ClientResponse.class)))
    @ApiResponse(responseCode = "409", ref = CONFLICT)
    @PostMapping
    public ResponseEntity<ClientResponse> create(@Valid @RequestBody ClientRequest request) {
        Client created = clientUseCase.create(ClientRestMapper.toNewDomain(request));
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId().valeur())
                .toUri();
        return ResponseEntity.created(location).body(ClientRestMapper.toResponse(created));
    }

    @Operation(summary = "Modifier un client",
            description = "Mêmes règles d'unicité qu'à la création.")
    @ApiResponse(responseCode = "200", description = "Ressource modifiée", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", ref = NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = CONFLICT)
    @PutMapping("/{id}")
    public ClientResponse update(@PathVariable UUID id, @Valid @RequestBody ClientRequest request) {
        Client updated = clientUseCase.update(ClientRestMapper.toDomain(new ClientId(id), request));
        return ClientRestMapper.toResponse(updated);
    }

    @Operation(summary = "Supprimer un client",
            description = "Refusé si le client a un contrat actif (EN_ATTENTE, EN_COURS ou EN_RETARD).")
    @ApiResponse(responseCode = "204", description = "Supprimé")
    @ApiResponse(responseCode = "404", ref = NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = CONFLICT)
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        clientUseCase.delete(new ClientId(id));
    }
}
