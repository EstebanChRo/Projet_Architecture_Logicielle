package com.architecture.rest.contrat;

import com.architecture.model.ContractId;
import com.architecture.model.Contrat;
import com.architecture.port.in.ContractUseCase;
import com.architecture.rest.contrat.dto.ContratRequest;
import com.architecture.rest.contrat.dto.ContratResponse;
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
 * Adapter in REST : expose les cas d'utilisation {@link ContractUseCase} sur {@value #BASE_PATH}.
 * Le cycle de vie (démarrage, clôture, annulation) passe par des sous-ressources d'action (POST).
 * Les traitements temporels (retards) relèvent du scheduler et ne sont pas exposés ici.
 */
@RestController
@RequestMapping(ContratController.BASE_PATH)
public class ContratController {

    static final String BASE_PATH = "/api/v1/contrats";

    private final ContractUseCase contractUseCase;

    public ContratController(ContractUseCase contractUseCase) {
        this.contractUseCase = contractUseCase;
    }

    @GetMapping
    public List<ContratResponse> getAll() {
        return contractUseCase.readAll().stream()
                .map(ContratRestMapper::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public ContratResponse getOne(@PathVariable UUID id) {
        return ContratRestMapper.toResponse(contractUseCase.read(new ContractId(id)));
    }

    @PostMapping
    public ResponseEntity<ContratResponse> create(@Valid @RequestBody ContratRequest request) {
        Contrat created = contractUseCase.create(ContratRestMapper.toNewDomain(request));
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getId().valeur())
                .toUri();
        return ResponseEntity.created(location).body(ContratRestMapper.toResponse(created));
    }

    @PutMapping("/{id}")
    public ContratResponse update(@PathVariable UUID id, @Valid @RequestBody ContratRequest request) {
        Contrat existant = contractUseCase.read(new ContractId(id));
        Contrat updated = contractUseCase.update(ContratRestMapper.toUpdatedDomain(existant, request));
        return ContratRestMapper.toResponse(updated);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        contractUseCase.delete(new ContractId(id));
    }

    /** Démarre la location (remise du véhicule) : EN_ATTENTE -&gt; EN_COURS. */
    @PostMapping("/{id}/demarrage")
    public ContratResponse start(@PathVariable UUID id) {
        return ContratRestMapper.toResponse(contractUseCase.start(new ContractId(id)));
    }

    /** Clôture la location (restitution du véhicule) : EN_COURS / EN_RETARD -&gt; TERMINE. */
    @PostMapping("/{id}/cloture")
    public ContratResponse finish(@PathVariable UUID id) {
        return ContratRestMapper.toResponse(contractUseCase.finish(new ContractId(id)));
    }

    /** Annule une réservation : EN_ATTENTE -&gt; ANNULE. */
    @PostMapping("/{id}/annulation")
    public ContratResponse cancel(@PathVariable UUID id) {
        return ContratRestMapper.toResponse(contractUseCase.cancel(new ContractId(id)));
    }
}
