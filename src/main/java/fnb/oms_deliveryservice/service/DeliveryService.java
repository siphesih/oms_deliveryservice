package fnb.oms_deliveryservice.service;

import fnb.oms_deliveryservice.dto.CreateDeliveryRequest;
import fnb.oms_deliveryservice.dto.DeliveryResponse;
import fnb.oms_deliveryservice.dto.UpdateDeliveryStatusRequest;
import fnb.oms_deliveryservice.security.AuthenticatedUser;

import java.util.List;

public interface DeliveryService {
    // authorizationHeader is the caller's "Bearer <jwt>", forwarded to the Order Service to prove they own the order
    DeliveryResponse createDelivery(Long customerId, String authorizationHeader, CreateDeliveryRequest request);
    DeliveryResponse getDeliveryById(Long deliveryId, AuthenticatedUser user);
    DeliveryResponse getDeliveryByOrderId(Long orderId, AuthenticatedUser user);
    List<DeliveryResponse> getDeliveriesForUser(AuthenticatedUser user);
    DeliveryResponse updateDeliveryStatus(Long deliveryId, UpdateDeliveryStatusRequest request);
}
