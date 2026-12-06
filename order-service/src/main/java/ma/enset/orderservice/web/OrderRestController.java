package ma.enset.orderservice.web;

import lombok.RequiredArgsConstructor;
import ma.enset.orderservice.client.InventoryRestClient;
import ma.enset.orderservice.entity.Order;
import ma.enset.orderservice.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 *
 * @author Yousef ELHAID
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class OrderRestController {
    private final OrderRepository orderRepository;
    private final InventoryRestClient inventoryRestClient;

    @GetMapping("/orders")
    @PreAuthorize("hasAuthority('USER')")
    public List<Order> findAllOrders() {
        List<Order> allOrders = orderRepository.findAll();
        allOrders.forEach(this::fillProducts);
        return allOrders;
    }

    @GetMapping("/orders/{id}")
    @PreAuthorize("hasAuthority('USER')")
    public Order findOrderById(@PathVariable String id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        fillProducts(order);
        return order;
    }

    private void fillProducts(Order order) {
        order.getProductItems().forEach(productItem ->
                productItem.setProduct(inventoryRestClient.findProductById(productItem.getProductId())));
    }
}
