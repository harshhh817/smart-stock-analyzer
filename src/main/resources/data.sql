-- =============================================================================
-- Smart Stock Market Analyzer — Sample Data
-- This file is loaded by Spring Boot on startup (spring.sql.init.mode=always)
-- Only runs when the tables are empty to avoid duplicate-key errors.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- Demo Users
-- Password for both users is: Password123!
-- BCrypt hash generated with strength 10:
--   Password123!  →  $2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LnFDqnYHSHS
-- -----------------------------------------------------------------------------
INSERT INTO users (username, email, password, role, created_at)
SELECT 'admin',
       'admin@smartstock.com',
       '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LnFDqnYHSHS',
       'ROLE_ADMIN',
       NOW()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'admin');

INSERT INTO users (username, email, password, role, created_at)
SELECT 'demo',
       'demo@smartstock.com',
       '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LnFDqnYHSHS',
       'ROLE_USER',
       NOW()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'demo');

-- -----------------------------------------------------------------------------
-- Sample Stocks
-- -----------------------------------------------------------------------------
INSERT INTO stocks (symbol, company_name, exchange, current_price, change_percent, last_updated)
SELECT 'AAPL', 'Apple Inc.', 'NASDAQ', 185.50, 1.25, NOW()
WHERE NOT EXISTS (SELECT 1 FROM stocks WHERE symbol = 'AAPL');

INSERT INTO stocks (symbol, company_name, exchange, current_price, change_percent, last_updated)
SELECT 'MSFT', 'Microsoft Corporation', 'NASDAQ', 415.20, 0.85, NOW()
WHERE NOT EXISTS (SELECT 1 FROM stocks WHERE symbol = 'MSFT');

INSERT INTO stocks (symbol, company_name, exchange, current_price, change_percent, last_updated)
SELECT 'GOOGL', 'Alphabet Inc.', 'NASDAQ', 162.80, -0.42, NOW()
WHERE NOT EXISTS (SELECT 1 FROM stocks WHERE symbol = 'GOOGL');

INSERT INTO stocks (symbol, company_name, exchange, current_price, change_percent, last_updated)
SELECT 'TSLA', 'Tesla Inc.', 'NASDAQ', 255.40, 2.10, NOW()
WHERE NOT EXISTS (SELECT 1 FROM stocks WHERE symbol = 'TSLA');

INSERT INTO stocks (symbol, company_name, exchange, current_price, change_percent, last_updated)
SELECT 'AMZN', 'Amazon.com Inc.', 'NASDAQ', 190.70, 1.67, NOW()
WHERE NOT EXISTS (SELECT 1 FROM stocks WHERE symbol = 'AMZN');

INSERT INTO stocks (symbol, company_name, exchange, current_price, change_percent, last_updated)
SELECT 'NVDA', 'NVIDIA Corporation', 'NASDAQ', 875.30, 3.40, NOW()
WHERE NOT EXISTS (SELECT 1 FROM stocks WHERE symbol = 'NVDA');

INSERT INTO stocks (symbol, company_name, exchange, current_price, change_percent, last_updated)
SELECT 'META', 'Meta Platforms Inc.', 'NASDAQ', 505.60, 0.95, NOW()
WHERE NOT EXISTS (SELECT 1 FROM stocks WHERE symbol = 'META');

INSERT INTO stocks (symbol, company_name, exchange, current_price, change_percent, last_updated)
SELECT 'JPM', 'JPMorgan Chase & Co.', 'NYSE', 198.40, -0.18, NOW()
WHERE NOT EXISTS (SELECT 1 FROM stocks WHERE symbol = 'JPM');

INSERT INTO stocks (symbol, company_name, exchange, current_price, change_percent, last_updated)
SELECT 'RELIANCE.NS', 'Reliance Industries Ltd', 'NSE', 2945.00, 0.75, NOW()
WHERE NOT EXISTS (SELECT 1 FROM stocks WHERE symbol = 'RELIANCE.NS');

INSERT INTO stocks (symbol, company_name, exchange, current_price, change_percent, last_updated)
SELECT 'TCS.NS', 'Tata Consultancy Services', 'NSE', 4012.00, -0.30, NOW()
WHERE NOT EXISTS (SELECT 1 FROM stocks WHERE symbol = 'TCS.NS');
