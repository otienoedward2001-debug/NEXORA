-- NEXORA Database Schema (MySQL 8.x)
-- Multi-tenant logical isolation with strict data separation

CREATE DATABASE IF NOT EXISTS nexora CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE nexora;

-- -----------------------------------------------------
-- Table: tenants
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS tenants (
    id BIGINT NOT NULL AUTO_INCREMENT,
    business_name VARCHAR(255) NOT NULL,
    registration_number VARCHAR(100),
    subdomain VARCHAR(100) NOT NULL UNIQUE,
    country_code CHAR(2) NOT NULL DEFAULT 'KE',
    currency_code CHAR(3) NOT NULL DEFAULT 'KES',
    time_zone VARCHAR(64) NOT NULL DEFAULT 'Africa/Nairobi',
    default_tax_rate DECIMAL(5,4) NOT NULL DEFAULT 0.0000,
    status ENUM('active','suspended','trial') NOT NULL DEFAULT 'active',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_tenants_id_tenant (id, id),
    INDEX idx_tenants_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: users (global identity, no tenant column)
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(255) NOT NULL UNIQUE,
    username VARCHAR(100) UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone VARCHAR(50),
    status ENUM('active','inactive','locked') NOT NULL DEFAULT 'active',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_users_id_tenant (id, id),
    INDEX idx_users_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: tenant_memberships (links users to tenants)
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS tenant_memberships (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    tenant_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    status ENUM('active','invited','suspended','revoked') NOT NULL DEFAULT 'active',
    joined_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_accessed_at TIMESTAMP NULL,
    invited_by_user_id BIGINT,
    invitation_token VARCHAR(255),
    invitation_expires_at TIMESTAMP NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_memberships_user_tenant (user_id, tenant_id),
    UNIQUE KEY uk_memberships_id_tenant (id, tenant_id),
    CONSTRAINT fk_memberships_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_memberships_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    INDEX idx_memberships_tenant_user (tenant_id, user_id),
    INDEX idx_memberships_user_tenant (user_id, tenant_id),
    INDEX idx_memberships_tenant_status (tenant_id, status),
    INDEX idx_memberships_user_status (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: roles (per tenant)
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS roles (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_roles_tenant_name (tenant_id, name),
    UNIQUE KEY uk_roles_id_tenant (id, tenant_id),
    CONSTRAINT fk_roles_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    INDEX idx_roles_tenant (tenant_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: permissions
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS permissions (
    id BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255),
    PRIMARY KEY (id),
    UNIQUE KEY uk_permissions_id_tenant (id, id),
    INDEX idx_permissions_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: role_permissions (junction)
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS role_permissions (
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES roles(id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_permission FOREIGN KEY (permission_id) REFERENCES permissions(id) ON DELETE CASCADE,
    INDEX idx_rp_permission (permission_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: categories (per tenant)
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS categories (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    UNIQUE KEY uk_categories_tenant_name (tenant_id, name),
    UNIQUE KEY uk_categories_id_tenant (id, tenant_id),
    CONSTRAINT fk_categories_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    INDEX idx_categories_tenant (tenant_id, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: products (per tenant)
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS products (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    category_id BIGINT,
    sku VARCHAR(100) NOT NULL,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    unit_price DECIMAL(19,4) NOT NULL,
    cost_price DECIMAL(19,4) NOT NULL,
    quantity_in_stock INT NOT NULL DEFAULT 0,
    quantity_reserved INT NOT NULL DEFAULT 0,
    reorder_level INT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_products_tenant_sku (tenant_id, sku),
    UNIQUE KEY uk_products_id_tenant (id, tenant_id),
    CONSTRAINT fk_products_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_products_category FOREIGN KEY (category_id, tenant_id) REFERENCES categories(id, tenant_id) ON DELETE SET NULL,
    INDEX idx_products_tenant (tenant_id, id),
    INDEX idx_products_tenant_sku (tenant_id, sku),
    INDEX idx_products_tenant_category (tenant_id, category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: customers (per tenant)
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS customers (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    phone VARCHAR(50),
    email VARCHAR(255),
    loyalty_points INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_customers_id_tenant (id, tenant_id),
    CONSTRAINT fk_customers_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    INDEX idx_customers_tenant (tenant_id, id),
    INDEX idx_customers_tenant_email (tenant_id, email),
    INDEX idx_customers_tenant_phone (tenant_id, phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: suppliers (per tenant)
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS suppliers (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    contact_person VARCHAR(255),
    phone VARCHAR(50),
    email VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_suppliers_id_tenant (id, tenant_id),
    CONSTRAINT fk_suppliers_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    INDEX idx_suppliers_tenant (tenant_id, id),
    INDEX idx_suppliers_tenant_email (tenant_id, email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: sales (per tenant)
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS sales (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    invoice_number VARCHAR(100) NOT NULL,
    user_id BIGINT NOT NULL,
    customer_id BIGINT,
    subtotal DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    tax_rate DECIMAL(5,4) NOT NULL DEFAULT 0.0000,
    tax_amount DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    discount_amount DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    total_amount DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    payment_method ENUM('cash','mpesa','card','bank_transfer','other') NOT NULL,
    payment_status ENUM('pending','paid','partially_paid','failed','refunded') NOT NULL DEFAULT 'pending',
    status ENUM('draft','pending_payment','completed','voided','refunded') NOT NULL DEFAULT 'draft',
    sale_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reserved_stock_deadline TIMESTAMP NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sales_tenant_invoice (tenant_id, invoice_number),
    UNIQUE KEY uk_sales_id_tenant (id, tenant_id),
    CONSTRAINT fk_sales_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_sales_user FOREIGN KEY (user_id, tenant_id) REFERENCES tenant_memberships(user_id, tenant_id) ON DELETE RESTRICT,
    CONSTRAINT fk_sales_customer FOREIGN KEY (customer_id, tenant_id) REFERENCES customers(id, tenant_id) ON DELETE SET NULL,
    INDEX idx_sales_tenant (tenant_id, id),
    INDEX idx_sales_tenant_date (tenant_id, sale_date),
    INDEX idx_sales_tenant_user (tenant_id, user_id),
    INDEX idx_sales_tenant_customer (tenant_id, customer_id),
    INDEX idx_sales_tenant_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: sale_items (per tenant)
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS sale_items (
    id BIGINT NOT NULL AUTO_INCREMENT,
    sale_id BIGINT NOT NULL,
    tenant_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    unit_price DECIMAL(19,4) NOT NULL,
    line_total DECIMAL(19,4) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uk_sale_items_id_tenant (id, tenant_id),
    CONSTRAINT fk_sale_items_sale FOREIGN KEY (sale_id, tenant_id) REFERENCES sales(id, tenant_id) ON DELETE CASCADE,
    CONSTRAINT fk_sale_items_product FOREIGN KEY (product_id, tenant_id) REFERENCES products(id, tenant_id) ON DELETE RESTRICT,
    INDEX idx_sale_items_tenant (tenant_id, id),
    INDEX idx_sale_items_tenant_sale (tenant_id, sale_id),
    INDEX idx_sale_items_tenant_product (tenant_id, product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: inventory_movements (per tenant, comprehensive audit trail)
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS inventory_movements (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    type ENUM('reservation','sale','restock','adjustment','return','release','damaged','expired') NOT NULL,
    quantity_change INT NOT NULL,
    reference_type ENUM('sale','payment','purchase_order','adjustment','return') NULL,
    reference_id BIGINT NULL,
    previous_stock INT NOT NULL,
    new_stock INT NOT NULL,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_inventory_movements_id_tenant (id, tenant_id),
    CONSTRAINT fk_inv_movements_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_inv_movements_product FOREIGN KEY (product_id, tenant_id) REFERENCES products(id, tenant_id) ON DELETE RESTRICT,
    CONSTRAINT fk_inv_movements_created_by FOREIGN KEY (created_by, tenant_id) REFERENCES tenant_memberships(user_id, tenant_id) ON DELETE RESTRICT,
    INDEX idx_inventory_movements_tenant (tenant_id, id),
    INDEX idx_inventory_movements_tenant_product (tenant_id, product_id),
    INDEX idx_inventory_movements_tenant_created (tenant_id, created_at),
    INDEX idx_inventory_movements_tenant_type (tenant_id, type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: payments (per tenant, decoupled from sales)
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS payments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    sale_id BIGINT,
    amount DECIMAL(19,4) NOT NULL,
    payment_method ENUM('cash','mpesa','card','bank_transfer','other') NOT NULL,
    status ENUM('pending','completed','failed','refunded','voided') NOT NULL DEFAULT 'pending',
    external_reference VARCHAR(255),
    gateway_response JSON,
    paid_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_payments_id_tenant (id, tenant_id),
    CONSTRAINT fk_payments_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_payments_sale FOREIGN KEY (sale_id, tenant_id) REFERENCES sales(id, tenant_id) ON DELETE SET NULL,
    INDEX idx_payments_tenant (tenant_id, id),
    INDEX idx_payments_tenant_sale (tenant_id, sale_id),
    INDEX idx_payments_tenant_status (tenant_id, status),
    INDEX idx_payments_tenant_external (tenant_id, external_reference)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: audit_log (per tenant, immutable security/audit trail)
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    tenant_id BIGINT NOT NULL,
    user_id BIGINT,
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(100) NOT NULL,
    entity_id BIGINT,
    old_values JSON,
    new_values JSON,
    ip_address VARCHAR(45),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_audit_log_id_tenant (id, tenant_id),
    CONSTRAINT fk_audit_log_tenant FOREIGN KEY (tenant_id) REFERENCES tenants(id) ON DELETE CASCADE,
    CONSTRAINT fk_audit_log_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_audit_log_tenant_created (tenant_id, created_at),
    INDEX idx_audit_log_tenant_user (tenant_id, user_id),
    INDEX idx_audit_log_tenant_action (tenant_id, action)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: refresh_tokens (secure session management)
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS refresh_tokens (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(255) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    revoked_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_refresh_tokens_id_tenant (id, id),
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_refresh_tokens_user_expires (user_id, expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- -----------------------------------------------------
-- Table: login_attempts (rate limiting / brute force protection)
-- -----------------------------------------------------
CREATE TABLE IF NOT EXISTS login_attempts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    identifier VARCHAR(255) NOT NULL,
    attempt_count INT NOT NULL DEFAULT 1,
    locked_until TIMESTAMP NULL,
    last_attempt_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_login_attempts_identifier (identifier),
    INDEX idx_login_attempts_identifier (identifier),
    INDEX idx_login_attempts_locked (locked_until)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;