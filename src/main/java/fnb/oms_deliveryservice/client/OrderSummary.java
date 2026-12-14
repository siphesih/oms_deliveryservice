package fnb.oms_deliveryservice.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

// The subset of the Order Service's OrderResponse that the Delivery Service needs
@JsonIgnoreProperties(ignoreUnknown = true)
public record OrderSummary(Long orderId, Long customerId, boolean deliveryNeeded, String status) {
}
