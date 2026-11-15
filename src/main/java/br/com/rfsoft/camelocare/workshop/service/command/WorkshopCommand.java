package br.com.rfsoft.camelocare.workshop.service.command;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;

public record WorkshopCommand(
        String name, String cnpj, String email, String phone, String zipCode,
        String street, String number, String neighborhood, String city, String state,
        Integer dailyCapacity, Set<DayOfWeek> workingDays, List<WorkshopServiceCommand> services) {
}
