package ma.enset.orderservice;

import ma.enset.orderservice.entity.Order;
import ma.enset.orderservice.entity.OrderState;
import ma.enset.orderservice.entity.ProductItem;
import ma.enset.orderservice.repository.OrderRepository;
import ma.enset.orderservice.repository.ProductItemRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/**
 *
 * @author Yousef ELHAID
 */
@SpringBootApplication
@EnableFeignClients
public class OrderServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(OrderServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner commandLineRunner(OrderRepository orderRepository, ProductItemRepository productItemRepository) {
        return args -> {
            List<String> productIds = List.of("P01", "P02", "P03");
            for (int i = 0; i < 5; i++) {
                Order savedOrder = orderRepository.save(Order.builder()
                        .id(UUID.randomUUID().toString())
                        .date(LocalDate.now())
                        .state(OrderState.PENDING)
                        .build());
                productIds.forEach(productId -> productItemRepository.save(ProductItem.builder()
                        .productId(productId)
                        .quantity(new Random().nextInt(20))
                        .price(Math.random() * 6000 + 100)
                        .order(savedOrder)
                        .build()));
            }
        };
    }
}
