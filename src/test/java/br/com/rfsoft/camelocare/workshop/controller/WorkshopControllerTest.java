package br.com.rfsoft.camelocare.workshop.controller;

import br.com.rfsoft.camelocare.workshop.entity.Workshop;
import br.com.rfsoft.camelocare.workshop.entity.WorkshopService;
import br.com.rfsoft.camelocare.workshop.enums.ServiceType;
import br.com.rfsoft.camelocare.workshop.exception.BusinessValidationException;
import br.com.rfsoft.camelocare.workshop.exception.DuplicateResourceException;
import br.com.rfsoft.camelocare.workshop.exception.ResourceNotFoundException;
import br.com.rfsoft.camelocare.workshop.service.WorkshopManagementService;
import br.com.rfsoft.camelocare.workshop.service.command.WorkshopCommand;
import br.com.rfsoft.camelocare.workshop.service.command.WorkshopServiceCommand;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.TransactionSystemException;

import java.sql.SQLException;
import java.time.DayOfWeek;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WorkshopController.class)
class WorkshopControllerTest {

    private static final String COLLECTION = "/api/v1/workshops";
    private static final String ITEM = COLLECTION + "/7";
    private static final String SERVICES = ITEM + "/services";
    private static final String BODY = """
            {"name":"Oficina","cnpj":"04252011000110","email":"oficina@example.test",
             "zipCode":"01234567","street":"Rua","number":"8","neighborhood":"Bairro",
             "city":"Cidade","state":"SP","dailyCapacity":5,"workingDays":["MONDAY"],
             "services":[{"type":"REVISION","revisionIntervalDays":90}]}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private WorkshopManagementService service;

    @Test
    void createsWorkshopWithLocationAndCategories() throws Exception {
        Workshop workshop = workshop(true);
        when(service.create(any())).thenReturn(workshop);

        postWorkshop(BODY).andExpect(status().isCreated())
                .andExpect(header().string("Location", ITEM))
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.services[0].id").value(8))
                .andExpect(jsonPath("$.services[0].workshop").doesNotExist())
                .andExpect(jsonPath("$.workingDays[0]").value("MONDAY"));

        var command = ArgumentCaptor.forClass(WorkshopCommand.class);
        verify(service).create(command.capture());
        assertThat(command.getValue().services()).containsExactly(new WorkshopServiceCommand(ServiceType.REVISION, 90));
    }

    @Test
    void listsWorkshops() throws Exception {
        Workshop value = workshop(true);
        when(service.findAll()).thenReturn(List.of(value));
        mvc.perform(get(COLLECTION)).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(7));
    }

    @Test
    void listsEmptyCollection() throws Exception {
        when(service.findAll()).thenReturn(List.of());
        mvc.perform(get(COLLECTION)).andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void findsById() throws Exception {
        Workshop value = workshop(true);
        when(service.findById(7L)).thenReturn(value);
        mvc.perform(get(ITEM)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(7));
    }

    @Test
    void returnsNotFoundForMissingWorkshop() throws Exception {
        when(service.findById(7L)).thenThrow(new ResourceNotFoundException("Oficina não encontrada."));
        problem(mvc.perform(get(ITEM)), 404);
    }

    @Test
    void updatesRegistrationWithoutPassingCategoriesOrStatus() throws Exception {
        Workshop workshop = workshop(false);
        when(service.updateRegistration(eq(7L), any())).thenReturn(workshop);

        mvc.perform(put(ITEM).contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("REVISION", "REPAIR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.services[0].type").value("REVISION"));

        var command = ArgumentCaptor.forClass(WorkshopCommand.class);
        verify(service).updateRegistration(eq(7L), command.capture());
        assertThat(command.getValue().services()).isEmpty();
    }

    @Test
    void rejectsMissingRequiredFields() throws Exception {
        problem(postWorkshop("{}"), 400)
                .andExpect(jsonPath("$.fields[?(@ == 'name')]").exists());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsNonPositiveCapacity() throws Exception {
        problem(postWorkshop(BODY.replace("\"dailyCapacity\":5", "\"dailyCapacity\":0")), 400)
                .andExpect(jsonPath("$.fields[0]").value("dailyCapacity"));
        verifyNoInteractions(service);
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        problem(postWorkshop("{"), 400);
        verifyNoInteractions(service);
    }

    @Test
    void rejectsInvalidId() throws Exception {
        problem(mvc.perform(get(COLLECTION + "/abc")), 400);
        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CNPJ já cadastrado.", "E-mail já cadastrado."})
    void rejectsDuplicateRegistration(String message) throws Exception {
        when(service.create(any())).thenThrow(new DuplicateResourceException(message));
        problem(postWorkshop(BODY), 409);
    }

    @Test
    void mapsBusinessValidation() throws Exception {
        when(service.create(any())).thenThrow(new BusinessValidationException("CNPJ inválido."));
        problem(postWorkshop(BODY), 400).andExpect(jsonPath("$.detail").value("CNPJ inválido."));
    }

    @Test
    void listsCategories() throws Exception {
        WorkshopService category = category();
        when(service.findServicesByWorkshopId(7L)).thenReturn(List.of(category));
        mvc.perform(get(SERVICES)).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(8));
    }

    @Test
    void returnsNotFoundForCategoriesOfMissingWorkshop() throws Exception {
        when(service.findServicesByWorkshopId(7L)).thenThrow(new ResourceNotFoundException("Oficina não encontrada."));
        problem(mvc.perform(get(SERVICES)), 404);
    }

    @Test
    void replacesCategoriesAndReturnsTheirIds() throws Exception {
        WorkshopService category = category();
        when(service.replaceServices(7L, List.of(new WorkshopServiceCommand(ServiceType.REVISION, 90))))
                .thenReturn(List.of(category));
        putCategories("[{\"type\":\"REVISION\",\"revisionIntervalDays\":90}]")
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(8));
    }

    @ParameterizedTest
    @ValueSource(strings = {"[]", "[{}]", "[null]"})
    void rejectsInvalidCategoryArray(String body) throws Exception {
        problem(putCategories(body), 400).andExpect(jsonPath("$.fields").isNotEmpty());
        verifyNoInteractions(service);
    }

    @Test
    void activatesWorkshop() throws Exception {
        Workshop value = workshop(true);
        when(service.activate(7L)).thenReturn(value);
        mvc.perform(patch(ITEM + "/activate")).andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void deactivatesWorkshop() throws Exception {
        Workshop value = workshop(false);
        when(service.deactivate(7L)).thenReturn(value);
        mvc.perform(patch(ITEM + "/deactivate")).andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void mapsWrappedUniqueViolationToConflictWithoutExposingSql() throws Exception {
        when(service.create(any())).thenThrow(new TransactionSystemException("Falha no commit",
                new DataIntegrityViolationException("constraint interna", new SQLException("detalhe SQL", "23505"))));

        problem(postWorkshop(BODY), 409)
                .andExpect(jsonPath("$.detail").value("Já existe um registro com os dados informados."));
    }

    @Test
    void propagatesOtherIntegrityViolations() {
        when(service.create(any())).thenThrow(new DataIntegrityViolationException(
                "constraint interna", new SQLException("detalhe SQL", "23503")));

        assertThatThrownBy(() -> postWorkshop(BODY)).hasRootCauseInstanceOf(SQLException.class);
    }

    private ResultActions postWorkshop(String body) throws Exception {
        return mvc.perform(post(COLLECTION).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions putCategories(String body) throws Exception {
        return mvc.perform(put(SERVICES).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions problem(ResultActions result, int code) throws Exception {
        return result.andExpect(status().is(code))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(code))
                .andExpect(jsonPath("$.title").isString())
                .andExpect(jsonPath("$.detail").isString());
    }

    private Workshop workshop(boolean active) {
        Workshop workshop = mock(Workshop.class);
        WorkshopService category = category();
        when(workshop.getId()).thenReturn(7L);
        when(workshop.getActive()).thenReturn(active);
        when(workshop.getWorkingDays()).thenReturn(java.util.Set.of(DayOfWeek.MONDAY));
        when(workshop.getServices()).thenReturn(java.util.Set.of(category));
        return workshop;
    }

    private WorkshopService category() {
        WorkshopService category = mock(WorkshopService.class);
        when(category.getId()).thenReturn(8L);
        when(category.getType()).thenReturn(ServiceType.REVISION);
        when(category.getRevisionIntervalDays()).thenReturn(90);
        when(category.getActive()).thenReturn(true);
        return category;
    }
}
