package fnb.oms_deliveryservice.controller;

import fnb.oms_deliveryservice.dto.CreateDeliveryRequest;
import fnb.oms_deliveryservice.dto.DeliveryResponse;
import fnb.oms_deliveryservice.dto.UpdateDeliveryStatusRequest;
import fnb.oms_deliveryservice.security.AuthenticatedUser;
import fnb.oms_deliveryservice.service.DeliveryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/deliveries")
@RequiredArgsConstructor
public class DeliveryController {

    private final DeliveryService deliveryService;

    // The header is already validated by JwtAuthenticationFilter; it's passed on so the
    // Order Service can confirm this customer owns the order
    @PostMapping
    public ResponseEntity<DeliveryResponse> createDelivery(
            @RequestHeader(HttpHeaders.AUTHORIZATION) String authorization,
            @Valid @RequestBody CreateDeliveryRequest request) {
        Long customerId = getCurrentUser().customerId();
        DeliveryResponse response = deliveryService.createDelivery(customerId, authorization, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{deliveryId}")
    public DeliveryResponse getDeliveryById(@PathVariable Long deliveryId) {
        return deliveryService.getDeliveryById(deliveryId, getCurrentUser());
    }

    @GetMapping("/order/{orderId}")
    public DeliveryResponse getDeliveryByOrderId(@PathVariable Long orderId) {
        return deliveryService.getDeliveryByOrderId(orderId, getCurrentUser());
    }

    // Customers get their own deliveries; admins get all of them
    @GetMapping
    public List<DeliveryResponse> getDeliveries() {
        return deliveryService.getDeliveriesForUser(getCurrentUser());
    }

    // ADMIN only — enforced in SecurityConfig
    @PatchMapping("/{deliveryId}/status")
    public DeliveryResponse updateDeliveryStatus(@PathVariable Long deliveryId,
                                                 @Valid @RequestBody UpdateDeliveryStatusRequest request) {
        return deliveryService.updateDeliveryStatus(deliveryId, request);
    }

    // Pulls the user out of the JWT — set earlier by JwtAuthenticationFilter
    // into the SecurityContext. Never trust a customerId sent in the request body or URL.
    private AuthenticatedUser getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (AuthenticatedUser) authentication.getPrincipal();
    }
}
