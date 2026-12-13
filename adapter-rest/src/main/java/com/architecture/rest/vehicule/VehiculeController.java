package com.architecture.rest.vehicule;

import com.architecture.model.Immatriculation;
import com.architecture.model.Vehicule;
import com.architecture.port.in.VehiculeUseCase;
import com.architecture.rest.vehicule.dto.VehiculeRequest;
import com.architecture.rest.vehicule.dto.VehiculeResponse;
import com.architecture.rest.vehicule.dto.VehiculeUpdateRequest;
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

/**
 * Adapter in REST : expose les cas d'utilisation {@link VehiculeUseCase} sur {@value #BASE_PATH}.
 * Un véhicule est identifié par son immatriculation (format SIV, ex. AB-123-CD).
 * Les changements d'état passent par des sous-ressources d'action (POST), pas par le PUT.
 */
@RestController
@RequestMapping(VehiculeController.BASE_PATH)
public class VehiculeController {

    static final String BASE_PATH = "/api/v1/vehicules";

    private final VehiculeUseCase vehiculeUseCase;

    public VehiculeController(VehiculeUseCase vehiculeUseCase) {
        this.vehiculeUseCase = vehiculeUseCase;
    }

    @GetMapping
    public List<VehiculeResponse> getAll() {
        return vehiculeUseCase.readAll().stream()
                .map(VehiculeRestMapper::toResponse)
                .toList();
    }

    @GetMapping("/{immatriculation}")
    public VehiculeResponse getOne(@PathVariable String immatriculation) {
        return VehiculeRestMapper.toResponse(vehiculeUseCase.read(new Immatriculation(immatriculation)));
    }

    @PostMapping
    public ResponseEntity<VehiculeResponse> create(@Valid @RequestBody VehiculeRequest request) {
        Vehicule created = vehiculeUseCase.create(VehiculeRestMapper.toNewDomain(request));
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{immatriculation}")
                .buildAndExpand(created.getImmatriculation().valeur())
                .toUri();
        return ResponseEntity.created(location).body(VehiculeRestMapper.toResponse(created));
    }

    @PutMapping("/{immatriculation}")
    public VehiculeResponse update(@PathVariable String immatriculation,
                                   @Valid @RequestBody VehiculeUpdateRequest request) {
        Vehicule updated = vehiculeUseCase.update(
                VehiculeRestMapper.toDomain(new Immatriculation(immatriculation), request));
        return VehiculeRestMapper.toResponse(updated);
    }

    @DeleteMapping("/{immatriculation}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String immatriculation) {
        vehiculeUseCase.delete(new Immatriculation(immatriculation));
    }

    /**
     * Déclare le véhicule en panne : le domaine annule ses contrats EN_ATTENTE puis publie un
     * VehiculeEnPanneEvent. Idempotent : un véhicule déjà EN_PANNE est renvoyé tel quel.
     */
    @PostMapping("/{immatriculation}/panne")
    public VehiculeResponse declareDamaged(@PathVariable String immatriculation) {
        return VehiculeRestMapper.toResponse(vehiculeUseCase.declareDamaged(new Immatriculation(immatriculation)));
    }

    /** Remet le véhicule en état : il redevient DISPONIBLE. */
    @PostMapping("/{immatriculation}/reparation")
    public VehiculeResponse declareRepaired(@PathVariable String immatriculation) {
        return VehiculeRestMapper.toResponse(vehiculeUseCase.declareRepaired(new Immatriculation(immatriculation)));
    }
}
