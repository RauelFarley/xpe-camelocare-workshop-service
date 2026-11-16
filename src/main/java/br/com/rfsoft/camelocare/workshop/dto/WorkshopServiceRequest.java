package br.com.rfsoft.camelocare.workshop.dto;

import br.com.rfsoft.camelocare.workshop.enums.ServiceType;
import br.com.rfsoft.camelocare.workshop.service.command.WorkshopServiceCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record WorkshopServiceRequest(@NotNull ServiceType type, @Schema(description = "Positivo para REVISION, nulo ou omitido para REPAIR") Integer revisionIntervalDays) {

    public WorkshopServiceCommand toCommand() {
        return new WorkshopServiceCommand(type, revisionIntervalDays);
    }
}
