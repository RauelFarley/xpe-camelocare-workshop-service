package br.com.rfsoft.camelocare.workshop.repository;

import br.com.rfsoft.camelocare.workshop.enums.ServiceType;
import br.com.rfsoft.camelocare.workshop.service.command.WorkshopCommand;
import br.com.rfsoft.camelocare.workshop.service.command.WorkshopServiceCommand;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Set;
import br.com.rfsoft.camelocare.workshop.entity.Workshop;
import br.com.rfsoft.camelocare.workshop.entity.WorkshopService;
import br.com.rfsoft.camelocare.workshop.service.WorkshopManagementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(WorkshopManagementService.class)
class WorkshopRepositoryTest {

    private static final WorkshopServiceCommand REPAIR = new WorkshopServiceCommand(ServiceType.REPAIR, null);
    private static final WorkshopServiceCommand REVISION = new WorkshopServiceCommand(ServiceType.REVISION, 90);

    @Autowired private WorkshopRepository workshops;
    @Autowired private WorkshopServiceRepository categories;
    @Autowired private WorkshopManagementService service;
    @Autowired private TestEntityManager entityManager;

    @Test
    void persistsWorkshopAndFindsDaysAndCategoriesAfterClearingContext() {
        Long id = service.create(command(List.of(REPAIR, REVISION))).getId();
        entityManager.flush();
        entityManager.clear();

        Workshop found = workshops.findByCnpj("04252011000110").orElseThrow();
        assertThat(found.getId()).isEqualTo(id);
        assertThat(found.getWorkingDays()).containsExactlyInAnyOrder(DayOfWeek.MONDAY, DayOfWeek.SATURDAY);
        assertThat(workshops.existsByCnpj(found.getCnpj())).isTrue();
        assertThat(workshops.existsByEmail(found.getEmail())).isTrue();

        assertThat(categories.findByWorkshopId(id)).hasSize(2).allSatisfy(category ->
                assertThat(category.getWorkshop().getId()).isEqualTo(id));
        assertThat(categories.existsByWorkshopIdAndType(id, ServiceType.REVISION)).isTrue();
    }

    @Test
    void rejectsDuplicateCnpjAtDatabaseLevel() {
        Workshop first = service.create(command(List.of(REPAIR)));
        Workshop duplicate = copyOf(first);
        duplicate.setEmail("outra@example.test");

        assertThatThrownBy(() -> workshops.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasRootCauseInstanceOf(SQLIntegrityConstraintViolationException.class);
    }

    @Test
    void rejectsDuplicateEmailAtDatabaseLevel() {
        Workshop first = service.create(command(List.of(REPAIR)));
        Workshop duplicate = copyOf(first);
        duplicate.setCnpj("11222333000181");

        assertThatThrownBy(() -> workshops.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasRootCauseInstanceOf(SQLIntegrityConstraintViolationException.class);
    }

    @Test
    void rejectsDuplicateCategoryAtDatabaseLevel() {
        Workshop workshop = service.create(command(List.of(REPAIR)));
        WorkshopService duplicate = new WorkshopService(workshop, ServiceType.REPAIR, null, true);

        assertThatThrownBy(() -> categories.saveAndFlush(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasRootCauseInstanceOf(SQLIntegrityConstraintViolationException.class);
    }

    @Test
    void updatesWorkshopAndReplacesCategoriesPreservingExistingIdsAndCreationTime() {
        Long id = service.create(command(List.of(REPAIR, REVISION))).getId();
        entityManager.flush();
        entityManager.clear();

        LocalDateTime createdAt = workshops.findById(id).orElseThrow().getCreatedAt();
        Long revisionId = categories.findByWorkshopId(id).stream()
                .filter(category -> category.getType() == ServiceType.REVISION)
                .findFirst().orElseThrow().getId();
        service.deactivate(id);
        WorkshopCommand updated = new WorkshopCommand("Oficina atualizada", "04252011000110",
                "oficina@example.test", null, "01234567", "Rua", "8", "Bairro", "Cidade", "SP",
                9, Set.of(DayOfWeek.FRIDAY), List.of(new WorkshopServiceCommand(ServiceType.REVISION, 120)));

        service.update(id, updated);
        entityManager.flush();
        entityManager.clear();

        Workshop found = workshops.findById(id).orElseThrow();
        assertThat(found.getId()).isEqualTo(id);
        assertThat(found.getCreatedAt()).isEqualTo(createdAt);
        assertThat(found.getName()).isEqualTo("Oficina atualizada");
        assertThat(found.getDailyCapacity()).isEqualTo(9);
        assertThat(found.getWorkingDays()).containsExactly(DayOfWeek.FRIDAY);
        assertThat(found.getActive()).isFalse();
        assertThat(categories.findByWorkshopId(id)).singleElement().satisfies(category -> {
            assertThat(category.getId()).isEqualTo(revisionId);
            assertThat(category.getRevisionIntervalDays()).isEqualTo(120);
        });
    }


    @Test
    void registrationUpdatePreservesCategoriesAndLoadsResponseCollections() {
        Workshop created = service.create(command(List.of(REPAIR, REVISION)));
        Long id = created.getId();
        entityManager.flush();
        entityManager.clear();

        Workshop before = service.deactivate(id);
        List<Long> categoryIds = before.getServices().stream().map(WorkshopService::getId).toList();
        LocalDateTime createdAt = before.getCreatedAt();
        WorkshopCommand updated = new WorkshopCommand("Oficina atualizada", "04252011000110",
                "oficina@example.test", null, "01234567", "Rua", "8", "Bairro", "Cidade", "SP",
                9, Set.of(DayOfWeek.FRIDAY), List.of());

        Workshop changed = service.updateRegistration(id, updated);
        entityManager.flush();
        entityManager.clear();

        var response = br.com.rfsoft.camelocare.workshop.dto.WorkshopResponse.from(changed);
        assertThat(response.id()).isEqualTo(id);
        assertThat(response.createdAt()).isEqualTo(createdAt);
        assertThat(response.active()).isFalse();
        assertThat(response.workingDays()).containsExactly(DayOfWeek.FRIDAY);
        assertThat(response.services()).extracting(br.com.rfsoft.camelocare.workshop.dto.WorkshopServiceResponse::id)
                .containsExactlyInAnyOrderElementsOf(categoryIds);
        assertThat(service.findById(id).getDailyCapacity()).isEqualTo(9);
    }

    private WorkshopCommand command(List<WorkshopServiceCommand> offered) {
        return new WorkshopCommand(" Oficina ", "04.252.011/0001-10", " OFICINA@EXAMPLE.TEST ", " 1234 ",
                "01234-567", " Rua ", " 8 ", " Bairro ", " Cidade ", " sp ", 5,
                Set.of(DayOfWeek.MONDAY, DayOfWeek.SATURDAY), offered);
    }

    private Workshop copyOf(Workshop first) {
        Workshop duplicate = new Workshop();
        duplicate.setName(first.getName());
        duplicate.setCnpj(first.getCnpj());
        duplicate.setEmail(first.getEmail());
        duplicate.setZipCode(first.getZipCode());
        duplicate.setStreet(first.getStreet());
        duplicate.setNumber(first.getNumber());
        duplicate.setNeighborhood(first.getNeighborhood());
        duplicate.setCity(first.getCity());
        duplicate.setState(first.getState());
        duplicate.setDailyCapacity(first.getDailyCapacity());
        return duplicate;
    }
}
