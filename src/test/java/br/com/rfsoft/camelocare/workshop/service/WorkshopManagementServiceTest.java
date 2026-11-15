package br.com.rfsoft.camelocare.workshop.service;

import br.com.rfsoft.camelocare.workshop.enums.ServiceType;
import br.com.rfsoft.camelocare.workshop.service.command.WorkshopCommand;
import br.com.rfsoft.camelocare.workshop.service.command.WorkshopServiceCommand;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;
import br.com.rfsoft.camelocare.workshop.entity.Workshop;
import br.com.rfsoft.camelocare.workshop.entity.WorkshopService;
import br.com.rfsoft.camelocare.workshop.exception.BusinessValidationException;
import br.com.rfsoft.camelocare.workshop.exception.DuplicateResourceException;
import br.com.rfsoft.camelocare.workshop.exception.ResourceNotFoundException;
import br.com.rfsoft.camelocare.workshop.repository.WorkshopRepository;
import br.com.rfsoft.camelocare.workshop.repository.WorkshopServiceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkshopManagementServiceTest {

    private static final WorkshopServiceCommand REPAIR = new WorkshopServiceCommand(ServiceType.REPAIR, null);
    private static final WorkshopServiceCommand REVISION = new WorkshopServiceCommand(ServiceType.REVISION, 90);

    @Mock private WorkshopRepository workshops;
    @Mock private WorkshopServiceRepository categories;
    @InjectMocks private WorkshopManagementService service;

    @Test
    void createsActiveWorkshopWithNormalizedDataAndCategories() {
        when(workshops.save(any())).thenAnswer(call -> call.getArgument(0));
        when(categories.save(any())).thenAnswer(call -> call.getArgument(0));

        Workshop saved = service.create(command(List.of(REPAIR, REVISION)));

        assertThat(saved.getActive()).isTrue();
        assertThat(saved.getName()).isEqualTo("Oficina");
        assertThat(saved.getCnpj()).isEqualTo("04252011000110");
        assertThat(saved.getEmail()).isEqualTo("oficina@example.test");
        assertThat(saved.getPhone()).isEqualTo("1234");
        assertThat(saved.getZipCode()).isEqualTo("01234567");
        assertThat(saved.getState()).isEqualTo("SP");
        assertThat(saved.getWorkingDays()).containsExactlyInAnyOrder(DayOfWeek.MONDAY, DayOfWeek.SATURDAY);
        assertThat(saved.getServices()).extracting(WorkshopService::getType)
                .containsExactlyInAnyOrder(ServiceType.REVISION, ServiceType.REPAIR);
        assertThat(saved.getServices()).allSatisfy(category -> {
            assertThat(category.getWorkshop()).isSameAs(saved);
            assertThat(category.getActive()).isTrue();
        });
    }

    @ParameterizedTest
    @MethodSource("invalidCommands")
    void rejectsInvalidRegistration(WorkshopCommand invalid) {
        assertThatThrownBy(() -> service.create(invalid)).isInstanceOf(BusinessValidationException.class);
        verifyNoInteractions(workshops, categories);
    }

    static Stream<WorkshopCommand> invalidCommands() {
        WorkshopCommand valid = command(List.of(REPAIR));
        return Stream.of(
                withFields(null, valid.cnpj(), valid.email(), valid.zipCode(), 5, valid.workingDays()),
                withFields("Oficina", "123", valid.email(), valid.zipCode(), 5, valid.workingDays()),
                withFields("Oficina", valid.cnpj(), "inválido", valid.zipCode(), 5, valid.workingDays()),
                withFields("Oficina", valid.cnpj(), valid.email(), "12-x", 5, valid.workingDays()),
                withFields("Oficina", valid.cnpj(), valid.email(), valid.zipCode(), 0, valid.workingDays()),
                withFields("Oficina", valid.cnpj(), valid.email(), valid.zipCode(), -1, valid.workingDays()),
                withFields("Oficina", valid.cnpj(), valid.email(), valid.zipCode(), 5, Set.of()),
                command(List.of()), command(List.of(REPAIR, REPAIR)),
                command(List.of(new WorkshopServiceCommand(ServiceType.REVISION, null))),
                command(List.of(new WorkshopServiceCommand(ServiceType.REVISION, 0))),
                command(List.of(new WorkshopServiceCommand(ServiceType.REPAIR, 1))));
    }

    @Test
    void rejectsDuplicateCnpj() {
        when(workshops.existsByCnpj("04252011000110")).thenReturn(true);
        assertThatThrownBy(() -> service.create(command(List.of(REPAIR))))
                .isInstanceOf(DuplicateResourceException.class);
        verify(workshops, never()).save(any());
    }

    @Test
    void rejectsDuplicateEmail() {
        when(workshops.existsByEmail("oficina@example.test")).thenReturn(true);
        assertThatThrownBy(() -> service.create(command(List.of(REPAIR))))
                .isInstanceOf(DuplicateResourceException.class);
        verify(workshops, never()).save(any());
    }

    @Test
    void rejectsMissingWorkshop() {
        assertThatThrownBy(() -> service.findById(1L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.findServicesByWorkshopId(1L)).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.replaceServices(1L, List.of(REPAIR)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updatesWithoutChangingActiveOrCheckingItsOwnCnpjAndEmail() {
        Workshop workshop = lockedWorkshop();
        workshop.setActive(false);
        workshop.setCnpj("04252011000110");
        workshop.setEmail("oficina@example.test");
        WorkshopService repair = new WorkshopService(workshop, ServiceType.REPAIR, null, true);
        when(categories.findByWorkshopId(1L)).thenReturn(List.of(repair));

        assertThat(service.update(1L, command(List.of(REPAIR)))).isSameAs(workshop);
        assertThat(workshop.getDailyCapacity()).isEqualTo(5);
        assertThat(workshop.getActive()).isFalse();
        verify(workshops, never()).existsByCnpj(any());
        verify(workshops, never()).existsByEmail(any());
    }

    @Test
    void findsCategoriesForExistingWorkshop() {
        WorkshopService repair = new WorkshopService(new Workshop(), ServiceType.REPAIR, null, true);
        when(workshops.existsById(1L)).thenReturn(true);
        when(categories.findByWorkshopId(1L)).thenReturn(List.of(repair));

        assertThat(service.findServicesByWorkshopId(1L)).containsExactly(repair);
    }

    @Test
    void replacesCategoriesUpdatingRetainedRowsAndRemovingOnlyObsoleteRows() {
        Workshop workshop = lockedWorkshop();
        WorkshopService revision = new WorkshopService(workshop, ServiceType.REVISION, 30, false);
        WorkshopService repair = new WorkshopService(workshop, ServiceType.REPAIR, null, true);
        when(categories.findByWorkshopId(1L)).thenReturn(List.of(revision, repair));

        assertThat(service.replaceServices(1L, List.of(REVISION))).containsExactly(revision);
        assertThat(revision.getRevisionIntervalDays()).isEqualTo(90);
        assertThat(revision.getActive()).isTrue();
        assertThat(workshop.getServices()).containsExactly(revision);
        verify(categories).deleteAll(org.mockito.ArgumentMatchers.argThat(
                rows -> java.util.stream.StreamSupport.stream(rows.spliterator(), false).toList().equals(List.of(repair))));
        verify(categories, never()).save(any());
    }

    @Test
    void activatesAndDeactivatesOnlyWorkshop() {
        Workshop workshop = lockedWorkshop();
        workshop.setName("Oficina");

        assertThat(service.deactivate(1L).getActive()).isFalse();
        assertThat(service.activate(1L).getActive()).isTrue();
        assertThat(workshop.getName()).isEqualTo("Oficina");
        verifyNoInteractions(categories);
    }

    private Workshop lockedWorkshop() {
        Workshop workshop = new Workshop();
        when(workshops.findOneById(1L)).thenReturn(Optional.of(workshop));
        return workshop;
    }

    private static WorkshopCommand command(List<WorkshopServiceCommand> categories) {
        return new WorkshopCommand(" Oficina ", "04.252.011/0001-10", " OFICINA@EXAMPLE.TEST ", " 1234 ",
                "01234-567", " Rua ", " 8 ", " Bairro ", " Cidade ", " sp ", 5,
                Set.of(DayOfWeek.MONDAY, DayOfWeek.SATURDAY), categories);
    }

    private static WorkshopCommand withFields(String name, String cnpj, String email, String zip,
                                              int capacity, Set<DayOfWeek> days) {
        return new WorkshopCommand(name, cnpj, email, null, zip, "Rua", "8", "Bairro",
                "Cidade", "SP", capacity, days, List.of(REPAIR));
    }
}
