package br.com.rfsoft.camelocare.workshop.service;

import br.com.rfsoft.camelocare.workshop.entity.Workshop;
import br.com.rfsoft.camelocare.workshop.entity.WorkshopService;
import br.com.rfsoft.camelocare.workshop.enums.ServiceType;
import br.com.rfsoft.camelocare.workshop.exception.BusinessValidationException;
import br.com.rfsoft.camelocare.workshop.exception.DuplicateResourceException;
import br.com.rfsoft.camelocare.workshop.exception.ResourceNotFoundException;
import br.com.rfsoft.camelocare.workshop.repository.WorkshopRepository;
import br.com.rfsoft.camelocare.workshop.repository.WorkshopServiceRepository;
import br.com.rfsoft.camelocare.workshop.service.command.WorkshopCommand;
import br.com.rfsoft.camelocare.workshop.service.command.WorkshopServiceCommand;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
public class WorkshopManagementService {

    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+");

    private final WorkshopRepository workshops;
    private final WorkshopServiceRepository services;

    public WorkshopManagementService(WorkshopRepository workshops, WorkshopServiceRepository services) {
        this.workshops = workshops;
        this.services = services;
    }

    @Transactional
    public Workshop create(WorkshopCommand command) {
        WorkshopCommand data = normalize(command);
        List<WorkshopServiceCommand> offered = validateServices(data.services());
        Workshop workshop = new Workshop();
        checkUniqueness(workshop, data);
        applyData(workshop, data);

        Workshop saved = workshops.save(workshop);
        applyServices(saved, List.of(), offered);
        return saved;
    }

    public Workshop findById(Long id) {
        return workshops.findById(id).orElseThrow(WorkshopManagementService::notFound);
    }

    public List<Workshop> findAll() {
        return workshops.findAll();
    }

    @Transactional
    public Workshop update(Long id, WorkshopCommand command) {
        Workshop workshop = workshops.findOneById(id).orElseThrow(WorkshopManagementService::notFound);
        WorkshopCommand data = normalize(command);
        List<WorkshopServiceCommand> offered = validateServices(data.services());
        checkUniqueness(workshop, data);
        applyData(workshop, data);
        applyServices(workshop, services.findByWorkshopId(id), offered);
        return workshop;
    }

    @Transactional
    public Workshop updateRegistration(Long id, WorkshopCommand command) {
        Workshop workshop = workshops.findOneById(id).orElseThrow(WorkshopManagementService::notFound);
        WorkshopCommand data = normalize(command);
        checkUniqueness(workshop, data);
        applyData(workshop, data);
        return loadResponseCollections(workshop);
    }

    public List<WorkshopService> findServicesByWorkshopId(Long workshopId) {
        if (!workshops.existsById(workshopId)) {
            throw notFound();
        }
        return services.findByWorkshopId(workshopId);
    }

    @Transactional
    public List<WorkshopService> replaceServices(Long workshopId, List<WorkshopServiceCommand> commands) {
        Workshop workshop = workshops.findOneById(workshopId).orElseThrow(WorkshopManagementService::notFound);
        List<WorkshopServiceCommand> validated = validateServices(commands);
        return applyServices(workshop, services.findByWorkshopId(workshopId), validated);
    }

    @Transactional
    public Workshop activate(Long workshopId) {
        Workshop workshop = workshops.findOneById(workshopId).orElseThrow(WorkshopManagementService::notFound);
        workshop.setActive(true);
        return loadResponseCollections(workshop);
    }

    @Transactional
    public Workshop deactivate(Long workshopId) {
        Workshop workshop = workshops.findOneById(workshopId).orElseThrow(WorkshopManagementService::notFound);
        workshop.setActive(false);
        return loadResponseCollections(workshop);
    }

    private Workshop loadResponseCollections(Workshop workshop) {
        // Initialize both lazy collections inside the transaction for HTTP mapping.
        workshop.getWorkingDays().size();
        workshop.getServices().size();
        return workshop;
    }

