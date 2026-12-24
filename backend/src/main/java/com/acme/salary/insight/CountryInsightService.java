package com.acme.salary.insight;

import com.acme.salary.analytics.dto.PayrollSummaryResponse;
import com.acme.salary.analytics.dto.SalaryStatisticsResponse;
import com.acme.salary.analytics.service.PayrollAnalyticsService;
import com.acme.salary.insight.NexusClient.NexusResult;
import java.text.NumberFormat;
import java.util.Comparator;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CountryInsightService {

    private static final String USE_CASE = "insights.country_pay";
    private static final int MINIMUM_GROUP_SIZE = 5;

    private final PayrollAnalyticsService analytics;
    private final NexusClient nexus;

    public CountryInsightService(PayrollAnalyticsService analytics, NexusClient nexus) {
        this.analytics = analytics;
        this.nexus = nexus;
    }

    /** Sends totals only. Names and individual employees never leave this app. */
    public CountryInsightResponse explain(String country) {
        // A country can have a few records in another currency, so use its main one
        PayrollSummaryResponse payroll = analytics.getPayrollSummary().stream()
                .filter(row -> row.country().equals(country))
                .max(Comparator.comparing(PayrollSummaryResponse::employeeCount))
                .orElseThrow(() -> notFound(country));

        // With very few people, an average can reveal one person's salary
        if (payroll.employeeCount() < MINIMUM_GROUP_SIZE) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Too few employees to summarise");
        }

        SalaryStatisticsResponse stats = analytics.getSalaryStatistics().stream()
                .filter(row -> row.country().equals(country)
                        && row.currencyCode().equals(payroll.currencyCode()))
                .findFirst()
                .orElseThrow(() -> notFound(country));

        Map<String, String> inputs = Map.of(
                "country", country,
                "currency", payroll.currencyCode(),
                "employees", format(payroll.employeeCount()),
                "average", format(stats.averageSalary()),
                "median", format(stats.medianSalary()),
                "minimum", format(stats.minimumSalary()),
                "maximum", format(stats.maximumSalary()));

        return new CountryInsightResponse(country, ask(inputs));
    }

    private String ask(Map<String, String> inputs) {
        try {
            NexusResult result = nexus.execute(USE_CASE, inputs);
            // HTTP 200 is not enough: the answer can still be empty or cut off
            if (result == null || result.truncated()
                    || result.output() == null || result.output().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No complete AI answer");
            }
            return result.output();
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "AI Nexus is not available", e);
        }
    }

    private String format(Number value) {
        NumberFormat format = NumberFormat.getIntegerInstance(Locale.US);
        return format.format(value);
    }

    private ResponseStatusException notFound(String country) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No pay data for " + country);
    }
}
