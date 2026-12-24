package com.acme.salary.insight;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import java.util.List;

/** The only class that knows AI Nexus exists. It names a use case, never a model or a prompt. */
@Component
public class NexusClient {

    public record NexusRequest(Map<String, String> inputs) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record NexusResult(String output, boolean truncated) {
    }

    private final RestClient restClient;

    public NexusClient(
            @Value("${nexus.base-url}") String baseUrl,
            @Value("${nexus.api-key}") String apiKey) {

        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        // A little longer than the 60 seconds AI Nexus allows its provider
        factory.setReadTimeout(Duration.ofSeconds(70));

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(baseUrl)
                .defaultHeader("X-API-Key", apiKey)
                .build();
    }

    public NexusResult execute(String useCase, Map<String, String> inputs) {
        return restClient.post()
                .uri("/v1/use-cases/{useCase}/execute", useCase)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new NexusRequest(inputs))
                .retrieve()
                .body(NexusResult.class);
    }
}
