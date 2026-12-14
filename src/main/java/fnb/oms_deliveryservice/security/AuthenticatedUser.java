package fnb.oms_deliveryservice.security;

// Principal placed in the SecurityContext by JwtAuthenticationFilter.
// customerId and role come from the signed JWT, never from the request body or URL.
public record AuthenticatedUser(Long customerId, String email, String role) {

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
