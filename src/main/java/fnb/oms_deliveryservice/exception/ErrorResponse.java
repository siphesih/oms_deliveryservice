package fnb.oms_deliveryservice.exception;

import java.time.LocalDateTime;

// Same error body as User Management and Order Service, so clients can handle all three alike
public record ErrorResponse(int status, String error, String message, LocalDateTime timestamp) {

    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(status, error, message, LocalDateTime.now());
    }
}
