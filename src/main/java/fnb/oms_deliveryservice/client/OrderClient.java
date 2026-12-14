package fnb.oms_deliveryservice.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;

// Calls the Order Service synchronously until order events arrive over Kafka.
@Slf4j
@Component
public class OrderClient {

    private final RestClient restClient;

    public OrderClient(@Value("${services.order.url}") String orderServiceUrl) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        requestFactory.setReadTimeout(Duration.ofSeconds(5));

        this.restClient = RestClient.builder()
                .baseUrl(orderServiceUrl)
                .requestFactory(requestFactory)
                .build();
    }

    // Fetches the order using the caller's own JWT. The Order Service only returns orders
    // that belong to the token's customer, so a successful response also proves ownership.
    public OrderSummary getOrder(Long orderId, String authorizationHeader) {
        OrderSummary order;
        try {
            order = restClient.get()
                    .uri("/api/orders/{orderId}", orderId)
                    .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                    .retrieve()
                    .body(OrderSummary.class);
        } catch (HttpClientErrorException.NotFound | HttpClientErrorException.Forbidden e) {
            // Someone else's order (403) is reported as not found, so customers can't probe for order ids
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order " + orderId + " not found");
        } catch (RestClientException e) {
            log.warn("Could not verify order {} with the Order Service: {}", orderId, e.getMessage());
            throw unavailable();
        }

        if (order == null) {
            log.warn("Order Service returned an empty body for order {}", orderId);
            throw unavailable();
        }
        return order;
    }

    private ResponseStatusException unavailable() {
        return new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Could not verify the order right now. Please try again.");
    }
}