    private List<WorkshopService> applyServices(Workshop workshop, List<WorkshopService> existing,
                                                List<WorkshopServiceCommand> commands) {
        var byType = new EnumMap<ServiceType, WorkshopService>(ServiceType.class);
        existing.forEach(service -> byType.put(service.getType(), service));

        List<WorkshopService> result = new ArrayList<>();
        for (WorkshopServiceCommand command : commands) {
            WorkshopService service = byType.remove(command.type());
            if (service == null) {
                service = services.save(new WorkshopService(workshop, command.type(), command.revisionIntervalDays(), true));
            } else {
                service.setRevisionIntervalDays(command.revisionIntervalDays());
                service.setActive(true);
            }
            result.add(service);
        }

        if (!byType.isEmpty()) {
            byType.values().forEach(workshop::removeService);
            services.deleteAll(byType.values());
        }
        return result;
    }

    private void checkUniqueness(Workshop workshop, WorkshopCommand data) {
        if (!data.cnpj().equals(workshop.getCnpj()) && workshops.existsByCnpj(data.cnpj())) {
            throw new DuplicateResourceException("CNPJ já cadastrado.");
        }
        if (!data.email().equals(workshop.getEmail()) && workshops.existsByEmail(data.email())) {
            throw new DuplicateResourceException("E-mail já cadastrado.");
        }
    }

    private void applyData(Workshop workshop, WorkshopCommand data) {
        workshop.setName(data.name());
        workshop.setCnpj(data.cnpj());
        workshop.setEmail(data.email());
        workshop.setPhone(data.phone());
        workshop.setZipCode(data.zipCode());
        workshop.setStreet(data.street());
        workshop.setNumber(data.number());
        workshop.setNeighborhood(data.neighborhood());
        workshop.setCity(data.city());
        workshop.setState(data.state());
        workshop.setDailyCapacity(data.dailyCapacity());
        workshop.getWorkingDays().clear();
        workshop.getWorkingDays().addAll(data.workingDays());
    }

    private WorkshopCommand normalize(WorkshopCommand command) {
        if (command == null) {
            throw new BusinessValidationException("Dados da oficina são obrigatórios.");
        }
        String name = required(command.name(), "Nome");
        String cnpj = CnpjValidator.normalize(command.cnpj());
        String email = required(command.email(), "E-mail").toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(email).matches()) {
            throw new BusinessValidationException("E-mail inválido.");
        }
        String zip = required(command.zipCode(), "CEP").replace("-", "");
        if (!zip.matches("[0-9]{8}")) {
            throw new BusinessValidationException("CEP inválido.");
        }
        String state = required(command.state(), "UF");
        if (!state.matches("[A-Za-z]{2}")) {
            throw new BusinessValidationException("UF deve conter duas letras.");
        }
        if (command.dailyCapacity() == null || command.dailyCapacity() <= 0) {
            throw new BusinessValidationException("Capacidade diária deve ser positiva.");
        }
        if (command.workingDays() == null || command.workingDays().isEmpty()
                || command.workingDays().stream().anyMatch(Objects::isNull)) {
            throw new BusinessValidationException("Informe pelo menos um dia de funcionamento válido.");
        }

        return new WorkshopCommand(name, cnpj, email, command.phone() == null ? null : command.phone().strip(),
                zip, required(command.street(), "Logradouro"), required(command.number(), "Número"),
                required(command.neighborhood(), "Bairro"), required(command.city(), "Cidade"),
                state.toUpperCase(Locale.ROOT), command.dailyCapacity(), Set.copyOf(command.workingDays()),
                command.services());
    }

    private List<WorkshopServiceCommand> validateServices(List<WorkshopServiceCommand> commands) {
        if (commands == null || commands.isEmpty()) {
            throw new BusinessValidationException("Informe pelo menos uma categoria de serviço.");
        }
        var byType = new EnumMap<ServiceType, WorkshopServiceCommand>(ServiceType.class);
        for (WorkshopServiceCommand command : commands) {
            if (command == null || command.type() == null) {
                throw new BusinessValidationException("Tipo de serviço é obrigatório.");
            }
            Integer interval = command.revisionIntervalDays();
            switch (command.type()) {
                case REVISION -> {
                    if (interval == null || interval <= 0) {
                        throw new BusinessValidationException("Revisão exige intervalo positivo.");
                    }
                }
                case REPAIR -> {
                    if (interval != null) {
                        throw new BusinessValidationException("Reparo não aceita intervalo de revisão.");
                    }
                }
            }
            if (byType.put(command.type(), command) != null) {
                throw new BusinessValidationException("Categoria de serviço duplicada.");
            }
        }
        return List.copyOf(commands);
    }

    private String required(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new BusinessValidationException(field + " é obrigatório.");
        }
        return value.strip();
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Oficina não encontrada.");
    }
}
