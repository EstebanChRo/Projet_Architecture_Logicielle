package com.architecture.rest.contrat;

import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.port.in.ContractUseCase;
import com.architecture.rest.contrat.dto.ContratRequest;
import com.architecture.rest.contrat.dto.ContratResponse;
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
import static com.architecture.rest.common.OpenApiConfiguration.UNPROCESSABLE;

/**
 * Adapter in REST : expose les cas d'utilisation {@link ContractUseCase} sur {@value #BASE_PATH}.
 * Le cycle de vie (démarrage, clôture, annulation) passe par des sous-ressources d'action (POST).
 * Les traitements temporels (retards) relèvent du scheduler et ne sont pas exposés ici.
 */
@RestController
@Tag(name = "Contrats")
@RequestMapping(ContratController.BASE_PATH)
public class ContratController {

    static final String BASE_PATH = "/api/v1/contrats";

    private final ContractUseCase contractUseCase;

    public ContratController(ContractUseCase contractUseCase) {
        this.contractUseCase = contractUseCase;
    }

    @Operation(summary = "Lister les contrats")
    @GetMapping
    public List<ContratResponse> getAll() {
        return contractUseCase.readAll().stream()
                .map(ContratRestMapper::toResponse)
                .toList();
    }

    @Operation(summary = "Consulter un contrat")
    @ApiResponse(responseCode = "200", description = "Ressource trouvée", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", ref = NOT_FOUND)
    @GetMapping("/{id}")
    public ContratResponse getOne(@PathVariable UUID id) {
        return ContratRestMapper.toResponse(contractUseCase.read(new ContractId(id)));
    }

    @Operation(summary = "Réserver un véhicule (créer un contrat)",
            description = "Le contrat est créé EN_ATTENTE. La date de début ne peut pas être passée. Refusé si le véhicule est en panne ou déjà réservé sur une période qui chevauche.")
    @ApiResponse(responseCode = "201", description = "Contrat créé ; son URI est dans l'en-tête Location",
            content = @Content(schema = @Schema(implementation = ContratResponse.class)))
    @ApiResponse(responseCode = "404", ref = NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = CONFLICT)
    @ApiResponse(responseCode = "422", ref = UNPROCESSABLE)
    @PostMapping
    public ResponseEntity<ContratResponse> create(@Valid @RequestBody ContratRequest request) {
        Contrat created = contractUseCase.create(ContratRestMapper.toNewDomain(request));
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId().valeur())
                .toUri();
        return ResponseEntity.created(location).body(ContratRestMapper.toResponse(created));
    }

    @Operation(summary = "Modifier un contrat",
            description = "Seul un contrat EN_ATTENTE est modifiable ; mêmes règles qu'à la création.")
    @ApiResponse(responseCode = "200", description = "Ressource modifiée", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", ref = NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = CONFLICT)
    @ApiResponse(responseCode = "422", ref = UNPROCESSABLE)
    @PutMapping("/{id}")
    public ContratResponse update(@PathVariable UUID id, @Valid @RequestBody ContratRequest request) {
        Contrat updated = contractUseCase.update(ContratRestMapper.toDomain(new ContractId(id), request));
        return ContratRestMapper.toResponse(updated);
    }

    @Operation(summary = "Supprimer un contrat",
            description = "Refusé pour un contrat EN_COURS ou EN_RETARD (véhicule non restitué).")
    @ApiResponse(responseCode = "204", description = "Supprimé")
    @ApiResponse(responseCode = "404", ref = NOT_FOUND)
    @ApiResponse(responseCode = "422", ref = UNPROCESSABLE)
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        contractUseCase.delete(new ContractId(id));
    }

    /** Démarre la location (remise du véhicule) : EN_ATTENTE -&gt; EN_COURS. */
    @Operation(summary = "Démarrer la location (remise du véhicule)",
            description = "EN_ATTENTE → EN_COURS, le véhicule passe EN_LOCATION. Possible uniquement entre la date de début et la date de fin incluses, si le véhicule n'est ni en panne ni déjà loué.")
    @ApiResponse(responseCode = "200", description = "Contrat EN_COURS", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", ref = NOT_FOUND)
    @ApiResponse(responseCode = "422", ref = UNPROCESSABLE)
    @PostMapping("/{id}/demarrage")
    public ContratResponse start(@PathVariable UUID id) {
        return ContratRestMapper.toResponse(contractUseCase.start(new ContractId(id)));
    }

    /** Clôture la location (restitution du véhicule) : EN_COURS / EN_RETARD -&gt; TERMINE. */
    @Operation(summary = "Clôturer la location (restitution du véhicule)",
            description = "EN_COURS ou EN_RETARD → TERMINE ; le véhicule redevient DISPONIBLE (il reste EN_PANNE s'il est tombé en panne pendant la location).")
    @ApiResponse(responseCode = "200", description = "Contrat TERMINE", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", ref = NOT_FOUND)
    @ApiResponse(responseCode = "422", ref = UNPROCESSABLE)
    @PostMapping("/{id}/cloture")
    public ContratResponse finish(@PathVariable UUID id) {
        return ContratRestMapper.toResponse(contractUseCase.finish(new ContractId(id)));
    }

    /** Annule une réservation : EN_ATTENTE -&gt; ANNULE. */
    @Operation(summary = "Annuler une réservation",
            description = "EN_ATTENTE → ANNULE. Un contrat EN_COURS, EN_RETARD ou TERMINE ne peut pas être annulé.")
    @ApiResponse(responseCode = "200", description = "Contrat ANNULE", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", ref = NOT_FOUND)
    @ApiResponse(responseCode = "422", ref = UNPROCESSABLE)
    @PostMapping("/{id}/annulation")
    public ContratResponse cancel(@PathVariable UUID id) {
        return ContratRestMapper.toResponse(contractUseCase.cancel(new ContractId(id)));
    }
}
