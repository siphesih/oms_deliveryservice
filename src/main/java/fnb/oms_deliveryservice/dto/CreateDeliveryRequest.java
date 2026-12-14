package fnb.oms_deliveryservice.dto;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CreateDeliveryRequest {

    // customerId is NOT taken from the request body — it comes from the JWT token.
    // Once Kafka is wired in, this will be built from an order-placed event instead.
    @NotNull(message = "orderId is required")
    @Positive(message = "orderId must be positive")
    private Long orderId;

    @NotBlank(message = "recipientName is required")
    @Size(max = 150, message = "recipientName must be at most 150 characters")
    private String recipientName;

    @NotBlank(message = "addressLine is required")
    @Size(max = 255, message = "addressLine must be at most 255 characters")
    private String addressLine;

    @NotBlank(message = "city is required")
    @Size(max = 100, message = "city must be at most 100 characters")
    private String city;

    @NotBlank(message = "postalCode is required")
    @Size(max = 20, message = "postalCode must be at most 20 characters")
    private String postalCode;

    @NotBlank(message = "contactNumber is required")
    @Size(max = 20, message = "contactNumber must be at most 20 characters")
    private String contactNumber;

    @FutureOrPresent(message = "scheduledDate cannot be in the past")
    private LocalDate scheduledDate;
}
