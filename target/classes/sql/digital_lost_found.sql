-- ============================================================================
-- Digital Lost & Found Portal - MySQL Database Schema & Sample Records
-- Compatible with MySQL 8.0+
-- ============================================================================

CREATE DATABASE IF NOT EXISTS digital_lost_found
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE digital_lost_found;

-- ----------------------------------------------------------------------------
-- 1. USERS TABLE
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(150) NOT NULL,
    student_id VARCHAR(40) NOT NULL,
    department VARCHAR(100) NOT NULL,
    semester VARCHAR(30) NOT NULL,
    phone VARCHAR(25) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'ROLE_STUDENT',
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    avatar_accent VARCHAR(30) DEFAULT '#06b6d4',
    reset_token VARCHAR(100) NULL,
    reset_token_expiry DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_student_id UNIQUE (student_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 2. ADMIN TABLE
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS admin (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    employee_code VARCHAR(40) NOT NULL,
    designation VARCHAR(100) NOT NULL,
    office_location VARCHAR(120) NOT NULL,
    access_level VARCHAR(40) NOT NULL DEFAULT 'SUPER_ADMIN',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_admin_user UNIQUE (user_id),
    CONSTRAINT uk_admin_emp_code UNIQUE (employee_code),
    CONSTRAINT fk_admin_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3. CATEGORIES TABLE
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(80) NOT NULL,
    slug VARCHAR(80) NOT NULL,
    icon_class VARCHAR(60) NOT NULL DEFAULT 'bi-box-seam',
    description VARCHAR(255) NULL,
    color_accent VARCHAR(30) DEFAULT '#06b6d4',
    default_image VARCHAR(255) NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    display_order INT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_categories_name UNIQUE (name),
    CONSTRAINT uk_categories_slug UNIQUE (slug)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 4. ITEMS TABLE
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_code VARCHAR(32) NOT NULL,
    item_type VARCHAR(16) NOT NULL,
    title VARCHAR(150) NOT NULL,
    category_id BIGINT NOT NULL,
    description TEXT NOT NULL,
    item_date DATE NOT NULL,
    location VARCHAR(180) NOT NULL,
    image_path VARCHAR(300) NULL,
    identifying_info VARCHAR(1000) NULL,
    contact_info VARCHAR(180) NULL,
    status VARCHAR(32) NOT NULL,
    approval_status VARCHAR(24) NOT NULL DEFAULT 'APPROVED',
    reporter_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_items_report_code UNIQUE (report_code),
    CONSTRAINT fk_items_category FOREIGN KEY (category_id) REFERENCES categories(id),
    CONSTRAINT fk_items_reporter FOREIGN KEY (reporter_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_items_type_status (item_type, status),
    INDEX idx_items_date (item_date)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 5. CLAIMS TABLE
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS claims (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    claim_code VARCHAR(32) NOT NULL,
    item_id BIGINT NOT NULL,
    claimant_id BIGINT NOT NULL,
    lost_item_id BIGINT NULL,
    ownership_explanation TEXT NOT NULL,
    identifying_details VARCHAR(1000) NOT NULL,
    status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    admin_notes VARCHAR(1000) NULL,
    reviewed_by BIGINT NULL,
    reviewed_at DATETIME NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uk_claims_code UNIQUE (claim_code),
    CONSTRAINT fk_claims_item FOREIGN KEY (item_id) REFERENCES items(id) ON DELETE CASCADE,
    CONSTRAINT fk_claims_claimant FOREIGN KEY (claimant_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_claims_lost_item FOREIGN KEY (lost_item_id) REFERENCES items(id) ON DELETE SET NULL,
    CONSTRAINT fk_claims_reviewer FOREIGN KEY (reviewed_by) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_claims_status (status)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 6. NOTIFICATIONS TABLE
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(150) NOT NULL,
    message VARCHAR(600) NOT NULL,
    type VARCHAR(30) NOT NULL DEFAULT 'SYSTEM',
    related_url VARCHAR(255) NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_notifications_user_read (user_id, is_read)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 7. ACTIVITY LOGS TABLE
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS activity_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL,
    action_type VARCHAR(60) NOT NULL,
    entity_type VARCHAR(60) NULL,
    entity_id BIGINT NULL,
    description VARCHAR(500) NOT NULL,
    ip_address VARCHAR(60) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_activity_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_activity_created (created_at)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- SAMPLE CATEGORIES (11 Campus Categories)
-- ----------------------------------------------------------------------------
INSERT IGNORE INTO categories (name, slug, icon_class, description, color_accent, default_image, active, display_order) VALUES
('ID Card', 'id-card', 'bi-person-badge-fill', 'Student ID cards, library passes, and lab access badges', '#06b6d4', '/images/items/id-card.svg', TRUE, 1),
('Mobile Phone', 'mobile-phone', 'bi-phone-fill', 'Smartphones, feature phones, and protective cases', '#3b82f6', '/images/items/mobile-phone.svg', TRUE, 2),
('Laptop', 'laptop', 'bi-laptop-fill', 'Laptops, tablets, chargers, and sleeves', '#8b5cf6', '/images/items/laptop.svg', TRUE, 3),
('Books', 'books', 'bi-book-half', 'Textbooks, lab manuals, notebooks, and planners', '#22d3ee', '/images/items/books.svg', TRUE, 4),
('Wallet', 'wallet', 'bi-wallet2', 'Leather wallets, cardholders, and coin pouches', '#6366f1', '/images/items/wallet.svg', TRUE, 5),
('Keys', 'keys', 'bi-key-fill', 'Hostel keys, bike keys, keychains, and fobs', '#0ea5e9', '/images/items/keys.svg', TRUE, 6),
('Earphones', 'earphones', 'bi-earbuds', 'Wireless earbuds, AirPods, and headphones', '#a855f7', '/images/items/earphones.svg', TRUE, 7),
('Bags', 'bags', 'bi-backpack2-fill', 'Backpacks, messenger bags, and laptop totes', '#2563eb', '/images/items/bags.svg', TRUE, 8),
('Watches', 'watches', 'bi-smartwatch', 'Smartwatches, fitness bands, and analog watches', '#14b8a6', '/images/items/watches.svg', TRUE, 9),
('Documents', 'documents', 'bi-file-earmark-text-fill', 'Certificates, admit cards, folders, and transcripts', '#38bdf8', '/images/items/documents.svg', TRUE, 10),
('Other Items', 'other-items', 'bi-box-seam-fill', 'Calculators, water bottles, umbrellas, and accessories', '#94a3b8', '/images/items/other-items.svg', TRUE, 11);

-- Note: Sample users (Admin & Students), sample lost/found items, claims,
-- notifications, and activity logs are automatically seeded on application startup
-- via DataSeeder with BCrypt-hashed passwords so login credentials work immediately.
