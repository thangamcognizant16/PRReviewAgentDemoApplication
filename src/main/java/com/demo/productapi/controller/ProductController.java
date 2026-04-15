package com.demo.productapi.controller;

import com.demo.productapi.model.Product;
import com.demo.productapi.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    // Acceptable category pattern: alphanumeric, dash, underscore, max 30 chars
    private static final Pattern CATEGORY_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{1,30}$");

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ResponseEntity<List<Product>> getAllProducts() {
        return ResponseEntity.ok(productService.getAllProducts());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Product> getProductById(@PathVariable Long id) {
        if (id == null || id <= 0) {
            return ResponseEntity.badRequest().build();
        }
        return productService.getProductById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Product> createProduct(@Valid @RequestBody Product product) {
        if (product == null) {
            return ResponseEntity.badRequest().build();
        }
        Product created = productService.createProduct(product);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Product> updateProduct(@PathVariable Long id,
                                                 @Valid @RequestBody Product product) {
        if (id == null || id <= 0 || product == null) {
            return ResponseEntity.badRequest().build();
        }
        return productService.updateProduct(id, product)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        if (id == null || id <= 0) {
            return ResponseEntity.badRequest().build();
        }
        if (productService.deleteProduct(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<List<Product>> getProductsByCategory(@PathVariable String category) {
        if (category == null || !CATEGORY_PATTERN.matcher(category).matches()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(productService.getProductsByCategory(category));
    }

    @GetMapping("/search")
    public ResponseEntity<List<Product>> searchProducts(@RequestParam String name) {
        if (name == null || name.trim().isEmpty() || name.length() > 100) {
            return ResponseEntity.badRequest().build();
        }
        // Optionally sanitize name (e.g., remove dangerous chars)
        String sanitizedName = name.replaceAll("[^\\w\\s-]", "");
        return ResponseEntity.ok(productService.searchProducts(sanitizedName));
    }

    @PatchMapping("/{id}/discount")
    public ResponseEntity<?> applyDiscount(@PathVariable Long id,
                                           @RequestParam double discountPercent) {
        if (id == null || id <= 0) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Invalid product ID."));
        }
        // Validate discountPercent: 0 <= discountPercent <= 100
        if (discountPercent < 0 || discountPercent > 100) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Discount percent must be between 0 and 100."));
        }
        try {
            return productService.applyDiscount(id, discountPercent)
                    .map(newPrice -> ResponseEntity.ok(new DiscountResponse(newPrice)))
                    .orElse(ResponseEntity.notFound().build());
        } catch (IllegalArgumentException e) {
            // Don't expose internal details, return generic error
            return ResponseEntity.badRequest().body(new ErrorResponse("Invalid discount operation."));
        }
    }

    // Structured response for discount operation
    public static class DiscountResponse {
        private final double newPrice;

        public DiscountResponse(double newPrice) {
            this.newPrice = newPrice;
        }

        public double getNewPrice() {
            return newPrice;
        }
    }

    // Structured error response
    public static class ErrorResponse {
        private final String error;

        public ErrorResponse(String error) {
            this.error = error;
        }

        public String getError() {
            return error;
        }
    }
}