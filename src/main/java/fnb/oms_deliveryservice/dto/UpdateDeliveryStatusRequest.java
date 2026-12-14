package fnb.oms_deliveryservice.dto;

import fnb.oms_deliveryservice.entity.DeliveryStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UpdateDeliveryStatusRequest {

    @NotNull(message = "status is required")
    private DeliveryStatus status;
}
