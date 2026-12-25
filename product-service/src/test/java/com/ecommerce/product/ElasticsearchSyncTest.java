package com.ecommerce.product;

import com.ecommerce.product.dto.ProductRequest;
import com.ecommerce.product.entity.Category;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.repository.ProductRepository;
import com.ecommerce.product.service.CategoryService;
import com.ecommerce.product.service.ProductSearchService;
import com.ecommerce.product.service.ProductService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ElasticsearchSyncTest {

    @Test
    void addUpdateDeleteAndReindexSyncElasticsearch() {
        ProductRepository productRepo = mock(ProductRepository.class);
        CategoryService categoryService = mock(CategoryService.class);
        ProductSearchService esService = mock(ProductSearchService.class);

        Category cat = new Category("Audio", "audio", "Sound devices");
        cat.setId(1L);

        when(categoryService.requireCategory(1L)).thenReturn(cat);
        when(productRepo.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(99L);
            return p;
        });

        ProductService service = new ProductService(productRepo, categoryService, Optional.of(esService));

        ProductRequest req = new ProductRequest();
        req.setName("Studio Mic");
        req.setDescription("Cardioid condenser USB microphone");
        req.setPrice(new BigDecimal("149.99"));
        req.setCategoryId(1L);
        req.setBrand("VoxPro");
        req.setStockQuantity(25);

        // Add syncs index
        service.addProduct(req);
        verify(esService, times(1)).indexProduct(any(Product.class));

        // Update syncs index
        Product existing = new Product("Studio Mic", "Desc", new BigDecimal("149.99"), cat, "VoxPro", 25, null);
        existing.setId(99L);
        when(productRepo.findById(99L)).thenReturn(Optional.of(existing));
        service.updateProduct(99L, req);
        verify(esService, times(2)).indexProduct(any(Product.class));

        // Delete removes from index
        service.deleteProduct(99L);
        verify(esService).deleteProduct(99L);

        // Reindex syncs all products
        when(productRepo.findAll()).thenReturn(List.of(existing));
        assertEquals(1, service.reindexAllProducts());
        verify(esService).indexAll(List.of(existing));
    }
}
