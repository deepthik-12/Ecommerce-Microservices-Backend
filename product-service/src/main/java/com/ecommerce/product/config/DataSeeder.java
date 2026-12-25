package com.ecommerce.product.config;

import com.ecommerce.product.entity.Category;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.repository.CategoryRepository;
import com.ecommerce.product.repository.ProductRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final boolean seedEnabled;

    public DataSeeder(
        CategoryRepository categoryRepository,
        ProductRepository productRepository,
        @Value("${app.seed.enabled:false}") boolean seedEnabled
    ) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.seedEnabled = seedEnabled;
    }

    @Override
    public void run(String... args) {
        if (!seedEnabled || categoryRepository.count() > 0 || productRepository.count() > 0) return;

        Category electronics = categoryRepository.save(
            new Category("Electronics", "electronics", "Laptops, audio devices, phones, and accessories")
        );
        Category fashion = categoryRepository.save(
            new Category("Fashion", "fashion", "Footwear, apparel, and everyday essentials")
        );
        Category home = categoryRepository.save(
            new Category("Home & Kitchen", "home-kitchen", "Appliances, cookware, and home gear")
        );

        productRepository.saveAll(List.of(
            new Product("Wireless Noise-Cancelling Headphones", "Bluetooth 5.3 over-ear headphones with 35-hour battery life.",
                new BigDecimal("199.99"), electronics, "SoundCore", 45, "https://images.example.com/headphones.jpg"),
            new Product("Ultrabook Pro 14 Laptop", "Lightweight 14-inch laptop with 16GB RAM and 512GB NVMe SSD.",
                new BigDecimal("1149.00"), electronics, "TechNova", 18, "https://images.example.com/ultrabook.jpg"),
            new Product("Classic Running Sneakers", "Breathable mesh running shoes with cushioned daily support.",
                new BigDecimal("79.50"), fashion, "StrideX", 120, "https://images.example.com/sneakers.jpg"),
            new Product("Stainless Steel Espresso Maker", "Compact 15-bar espresso machine with built-in milk frother.",
                new BigDecimal("249.00"), home, "BrewCraft", 30, "https://images.example.com/espresso.jpg")
        ));

        log.info("Seeded 3 sample categories and 4 products for local exploration.");
    }
}
