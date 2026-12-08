package com.servicehub;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.junit.jupiter.Testcontainers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Base dos testes de integração: sobe a API numa porta aleatória contra um
 * PostgreSQL real em container (Testcontainers). O segredo do JWT vem do
 * application.properties de teste (nunca do .env).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@Testcontainers
@TestPropertySource(properties = "spring.datasource.hikari.maximum-pool-size=5")
public abstract class AbstractIntegrationTest {

    @LocalServerPort
    protected int port;

    protected final HttpClient http = HttpClient.newHttpClient();
    protected final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    protected String url(String path) {
        return "http://localhost:" + port + path;
    }

    protected HttpResponse<String> request(String method, String path, String json, String token)
            throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url(path)))
                .header("Accept", "application/json");
        if (json != null) {
            builder.header("Content-Type", "application/json");
        }
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        HttpRequest.BodyPublisher body = json == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json);
        builder.method(method, body);
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<String> post(String path, String json, String token) throws Exception {
        return request("POST", path, json, token);
    }

    protected HttpResponse<String> get(String path, String token) throws Exception {
        return request("GET", path, null, token);
    }

    protected HttpResponse<String> patch(String path, String json, String token) throws Exception {
        return request("PATCH", path, json, token);
    }
}
