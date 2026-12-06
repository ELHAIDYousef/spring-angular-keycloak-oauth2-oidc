package ma.enset.orderservice.web;

import lombok.RequiredArgsConstructor;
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

    @GetMapping("/orders")
    @PreAuthorize("hasAuthority('USER')")
    public List<Order> findAllOrders() {
        return orderRepository.findAll();
    }

    @GetMapping("/orders/{id}")
    @PreAuthorize("hasAuthority('USER')")
    public Order findOrderById(@PathVariable String id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
