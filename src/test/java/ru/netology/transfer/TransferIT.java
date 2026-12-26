package ru.netology.transfer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.utility.MountableFile;
import java.net.URI;
import java.net.http.*;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class TransferIT {
    @Container
    static final GenericContainer<?> app = new GenericContainer<>("eclipse-temurin:21-jre-alpine")
            .withCopyFileToContainer(MountableFile.forHostPath("target/transfer.jar"), "/app.jar")
            .withCommand("java", "-jar", "/app.jar")
            .withExposedPorts(5500);

    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient client = HttpClient.newHttpClient();

    private String post(String path, String json, int expected) throws Exception {
        URI uri = URI.create("http://" + app.getHost() + ":" + app.getMappedPort(5500) + path);
        var request = HttpRequest.newBuilder(uri).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)).build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, response.statusCode(), response.body());
        return response.body();
    }

    @Test
    void transferAndConfirm() throws Exception {
        String body = post("/transfer", """
                {"cardFromNumber":"4111111111111111","cardFromValidTill":"12/35","cardFromCVV":"123",
                 "cardToNumber":"5555555555554444","amount":{"value":10000,"currency":"RUR"}}
                """, 200);
        String id = mapper.readValue(body, Result.class).operationId();
        assertFalse(id.isBlank());
        String confirmation = mapper.writeValueAsString(new Confirmation(id, "0000"));
        assertEquals(body, post("/confirmOperation", confirmation, 200));
        post("/confirmOperation", confirmation, 400);
        String log = app.execInContainer("cat", "/logs/transfers.log").getStdout();
        assertTrue(log.contains("fee=100 status=SUCCESS"));
        assertFalse(log.contains("4111111111111111"));
    }

    @Test
    void invalidRequestReturnsContractError() throws Exception {
        var error = mapper.readTree(post("/transfer", "{}", 400));
        assertTrue(error.path("id").isInt());
        assertFalse(error.path("message").asText().isBlank());
    }
}
