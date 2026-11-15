package br.com.rfsoft.camelocare.workshop.dto;

import br.com.rfsoft.camelocare.workshop.service.command.WorkshopCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;

public record WorkshopUpdateRequest(
        @NotBlank String name,
        @NotBlank String cnpj,
        @NotBlank String email,
        String phone,
        @NotBlank String zipCode,
        @NotBlank String street,
        @NotBlank String number,
        @NotBlank String neighborhood,
        @NotBlank String city,
        @NotBlank String state,
        @NotNull @Positive Integer dailyCapacity,
        @NotEmpty Set<@NotNull DayOfWeek> workingDays) {

    public WorkshopCommand toCommand() {
        return new WorkshopCommand(name, cnpj, email, phone, zipCode, street, number, neighborhood, city,
                state, dailyCapacity, workingDays, List.of());
    }
}
