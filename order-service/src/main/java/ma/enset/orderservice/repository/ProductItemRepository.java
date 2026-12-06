package ma.enset.orderservice.repository;

import ma.enset.orderservice.entity.ProductItem;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 *
 * @author Yousef ELHAID
 */
public interface ProductItemRepository extends JpaRepository<ProductItem, Long> {
}
