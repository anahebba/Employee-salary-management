package com.acme.salary.insight;

import com.acme.salary.employee.repository.EmployeeRepository;
import com.acme.salary.insight.NexusClient.NexusResult;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Service
public class EmployeeSearchService {

    private static final String USE_CASE = "employee.search";
    private static final List<String> STATUSES = List.of("ACTIVE", "INACTIVE");
    private static final int MAX_LENGTH = 200;

    private final EmployeeRepository employees;
    private final NexusClient nexus;
    private final JsonMapper json;

    public EmployeeSearchService(EmployeeRepository employees, NexusClient nexus, JsonMapper json) {
        this.employees = employees;
        this.nexus = nexus;
        this.json = json;
    }

    public EmployeeFilters understand(String sentence) {
        if (sentence == null || sentence.isBlank() || sentence.length() > MAX_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Write 1 to 200 characters");
        }
        List<String> countries = employees.findCountries();
        List<String> departments = employees.findDepartments();

        // 1. ASK
        String answer = ask(Map.of(
                "countries", String.join(", ", countries),
                "departments", String.join(", ", departments),
                "sentence", sentence));

        // 2. READ
        EmployeeFilters suggested = read(answer);

        // 3. CHECK
        EmployeeFilters checked = new EmployeeFilters(
                allowed(suggested.country(), countries),
                allowed(suggested.department(), departments),
                allowed(suggested.status(), STATUSES));

        if (checked.equals(new EmployeeFilters(null, null, null))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Try a country, a department or a status");
        }
        return checked;
    }

    private String ask(Map<String, String> inputs) {
        try {
            NexusResult result = nexus.execute(USE_CASE, inputs);
            if (result == null || result.truncated() || result.output() == null) {
                throw badAnswer();
            }
            return result.output();
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI Nexus is not available", e);
        }
    }

    private EmployeeFilters read(String answer) {
        try {
            EmployeeFilters filters = json.readValue(answer, EmployeeFilters.class);
            if (filters == null) {
                throw badAnswer();
            }
            return filters;
        } catch (JacksonException e) {
            throw badAnswer();
        }
    }

    private String allowed(String value, List<String> list) {
        return value != null && list.contains(value) ? value : null;
    }

    private ResponseStatusException badAnswer() {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The AI answer could not be used");
    }
}