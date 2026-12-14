package com.architecture.rest.vehicule;

import com.architecture.model.Immatriculation;
import com.architecture.model.Vehicule;
import com.architecture.port.in.VehiculeUseCase;
import com.architecture.rest.vehicule.dto.VehiculeRequest;
import com.architecture.rest.vehicule.dto.VehiculeResponse;
import com.architecture.rest.vehicule.dto.VehiculeUpdateRequest;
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

import static com.architecture.rest.common.OpenApiConfiguration.CONFLICT;
import static com.architecture.rest.common.OpenApiConfiguration.NOT_FOUND;
import static com.architecture.rest.common.OpenApiConfiguration.UNPROCESSABLE;

/**
 * Adapter in REST : expose les cas d'utilisation {@link VehiculeUseCase} sur {@value #BASE_PATH}.
 * Un véhicule est identifié par son immatriculation (format SIV, ex. AB-123-CD).
 * Les changements d'état passent par des sous-ressources d'action (POST), pas par le PUT.
 */
@RestController
@Tag(name = "Véhicules")
@RequestMapping(VehiculeController.BASE_PATH)
public class VehiculeController {

    static final String BASE_PATH = "/api/v1/vehicules";

    private final VehiculeUseCase vehiculeUseCase;

    public VehiculeController(VehiculeUseCase vehiculeUseCase) {
        this.vehiculeUseCase = vehiculeUseCase;
    }

    @Operation(summary = "Lister les véhicules")
    @GetMapping
    public List<VehiculeResponse> getAll() {
        return vehiculeUseCase.readAll().stream()
                .map(VehiculeRestMapper::toResponse)
                .toList();
    }

    @Operation(summary = "Consulter un véhicule")
    @ApiResponse(responseCode = "200", description = "Ressource trouvée", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", ref = NOT_FOUND)
    @GetMapping("/{immatriculation}")
    public VehiculeResponse getOne(@PathVariable String immatriculation) {
        return VehiculeRestMapper.toResponse(vehiculeUseCase.read(new Immatriculation(immatriculation)));
    }

    @Operation(summary = "Ajouter un véhicule au parc",
            description = "Le véhicule est créé DISPONIBLE. L'immatriculation (format SIV AB-123-CD) est unique ; la date d'acquisition ne peut pas être dans le futur.")
    @ApiResponse(responseCode = "201", description = "Véhicule créé ; son URI est dans l'en-tête Location",
            content = @Content(schema = @Schema(implementation = VehiculeResponse.class)))
    @ApiResponse(responseCode = "409", ref = CONFLICT)
    @PostMapping
    public ResponseEntity<VehiculeResponse> create(@Valid @RequestBody VehiculeRequest request) {
        Vehicule created = vehiculeUseCase.create(VehiculeRestMapper.toNewDomain(request));
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{immatriculation}")
                .buildAndExpand(created.getImmatriculation().valeur())
                .toUri();
        return ResponseEntity.created(location).body(VehiculeRestMapper.toResponse(created));
    }

    @Operation(summary = "Modifier les caractéristiques d'un véhicule",
            description = "L'immatriculation et le statut ne sont pas modifiables par cette opération.")
    @ApiResponse(responseCode = "200", description = "Ressource modifiée", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", ref = NOT_FOUND)
    @PutMapping("/{immatriculation}")
    public VehiculeResponse update(@PathVariable String immatriculation,
                                   @Valid @RequestBody VehiculeUpdateRequest request) {
        Vehicule updated = vehiculeUseCase.update(
                VehiculeRestMapper.toDomain(new Immatriculation(immatriculation), request));
        return VehiculeRestMapper.toResponse(updated);
    }

    @Operation(summary = "Supprimer un véhicule",
            description = "Refusé si le véhicule est en location ou lié à un contrat actif.")
    @ApiResponse(responseCode = "204", description = "Supprimé")
    @ApiResponse(responseCode = "404", ref = NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = CONFLICT)
    @ApiResponse(responseCode = "422", ref = UNPROCESSABLE)
    @DeleteMapping("/{immatriculation}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String immatriculation) {
        vehiculeUseCase.delete(new Immatriculation(immatriculation));
    }

    /**
     * Déclare le véhicule en panne : le domaine publie un VehiculeEnPanneEvent, dont la réaction
     * (adapter listener) annule ses contrats EN_ATTENTE avant la réponse.
     * Idempotent : un véhicule déjà EN_PANNE est renvoyé tel quel.
     */
    @Operation(summary = "Déclarer un véhicule en panne",
            description = "Le véhicule passe EN_PANNE et ses contrats EN_ATTENTE sont annulés. Un contrat EN_COURS est conservé. Idempotent : un véhicule déjà EN_PANNE est renvoyé tel quel.")
    @ApiResponse(responseCode = "200", description = "Véhicule EN_PANNE", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", ref = NOT_FOUND)
    @PostMapping("/{immatriculation}/panne")
    public VehiculeResponse declareDamaged(@PathVariable String immatriculation) {
        return VehiculeRestMapper.toResponse(vehiculeUseCase.declareDamaged(new Immatriculation(immatriculation)));
    }

    /** Remet le véhicule en état : il redevient DISPONIBLE. */
    @Operation(summary = "Déclarer un véhicule réparé",
            description = "Le véhicule redevient DISPONIBLE, ou EN_LOCATION si un contrat EN_COURS ou EN_RETARD est en cours sur lui.")
    @ApiResponse(responseCode = "200", description = "Véhicule remis en état", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", ref = NOT_FOUND)
    @ApiResponse(responseCode = "422", ref = UNPROCESSABLE)
    @PostMapping("/{immatriculation}/reparation")
    public VehiculeResponse declareRepaired(@PathVariable String immatriculation) {
        return VehiculeRestMapper.toResponse(vehiculeUseCase.declareRepaired(new Immatriculation(immatriculation)));
    }
}
