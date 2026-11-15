package br.com.rfsoft.camelocare.workshop.dto;

import br.com.rfsoft.camelocare.workshop.entity.Workshop;
import br.com.rfsoft.camelocare.workshop.entity.WorkshopService;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public record WorkshopResponse(
        Long id, String name, String cnpj, String email, String phone, String zipCode,
        String street, String number, String neighborhood, String city, String state,
        Integer dailyCapacity, Set<DayOfWeek> workingDays, List<WorkshopServiceResponse> services,
        Boolean active, LocalDateTime createdAt, LocalDateTime updatedAt) {

    public static WorkshopResponse from(Workshop workshop) {
        List<WorkshopServiceResponse> offered = workshop.getServices().stream()
                .sorted(Comparator.comparing(WorkshopService::getType))
                .map(WorkshopServiceResponse::from)
                .toList();
        return new WorkshopResponse(workshop.getId(), workshop.getName(), workshop.getCnpj(), workshop.getEmail(),
                workshop.getPhone(), workshop.getZipCode(), workshop.getStreet(), workshop.getNumber(),
                workshop.getNeighborhood(), workshop.getCity(), workshop.getState(), workshop.getDailyCapacity(),
                Set.copyOf(workshop.getWorkingDays()), offered, workshop.getActive(),
                workshop.getCreatedAt(), workshop.getUpdatedAt());
    }
}
