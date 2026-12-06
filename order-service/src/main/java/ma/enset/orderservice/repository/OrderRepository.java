package ma.enset.orderservice.repository;

import ma.enset.orderservice.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 *
 * @author Yousef ELHAID
 */
public interface OrderRepository extends JpaRepository<Order, String> {
}
