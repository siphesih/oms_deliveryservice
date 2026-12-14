package fnb.oms_deliveryservice.service.impl;

import fnb.oms_deliveryservice.client.OrderClient;
import fnb.oms_deliveryservice.client.OrderSummary;
import fnb.oms_deliveryservice.dto.CreateDeliveryRequest;
import fnb.oms_deliveryservice.dto.DeliveryResponse;
import fnb.oms_deliveryservice.entity.Delivery;
import fnb.oms_deliveryservice.repository.DeliveryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeliveryServiceImplTest {

    private static final Long CUSTOMER_ID = 7L;
    private static final Long ORDER_ID = 42L;
    private static final String AUTH = "Bearer token-of-customer-7";

    @Mock
    private DeliveryRepository deliveryRepository;

    @Mock
    private OrderClient orderClient;

    @InjectMocks
    private DeliveryServiceImpl deliveryService;

    @Test
    void createsDeliveryForOwnOrderThatNeedsDelivery() {
        when(orderClient.getOrder(ORDER_ID, AUTH)).thenReturn(order(CUSTOMER_ID, true));
        when(deliveryRepository.existsByOrderId(ORDER_ID)).thenReturn(false);
        when(deliveryRepository.save(any(Delivery.class))).thenAnswer(inv -> inv.getArgument(0));

        DeliveryResponse response = deliveryService.createDelivery(CUSTOMER_ID, AUTH, request());

        ArgumentCaptor<Delivery> saved = ArgumentCaptor.forClass(Delivery.class);
        verify(deliveryRepository).save(saved.capture());
        assertThat(saved.getValue().getOrderId()).isEqualTo(ORDER_ID);
        assertThat(saved.getValue().getCustomerId()).isEqualTo(CUSTOMER_ID);
        assertThat(saved.getValue().getRecipientName()).isEqualTo("Thandi Mokoena");
        assertThat(response.getStatus()).isEqualTo("PENDING");
    }

    @Test
    void someoneElsesOrderIsRejectedBeforeAnythingIsSaved() {
        // Order Service answers 403 for an order the token's customer doesn't own; OrderClient turns that into 404
        when(orderClient.getOrder(ORDER_ID, AUTH))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Order 42 not found"));

        assertStatus(() -> deliveryService.createDelivery(CUSTOMER_ID, AUTH, request()), HttpStatus.NOT_FOUND);

        verify(deliveryRepository, never()).existsByOrderId(any());
        verify(deliveryRepository, never()).save(any());
    }

    @Test
    void orderOwnedBySomeoneElseIsRejectedEvenIfOrderServiceReturnsIt() {
        when(orderClient.getOrder(ORDER_ID, AUTH)).thenReturn(order(99L, true));

        assertStatus(() -> deliveryService.createDelivery(CUSTOMER_ID, AUTH, request()), HttpStatus.NOT_FOUND);

        verify(deliveryRepository, never()).save(any());
    }

    @Test
    void orderPlacedWithoutDeliveryIsRejected() {
        when(orderClient.getOrder(ORDER_ID, AUTH)).thenReturn(order(CUSTOMER_ID, false));

        assertStatus(() -> deliveryService.createDelivery(CUSTOMER_ID, AUTH, request()), HttpStatus.CONFLICT);

        verify(deliveryRepository, never()).save(any());
    }

    @Test
    void secondDeliveryForSameOrderIsRejected() {
        when(orderClient.getOrder(ORDER_ID, AUTH)).thenReturn(order(CUSTOMER_ID, true));
        when(deliveryRepository.existsByOrderId(ORDER_ID)).thenReturn(true);

        assertStatus(() -> deliveryService.createDelivery(CUSTOMER_ID, AUTH, request()), HttpStatus.CONFLICT);

        verify(deliveryRepository, never()).save(any());
    }

    private static OrderSummary order(Long ownerId, boolean deliveryNeeded) {
        return new OrderSummary(ORDER_ID, ownerId, deliveryNeeded, "PLACED");
    }

    private static CreateDeliveryRequest request() {
        return CreateDeliveryRequest.builder()
                .orderId(ORDER_ID)
                .recipientName("  Thandi Mokoena ")
                .addressLine("12 Main Road")
                .city("Johannesburg")
                .postalCode("2001")
                .contactNumber("0820000000")
                .build();
    }

    private static void assertStatus(Runnable call, HttpStatus expected) {
        assertThatThrownBy(call::run)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(expected));
    }
}
