-- MySQL Table for User Delivery Addresses
-- This table stores delivery addresses for each user account
-- Synced with Firebase Realtime Database: user_delivery_addresses/{uid}

CREATE TABLE IF NOT EXISTS `user_delivery_addresses` (
    `id` INT AUTO_INCREMENT PRIMARY KEY,
    `user_id` INT NOT NULL,
    `user_email` VARCHAR(120) NOT NULL,
    `username` VARCHAR(80) NOT NULL,
    `address_id` VARCHAR(100) NOT NULL,
    `label` VARCHAR(50) NOT NULL COMMENT 'Address label: Home, Office, etc.',
    `municipality` VARCHAR(100) NOT NULL,
    `barangay` VARCHAR(100) NOT NULL,
    `specific_address` TEXT NOT NULL COMMENT 'Street, House No., Building, etc.',
    `is_default` BOOLEAN DEFAULT FALSE,
    `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    `updated_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_user_email` (`user_email`),
    INDEX `idx_address_id` (`address_id`),
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
    UNIQUE KEY `unique_user_address` (`user_id`, `address_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Add indexes for better query performance
CREATE INDEX IF NOT EXISTS `idx_user_default` ON `user_delivery_addresses` (`user_id`, `is_default`);
CREATE INDEX IF NOT EXISTS `idx_user_created` ON `user_delivery_addresses` (`user_id`, `created_at`);

-- Example query to get all delivery addresses for a user
-- SELECT * FROM user_delivery_addresses WHERE user_id = ? ORDER BY is_default DESC, created_at DESC;

-- Example query to get default delivery address for a user
-- SELECT * FROM user_delivery_addresses WHERE user_id = ? AND is_default = TRUE LIMIT 1;


