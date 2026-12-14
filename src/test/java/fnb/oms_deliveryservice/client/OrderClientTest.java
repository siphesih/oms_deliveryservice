package fnb.oms_deliveryservice.client;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// Runs OrderClient against a stub HTTP server that answers like the real Order Service
class OrderClientTest {

    // Shaped like the Order Service's real OrderResponse, extra fields included
    private static final String ORDER_JSON = """
            {"orderId":1,"customerId":7,"orderDate":"2026-11-27T10:15:30","status":"PLACED",
             "deliveryNeeded":true,"totalAmount":59.98,
             "items":[{"orderItemId":3,"itemId":1,"itemName":"Widget","quantity":2,
                       "unitPriceAtPurchase":29.99,"subtotal":59.98}],
             "message":null}
            """;

    private HttpServer server;
    private OrderClient client;
    private final AtomicReference<String> receivedAuthorization = new AtomicReference<>();
    private final AtomicReference<String> receivedPath = new AtomicReference<>();

    @BeforeEach
    void startStubOrderService() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/orders/", exchange -> {
            receivedAuthorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            receivedPath.set(exchange.getRequestURI().getPath());
            String orderId = exchange.getRequestURI().getPath().substring("/api/orders/".length());
            switch (orderId) {
                case "1" -> respond(exchange, 200, ORDER_JSON);
                case "2" -> respond(exchange, 403, "{\"status\":403,\"message\":\"You do not have access to this order.\"}");
                case "3" -> respond(exchange, 404, "{\"status\":404,\"message\":\"Order not found.\"}");
                default -> respond(exchange, 500, "{}");
            }
        });
        server.start();
        client = new OrderClient("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void stopStubOrderService() {
        server.stop(0);
    }

    @Test
    void returnsTheOrderAndForwardsTheCallersToken() {
        OrderSummary order = client.getOrder(1L, "Bearer abc.def.ghi");

        assertThat(order).isEqualTo(new OrderSummary(1L, 7L, true, "PLACED"));
        assertThat(receivedAuthorization.get()).isEqualTo("Bearer abc.def.ghi");
        assertThat(receivedPath.get()).isEqualTo("/api/orders/1");
    }

    @Test
    void someoneElsesOrderIsReportedAsNotFound() {
        assertStatus(() -> client.getOrder(2L, "Bearer x"), HttpStatus.NOT_FOUND);
    }

    @Test
    void missingOrderIsNotFound() {
        assertStatus(() -> client.getOrder(3L, "Bearer x"), HttpStatus.NOT_FOUND);
    }

    @Test
    void orderServiceErrorIsServiceUnavailable() {
        assertStatus(() -> client.getOrder(500L, "Bearer x"), HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void orderServiceDownIsServiceUnavailable() throws IOException {
        int closedPort;
        try (ServerSocket socket = new ServerSocket(0)) {
            closedPort = socket.getLocalPort();
        }
        OrderClient unreachable = new OrderClient("http://127.0.0.1:" + closedPort);

        assertStatus(() -> unreachable.getOrder(1L, "Bearer x"), HttpStatus.SERVICE_UNAVAILABLE);
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static void assertStatus(Runnable call, HttpStatus expected) {
        assertThatThrownBy(call::run)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(expected));
    }
}
