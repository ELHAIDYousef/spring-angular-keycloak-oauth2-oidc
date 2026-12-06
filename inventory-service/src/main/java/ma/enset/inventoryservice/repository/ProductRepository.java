package ma.enset.inventoryservice.repository;

import ma.enset.inventoryservice.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 *
 * @author Yousef ELHAID
 */
public interface ProductRepository extends JpaRepository<Product, String> {
}
