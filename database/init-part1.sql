-- ============================================================
-- Ecommerce Microservices Backend - Part 1 MySQL Setup Script
-- Services: user-service, product-service
-- ============================================================

CREATE DATABASE IF NOT EXISTS ecommerce_user_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS ecommerce_product_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

-- Optional: Create a dedicated non-root application user.
-- Replace <CHANGE_ME> with a strong password before executing.
--
-- CREATE USER IF NOT EXISTS 'ecommerce_app'@'%' IDENTIFIED BY '<CHANGE_ME>';
-- GRANT ALL PRIVILEGES ON ecommerce_user_db.* TO 'ecommerce_app'@'%';
-- GRANT ALL PRIVILEGES ON ecommerce_product_db.* TO 'ecommerce_app'@'%';
-- FLUSH PRIVILEGES;

-- Tables are created and updated automatically by Hibernate
-- (spring.jpa.hibernate.ddl-auto=update) during development.
