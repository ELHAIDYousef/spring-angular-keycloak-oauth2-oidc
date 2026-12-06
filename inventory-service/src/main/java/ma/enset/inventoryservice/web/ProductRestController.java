package ma.enset.inventoryservice.web;

import lombok.RequiredArgsConstructor;
import ma.enset.inventoryservice.entity.Product;
import ma.enset.inventoryservice.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 *
 * @author Yousef ELHAID
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProductRestController {
    private final ProductRepository productRepository;

    @GetMapping("/products")
    @PreAuthorize("hasAuthority('ADMIN')")
    public List<Product> productList() {
        return productRepository.findAll();
    }

    @GetMapping("/products/{id}")
    @PreAuthorize("hasAuthority('USER')")
    public Product productById(@PathVariable String id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping("/auth")
    public Map<String, Object> authentication(Authentication authentication) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("name", authentication.getName());
        result.put("authorities", authentication.getAuthorities().stream().map(Object::toString).sorted().toList());
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            result.put("claims", jwtAuthentication.getToken().getClaims());
        }
        return result;
    }
}
