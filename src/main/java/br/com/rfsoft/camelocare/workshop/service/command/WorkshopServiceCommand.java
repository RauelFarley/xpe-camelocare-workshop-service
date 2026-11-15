package br.com.rfsoft.camelocare.workshop.service.command;

import br.com.rfsoft.camelocare.workshop.enums.ServiceType;

public record WorkshopServiceCommand(ServiceType type, Integer revisionIntervalDays) {
}
