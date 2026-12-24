package com.acme.salary.insight;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.acme.salary.analytics.dto.PayrollSummaryResponse;
import com.acme.salary.analytics.dto.SalaryStatisticsResponse;
import com.acme.salary.analytics.service.PayrollAnalyticsService;
import com.acme.salary.insight.NexusClient.NexusResult;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

class CountryInsightServiceTest {

    private final PayrollAnalyticsService analytics = mock(PayrollAnalyticsService.class);
    private final NexusClient nexus = mock(NexusClient.class);
    private final CountryInsightService service = new CountryInsightService(analytics, nexus);

    @BeforeEach
    void setUp() {
        when(analytics.getPayrollSummary()).thenReturn(List.of(
                new PayrollSummaryResponse("India", "GBP", 1L, new BigDecimal("50000")),
                new PayrollSummaryResponse("India", "INR", 2500L, new BigDecimal("3000000000"))));
        when(analytics.getSalaryStatistics()).thenReturn(List.of(
                new SalaryStatisticsResponse("India", "GBP", 50000.0,
                        new BigDecimal("50000"), new BigDecimal("50000"), 50000.0),
                new SalaryStatisticsResponse("India", "INR", 1200000.4,
                        new BigDecimal("400000"), new BigDecimal("6000000"), 1100000.0)));
    }

    @Test
    void sendsTotalsInTheMainCurrency() {
        when(nexus.execute(any(), any())).thenReturn(new NexusResult("A summary", false));

        assertThat(service.explain("India").text()).isEqualTo("A summary");
        verify(nexus).execute(eq("insights.country_pay"), eq(Map.of(
                "country", "India",
                "currency", "INR",
                "employees", "2,500",
                "average", "1,200,000",
                "median", "1,100,000",
                "minimum", "400,000",
                "maximum", "6,000,000")));
    }

    @Test
    void doesNotCallTheAiForAnUnknownCountry() {
        assertThatThrownBy(() -> service.explain("Atlantis"))
                .isInstanceOf(ResponseStatusException.class);
        verifyNoInteractions(nexus);
    }

    @Test
    void doesNotSendPayDataForAVerySmallCountry() {
        when(analytics.getPayrollSummary()).thenReturn(List.of(
                new PayrollSummaryResponse("Japan", "JPY", 4L, new BigDecimal("20000000"))));

        assertThatThrownBy(() -> service.explain("Japan"))
                .hasMessageContaining("Too few employees");
        verifyNoInteractions(nexus);
    }

    @Test
    void doesNotShowACutOffAnswer() {
        when(nexus.execute(any(), any())).thenReturn(new NexusResult("The avera", true));

        assertThatThrownBy(() -> service.explain("India"))
                .hasMessageContaining("No complete AI answer");
    }

    @Test
    void reportsWhenNexusIsDown() {
        when(nexus.execute(any(), any())).thenThrow(new RestClientException("connection refused"));

        assertThatThrownBy(() -> service.explain("India"))
                .hasMessageContaining("AI Nexus is not available");
    }
}
