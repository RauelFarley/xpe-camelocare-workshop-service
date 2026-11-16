package br.com.rfsoft.camelocare.workshop.controller;

import br.com.rfsoft.camelocare.workshop.dto.WorkshopRequest;
import br.com.rfsoft.camelocare.workshop.dto.WorkshopResponse;
import br.com.rfsoft.camelocare.workshop.dto.WorkshopServiceRequest;
import br.com.rfsoft.camelocare.workshop.dto.WorkshopServiceResponse;
import br.com.rfsoft.camelocare.workshop.dto.WorkshopUpdateRequest;
import br.com.rfsoft.camelocare.workshop.service.WorkshopManagementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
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

    @Operation(tags = "Workshops", summary = "Cadastrar oficina",
            description = "Exige categorias iniciais e inicia ativa.",
            responses = {
                    @ApiResponse(responseCode = "201", description = "Recurso criado", useReturnTypeSchema = true,
                            headers = @Header(name = "Location", description = "URI do recurso criado",
                                    schema = @Schema(type = "string", format = "uri-reference"))),
                    @ApiResponse(responseCode = "400", description = "Entrada ou regra de negócio inválida",
                            content = @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class))),
                    @ApiResponse(responseCode = "409", description = "Conflito de unicidade",
                            content = @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class)))
            })
    @PostMapping
    public ResponseEntity<WorkshopResponse> create(@Valid @RequestBody WorkshopRequest request) {
        WorkshopResponse response = WorkshopResponse.from(service.create(request.toCommand()));
        return ResponseEntity.created(URI.create(PATH + "/" + response.id())).body(response);
    }

    @Operation(tags = "Workshops", summary = "Listar oficinas",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true)
            })
    @GetMapping
    public List<WorkshopResponse> findAll() {
        return service.findAll().stream().map(WorkshopResponse::from).toList();
    }

    @Operation(tags = "Workshops", summary = "Consultar oficina",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true),
                    @ApiResponse(responseCode = "400", description = "Entrada ou regra de negócio inválida",
                            content = @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class))),
                    @ApiResponse(responseCode = "404", description = "Recurso inexistente",
                            content = @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class)))
            })
    @GetMapping("/{id}")
    public WorkshopResponse findById(@PathVariable Long id) {
        return WorkshopResponse.from(service.findById(id));
    }

    @Operation(tags = "Workshops", summary = "Atualizar cadastro sem alterar categorias",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true),
                    @ApiResponse(responseCode = "400", description = "Entrada ou regra de negócio inválida",
                            content = @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class))),
                    @ApiResponse(responseCode = "404", description = "Recurso inexistente",
                            content = @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class))),
                    @ApiResponse(responseCode = "409", description = "Conflito de unicidade",
                            content = @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class)))
            })
    @PutMapping("/{id}")
    public WorkshopResponse update(@PathVariable Long id, @Valid @RequestBody WorkshopUpdateRequest request) {
        return WorkshopResponse.from(service.updateRegistration(id, request.toCommand()));
    }

    @Operation(tags = "Workshop Services", summary = "Listar categorias",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true),
                    @ApiResponse(responseCode = "400", description = "Entrada ou regra de negócio inválida",
                            content = @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class))),
                    @ApiResponse(responseCode = "404", description = "Recurso inexistente",
                            content = @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class)))
            })
    @GetMapping("/{id}/services")
    public List<WorkshopServiceResponse> findServices(@PathVariable Long id) {
        return service.findServicesByWorkshopId(id).stream().map(WorkshopServiceResponse::from).toList();
    }

    @Operation(tags = "Workshop Services", summary = "Substituir categorias",
            description = "Recebe um array não vazio, sem tipos duplicados.",
            requestBody = @io.swagger.v3.oas.annotations.parameters.RequestBody(required = true,
                    content = @Content(mediaType = "application/json", array = @ArraySchema(minItems = 1,
                            schema = @Schema(implementation = WorkshopServiceRequest.class)))),
            responses = {
                    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true),
                    @ApiResponse(responseCode = "400", description = "Entrada ou regra de negócio inválida",
                            content = @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class))),
                    @ApiResponse(responseCode = "404", description = "Recurso inexistente",
                            content = @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class)))
            })
    @PutMapping("/{id}/services")
    public List<WorkshopServiceResponse> replaceServices(
            @PathVariable Long id, @RequestBody @NotEmpty List<@NotNull @Valid WorkshopServiceRequest> services) {
        var commands = services.stream().map(WorkshopServiceRequest::toCommand).toList();
        return service.replaceServices(id, commands).stream().map(WorkshopServiceResponse::from).toList();
    }

    @Operation(tags = "Workshops", summary = "Ativar oficina",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true),
                    @ApiResponse(responseCode = "400", description = "Entrada ou regra de negócio inválida",
                            content = @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class))),
                    @ApiResponse(responseCode = "404", description = "Recurso inexistente",
                            content = @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class)))
            })
    @PatchMapping("/{id}/activate")
    public WorkshopResponse activate(@PathVariable Long id) {
        return WorkshopResponse.from(service.activate(id));
    }

    @Operation(tags = "Workshops", summary = "Desativar oficina",
            responses = {
                    @ApiResponse(responseCode = "200", description = "Operação concluída", useReturnTypeSchema = true),
                    @ApiResponse(responseCode = "400", description = "Entrada ou regra de negócio inválida",
                            content = @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class))),
                    @ApiResponse(responseCode = "404", description = "Recurso inexistente",
                            content = @Content(mediaType = "application/problem+json",
                                    schema = @Schema(implementation = ProblemDetail.class)))
            })
    @PatchMapping("/{id}/deactivate")
    public WorkshopResponse deactivate(@PathVariable Long id) {
        return WorkshopResponse.from(service.deactivate(id));
    }
}
