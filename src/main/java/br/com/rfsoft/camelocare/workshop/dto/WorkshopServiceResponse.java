package br.com.rfsoft.camelocare.workshop.dto;

import br.com.rfsoft.camelocare.workshop.entity.WorkshopService;
import br.com.rfsoft.camelocare.workshop.enums.ServiceType;

public record WorkshopServiceResponse(Long id, ServiceType type, Integer revisionIntervalDays, Boolean active) {

    public static WorkshopServiceResponse from(WorkshopService service) {
        return new WorkshopServiceResponse(service.getId(), service.getType(),
                service.getRevisionIntervalDays(), service.getActive());
    }
}
