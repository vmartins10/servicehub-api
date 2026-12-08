package com.servicehub;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.http.HttpResponse;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Reproduz o ciclo completo da bancada de 15 passos (Mapa §6 e frontend/app.js):
 * info, cadastros, logins, serviço, ordem, aceitar, iniciar, concluir,
 * avaliar, avaliações públicas, 401 sem token, 403 de cliente publicando
 * serviço e 409 de COMPLETED voltando a PENDING.
 */
class BancadaHappyPathIntegrationTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "Senha123";

    @Test
    @DisplayName("Bancada: ciclo completo 15/15")
    void cicloCompleto() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String providerEmail = "prestador." + suffix + "@teste.servicehub";
        String clientEmail = "cliente." + suffix + "@teste.servicehub";

        // 1. API no ar
        HttpResponse<String> info = get("/api/v1/info", null);
        assertEquals(200, info.statusCode());
        assertEquals("OK", mapper.readTree(info.body()).get("status").asText());

        // 2-3. Cadastrar prestador e cliente
        long providerId = register(providerEmail, "João Prestador", "PROVIDER");
        long clientId = register(clientEmail, "Maria Cliente", "CLIENT");
        assertTrue(providerId > 0 && clientId > 0);

        // 4-5. Login de cada um
        String providerToken = login(providerEmail);
        String clientToken = login(clientEmail);

        // 6. Prestador publica serviço
        HttpResponse<String> serviceRes = post("/api/v1/services",
                """
                {"title":"Instalação elétrica residencial","description":"Tomadas, disjuntores e fiação","price":150.00,"category":"ELETRICA"}
                """,
                providerToken);
        assertEquals(201, serviceRes.statusCode(), serviceRes.body());
        JsonNode service = mapper.readTree(serviceRes.body());
        long serviceId = service.get("id").asLong();
        assertEquals(providerId, service.get("providerId").asLong());

        // 7. Cliente contrata (PENDING, totalPrice copiado do serviço)
        String scheduledAt = LocalDateTime.now().plusDays(7)
                .withHour(9).withMinute(0).withSecond(0).withNano(0).toString();
        HttpResponse<String> requestRes = post("/api/v1/service-requests",
                """
                {"serviceId":%d,"scheduledAt":"%s","notes":"Apartamento 302"}
                """.formatted(serviceId, scheduledAt),
                clientToken);
        assertEquals(201, requestRes.statusCode(), requestRes.body());
        JsonNode order = mapper.readTree(requestRes.body());
        long requestId = order.get("id").asLong();
        assertEquals("PENDING", order.get("status").asText());
        assertEquals(150.0, order.get("totalPrice").asDouble(), 0.001);

        // 8-10. Prestador aceita, inicia e conclui
        assertStatusChange(requestId, "ACCEPTED", providerToken);
        assertStatusChange(requestId, "IN_PROGRESS", providerToken);
        assertStatusChange(requestId, "COMPLETED", providerToken);

        // 11. Cliente avalia
        HttpResponse<String> reviewRes = post("/api/v1/service-requests/" + requestId + "/reviews",
                """
                {"rating":5,"comment":"Pontual e caprichoso."}
                """,
                clientToken);
        assertEquals(201, reviewRes.statusCode(), reviewRes.body());
        assertEquals(5, mapper.readTree(reviewRes.body()).get("rating").asInt());

        // 12. Avaliações públicas do serviço
        HttpResponse<String> reviewsRes = get("/api/v1/services/" + serviceId + "/reviews", null);
        assertEquals(200, reviewsRes.statusCode());
        assertTrue(mapper.readTree(reviewsRes.body()).get("content").size() >= 1);

        // 13. Sem token não cria serviço → 401 ProblemDetail unauthorized
        HttpResponse<String> noToken = post("/api/v1/services",
                """
                {"title":"Teste","price":10,"category":"OUTROS"}
                """,
                null);
        assertEquals(401, noToken.statusCode());
        assertProblemType(noToken, "unauthorized");

        // 14. Cliente não publica serviço → 403 ProblemDetail forbidden
        HttpResponse<String> forbidden = post("/api/v1/services",
                """
                {"title":"Teste","price":10,"category":"OUTROS"}
                """,
                clientToken);
        assertEquals(403, forbidden.statusCode());
        assertProblemType(forbidden, "forbidden");

        // 15. Ordem concluída não volta a PENDING → 409 invalid-transition
        HttpResponse<String> invalid = patch("/api/v1/service-requests/" + requestId + "/status",
                """
                {"status":"PENDING"}
                """,
                providerToken);
        assertEquals(409, invalid.statusCode());
        assertProblemType(invalid, "invalid-transition");
    }

    private long register(String email, String fullName, String role) throws Exception {
        HttpResponse<String> res = post("/api/v1/auth/register",
                """
                {"fullName":"%s","email":"%s","password":"%s","role":"%s"}
                """.formatted(fullName, email, PASSWORD, role),
                null);
        assertEquals(201, res.statusCode(), res.body());
        assertFalse(res.body().toLowerCase().contains("password"),
                "A resposta não pode expor a senha ou o hash.");
        return mapper.readTree(res.body()).get("id").asLong();
    }

    private String login(String email) throws Exception {
        HttpResponse<String> res = post("/api/v1/auth/login",
                """
                {"email":"%s","password":"%s"}
                """.formatted(email, PASSWORD),
                null);
        assertEquals(200, res.statusCode(), res.body());
        return mapper.readTree(res.body()).get("accessToken").asText();
    }

    private void assertStatusChange(long requestId, String status, String token) throws Exception {
        HttpResponse<String> res = patch("/api/v1/service-requests/" + requestId + "/status",
                """
                {"status":"%s"}
                """.formatted(status),
                token);
        assertEquals(200, res.statusCode(), res.body());
        assertEquals(status, mapper.readTree(res.body()).get("status").asText());
    }

    private void assertProblemType(HttpResponse<String> res, String suffix) throws Exception {
        String contentType = res.headers().firstValue("content-type").orElse("");
        assertTrue(contentType.contains("application/problem+json"),
                "O erro deveria vir como application/problem+json, veio: " + contentType);
        String type = mapper.readTree(res.body()).get("type").asText();
        assertTrue(type.endsWith(suffix), "O type deveria terminar em " + suffix + ", veio: " + type);
    }
}
