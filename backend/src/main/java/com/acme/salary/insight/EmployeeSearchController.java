package com.acme.salary.insight;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/insights")
@CrossOrigin(origins = "http://localhost:5173")
public class EmployeeSearchController {

    public record SearchRequest(String sentence) {
    }

    private final EmployeeSearchService service;

    public EmployeeSearchController(EmployeeSearchService service) {
        this.service = service;
    }

    @PostMapping("/employee-search")
    public EmployeeFilters search(@RequestBody SearchRequest request) {
        return service.understand(request.sentence());
    }
}