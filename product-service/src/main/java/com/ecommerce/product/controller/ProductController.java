package com.ecommerce.product.controller;

import com.ecommerce.product.dto.ApiResponse;
import com.ecommerce.product.dto.PageResponse;
import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.dto.ProductResponse;
import com.ecommerce.product.dto.ProductSearchHitResponse;
import com.ecommerce.product.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/products")
@Tag(name = "Products", description = "Product CRUD, category browsing, and search")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add a new product (ADMIN only)")
    public ResponseEntity<ApiResponse<ProductResponse>> create(@Valid @RequestBody ProductRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Product added", productService.addProduct(req)));
    }

    @GetMapping
    @Operation(summary = "List all products with pagination and sorting")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> list(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(defaultValue = "createdDate") String sortBy,
        @RequestParam(defaultValue = "desc") String direction
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Products fetched", productService.listProducts(page, size, sortBy, direction)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get product by ID")
    public ResponseEntity<ApiResponse<ProductResponse>> get(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok("Product fetched", productService.getById(id)));
    }

    @GetMapping("/category/{categoryId}")
    @Operation(summary = "Browse products by category")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> byCategory(
        @PathVariable Long categoryId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(defaultValue = "createdDate") String sortBy,
        @RequestParam(defaultValue = "desc") String direction
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Category products fetched",
            productService.browseByCategory(categoryId, page, size, sortBy, direction)));
    }

    @GetMapping("/search")
    @Operation(summary = "Search products by keyword, category, and price range (MySQL JPA)")
    public ResponseEntity<ApiResponse<PageResponse<ProductResponse>>> search(
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) Long categoryId,
        @RequestParam(required = false) BigDecimal minPrice,
        @RequestParam(required = false) BigDecimal maxPrice,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(defaultValue = "createdDate") String sortBy,
        @RequestParam(defaultValue = "desc") String direction
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Search results fetched",
            productService.search(keyword, categoryId, minPrice, maxPrice, page, size, sortBy, direction)));
    }

    @GetMapping("/search/es")
    @Operation(summary = "Fuzzy, partial, relevance-ranked product search powered by Elasticsearch")
    public ResponseEntity<ApiResponse<PageResponse<ProductSearchHitResponse>>> searchElasticsearch(
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) Long categoryId,
        @RequestParam(required = false) BigDecimal minPrice,
        @RequestParam(required = false) BigDecimal maxPrice,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Elasticsearch results fetched",
            productService.searchElasticsearch(keyword, categoryId, minPrice, maxPrice, page, size)));
    }

    @PostMapping("/search/reindex")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Rebuild Elasticsearch index from MySQL products (ADMIN only)")
    public ResponseEntity<ApiResponse<Integer>> reindexAll() {
        int count = productService.reindexAllProducts();
        return ResponseEntity.ok(ApiResponse.ok("Reindexed " + count + " products into Elasticsearch", count));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update a product (ADMIN only)")
    public ResponseEntity<ApiResponse<ProductResponse>> update(@PathVariable Long id, @Valid @RequestBody ProductRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Product updated", productService.updateProduct(id, req)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a product (ADMIN only)")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.ok("Product deleted"));
    }
}
