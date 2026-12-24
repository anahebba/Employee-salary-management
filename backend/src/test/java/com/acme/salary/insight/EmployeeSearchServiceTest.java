package com.acme.salary.insight;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.acme.salary.employee.repository.EmployeeRepository;
import com.acme.salary.insight.NexusClient.NexusResult;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class EmployeeSearchServiceTest {

    private final EmployeeRepository employees = mock(EmployeeRepository.class);
    private final NexusClient nexus = mock(NexusClient.class);
    private final EmployeeSearchService service =
            new EmployeeSearchService(employees, nexus, JsonMapper.builder().build());

    @BeforeEach
    void setUp() {
        when(employees.findCountries()).thenReturn(List.of("India", "UK"));
        when(employees.findDepartments()).thenReturn(List.of("Engineering", "Finance"));
    }

    @Test
    void turnsASentenceIntoFilters() {
        aiAnswers("{\"country\": \"India\", \"department\": \"Engineering\", \"status\": \"ACTIVE\"}");

        assertThat(service.understand("active engineers in India"))
                .isEqualTo(new EmployeeFilters("India", "Engineering", "ACTIVE"));
    }

    @Test
    void dropsACountryThatIsNotInOurData() {
        aiAnswers("{\"country\": \"Japan\", \"department\": \"Finance\", \"status\": null}");

        assertThat(service.understand("finance people in Japan"))
                .isEqualTo(new EmployeeFilters(null, "Finance", null));
    }

    @Test
    void asksForABetterSentenceWhenNothingWasUnderstood() {
        aiAnswers("{\"country\": null, \"department\": null, \"status\": null}");

        assertThatThrownBy(() -> service.understand("who is the best"))
                .hasMessageContaining("Try a country");
    }

    @Test
    void rejectsAnAnswerThatIsNotJson() {
        aiAnswers("Sure! Here are your filters");

        assertThatThrownBy(() -> service.understand("people in UK"))
                .hasMessageContaining("could not be used");
    }

    @Test
    void doesNotCallTheAiForAnEmptySentence() {
        assertThatThrownBy(() -> service.understand(" "))
                .hasMessageContaining("Write 1 to 200 characters");
        verifyNoInteractions(nexus);
    }

    private void aiAnswers(String text) {
        when(nexus.execute(any(), any())).thenReturn(new NexusResult(text, false));
    }
}