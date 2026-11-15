package br.com.rfsoft.camelocare.workshop.controller;

import br.com.rfsoft.camelocare.workshop.dto.WorkshopRequest;
import br.com.rfsoft.camelocare.workshop.dto.WorkshopResponse;
import br.com.rfsoft.camelocare.workshop.dto.WorkshopServiceRequest;
import br.com.rfsoft.camelocare.workshop.dto.WorkshopServiceResponse;
import br.com.rfsoft.camelocare.workshop.dto.WorkshopUpdateRequest;
import br.com.rfsoft.camelocare.workshop.service.WorkshopManagementService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping(WorkshopController.PATH)
public class WorkshopController {

    static final String PATH = "/api/v1/workshops";

    private final WorkshopManagementService service;

    public WorkshopController(WorkshopManagementService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<WorkshopResponse> create(@Valid @RequestBody WorkshopRequest request) {
        WorkshopResponse response = WorkshopResponse.from(service.create(request.toCommand()));
        return ResponseEntity.created(URI.create(PATH + "/" + response.id())).body(response);
    }

    @GetMapping
    public List<WorkshopResponse> findAll() {
        return service.findAll().stream().map(WorkshopResponse::from).toList();
    }

    @GetMapping("/{id}")
    public WorkshopResponse findById(@PathVariable Long id) {
        return WorkshopResponse.from(service.findById(id));
    }

    @PutMapping("/{id}")
    public WorkshopResponse update(@PathVariable Long id, @Valid @RequestBody WorkshopUpdateRequest request) {
        return WorkshopResponse.from(service.updateRegistration(id, request.toCommand()));
    }

    @GetMapping("/{id}/services")
    public List<WorkshopServiceResponse> findServices(@PathVariable Long id) {
        return service.findServicesByWorkshopId(id).stream().map(WorkshopServiceResponse::from).toList();
    }

    @PutMapping("/{id}/services")
    public List<WorkshopServiceResponse> replaceServices(
            @PathVariable Long id, @RequestBody @NotEmpty List<@NotNull @Valid WorkshopServiceRequest> services) {
        var commands = services.stream().map(WorkshopServiceRequest::toCommand).toList();
        return service.replaceServices(id, commands).stream().map(WorkshopServiceResponse::from).toList();
    }

    @PatchMapping("/{id}/activate")
    public WorkshopResponse activate(@PathVariable Long id) {
        return WorkshopResponse.from(service.activate(id));
    }

    @PatchMapping("/{id}/deactivate")
    public WorkshopResponse deactivate(@PathVariable Long id) {
        return WorkshopResponse.from(service.deactivate(id));
    }
}
