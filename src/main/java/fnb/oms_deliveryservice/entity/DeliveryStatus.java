package fnb.oms_deliveryservice.entity;

public enum DeliveryStatus {
    PENDING,
    OUT_FOR_DELIVERY,
    DELIVERED,
    FAILED;

    // Deliveries only move forward; DELIVERED and FAILED are final
    public boolean canTransitionTo(DeliveryStatus next) {
        return switch (this) {
            case PENDING -> next == OUT_FOR_DELIVERY || next == FAILED;
            case OUT_FOR_DELIVERY -> next == DELIVERED || next == FAILED;
            case DELIVERED, FAILED -> false;
        };
    }
}
