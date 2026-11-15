package br.com.rfsoft.camelocare.workshop.dto;

import br.com.rfsoft.camelocare.workshop.enums.ServiceType;
import br.com.rfsoft.camelocare.workshop.service.command.WorkshopServiceCommand;
import jakarta.validation.constraints.NotNull;

public record WorkshopServiceRequest(@NotNull ServiceType type, Integer revisionIntervalDays) {

    public WorkshopServiceCommand toCommand() {
        return new WorkshopServiceCommand(type, revisionIntervalDays);
    }
}
