package fnb.oms_deliveryservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DeliveryResponse {

    private Long deliveryId;
    private Long orderId;
    private Long customerId;
    private String recipientName;
    private String addressLine;
    private String city;
    private String postalCode;
    private String contactNumber;
    private String status;
    private LocalDate scheduledDate;
    private LocalDateTime completedDate;
    private String message;
}
