package fnb.oms_deliveryservice.repository;

import fnb.oms_deliveryservice.entity.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    List<Delivery> findByCustomerId(Long customerId);
    Optional<Delivery> findByOrderId(Long orderId);
    boolean existsByOrderId(Long orderId);
}
