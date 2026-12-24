package com.acme.salary.insight;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/insights")
@CrossOrigin(origins = "http://localhost:5173")
public class CountryInsightController {

    private final CountryInsightService service;

    public CountryInsightController(CountryInsightService service) {
        this.service = service;
    }

    /** POST, not GET: every call runs the AI and costs money. */
    @PostMapping("/country-pay")
    public CountryInsightResponse explain(@RequestParam String country) {
        return service.explain(country);
    }
}
