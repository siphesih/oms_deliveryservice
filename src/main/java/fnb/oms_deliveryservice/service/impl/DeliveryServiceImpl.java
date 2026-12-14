package fnb.oms_deliveryservice.service.impl;

import fnb.oms_deliveryservice.client.OrderClient;
import fnb.oms_deliveryservice.client.OrderSummary;
import fnb.oms_deliveryservice.dto.CreateDeliveryRequest;
import fnb.oms_deliveryservice.dto.DeliveryResponse;
import fnb.oms_deliveryservice.dto.UpdateDeliveryStatusRequest;
import fnb.oms_deliveryservice.entity.Delivery;
import fnb.oms_deliveryservice.entity.DeliveryStatus;
import fnb.oms_deliveryservice.repository.DeliveryRepository;
import fnb.oms_deliveryservice.security.AuthenticatedUser;
import fnb.oms_deliveryservice.service.DeliveryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DeliveryServiceImpl implements DeliveryService {

    private final DeliveryRepository deliveryRepository;
    private final OrderClient orderClient;

    // Deliberately not @Transactional: it waits on the Order Service over HTTP, and a DB
    // transaction shouldn't be held open meanwhile. The unique order_id column still stops two
    // deliveries for one order if requests race (GlobalExceptionHandler turns that into a 409).
    @Override
    public DeliveryResponse createDelivery(Long customerId, String authorizationHeader,
                                           CreateDeliveryRequest request) {
        Long orderId = request.getOrderId();

        // Ownership is checked first, so a customer can't learn whether someone
        // else's order exists or already has a delivery
        OrderSummary order = orderClient.getOrder(orderId, authorizationHeader);
        if (!customerId.equals(order.customerId())) {
            throw notFound("Order " + orderId + " not found");
        }
        if (!order.deliveryNeeded()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Order " + orderId + " was placed without delivery");
        }

        if (deliveryRepository.existsByOrderId(orderId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A delivery already exists for order " + orderId);
        }

        Delivery delivery = Delivery.builder()
                .orderId(orderId)
                .customerId(customerId)
                .recipientName(request.getRecipientName().trim())
                .addressLine(request.getAddressLine().trim())
                .city(request.getCity().trim())
                .postalCode(request.getPostalCode().trim())
                .contactNumber(request.getContactNumber().trim())
                .scheduledDate(request.getScheduledDate())
                .deliveryStatus(DeliveryStatus.PENDING)
                .build();

        return toResponse(deliveryRepository.save(delivery), "Delivery created successfully");
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryResponse getDeliveryById(Long deliveryId, AuthenticatedUser user) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> notFound("Delivery " + deliveryId + " not found"));
        checkAccess(delivery, user);
        return toResponse(delivery, null);
    }

    @Override
    @Transactional(readOnly = true)
    public DeliveryResponse getDeliveryByOrderId(Long orderId, AuthenticatedUser user) {
        Delivery delivery = deliveryRepository.findByOrderId(orderId)
                .orElseThrow(() -> notFound("No delivery found for order " + orderId));
        checkAccess(delivery, user);
        return toResponse(delivery, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeliveryResponse> getDeliveriesForUser(AuthenticatedUser user) {
        List<Delivery> deliveries = user.isAdmin()
                ? deliveryRepository.findAll()
                : deliveryRepository.findByCustomerId(user.customerId());
        return deliveries.stream().map(d -> toResponse(d, null)).toList();
    }

    @Override
    @Transactional
    public DeliveryResponse updateDeliveryStatus(Long deliveryId, UpdateDeliveryStatusRequest request) {
        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> notFound("Delivery " + deliveryId + " not found"));

        DeliveryStatus next = request.getStatus();
        if (!delivery.getDeliveryStatus().canTransitionTo(next)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot change delivery status from " + delivery.getDeliveryStatus() + " to " + next);
        }

        delivery.setDeliveryStatus(next);
        // Once Kafka is wired in, DELIVERED will also publish an event so the
        // Order Service can flip the order's own status
        if (next == DeliveryStatus.DELIVERED) {
            delivery.setCompletedDate(LocalDateTime.now());
        }

        return toResponse(deliveryRepository.save(delivery), "Delivery status updated to " + next);
    }

    // Customers may only see their own deliveries; admins see all.
    // Returns 404 rather than 403 so customers can't probe for other people's delivery ids.
    private void checkAccess(Delivery delivery, AuthenticatedUser user) {
        if (!user.isAdmin() && !delivery.getCustomerId().equals(user.customerId())) {
            throw notFound("Delivery not found");
        }
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    private DeliveryResponse toResponse(Delivery delivery, String message) {
        return DeliveryResponse.builder()
                .deliveryId(delivery.getDeliveryId())
                .orderId(delivery.getOrderId())
                .customerId(delivery.getCustomerId())
                .recipientName(delivery.getRecipientName())
                .addressLine(delivery.getAddressLine())
                .city(delivery.getCity())
                .postalCode(delivery.getPostalCode())
                .contactNumber(delivery.getContactNumber())
                .status(delivery.getDeliveryStatus().name())
                .scheduledDate(delivery.getScheduledDate())
                .completedDate(delivery.getCompletedDate())
                .message(message)
                .build();
    }
}
