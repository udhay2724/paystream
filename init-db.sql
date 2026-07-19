cat > ~/paystream/init-db.sql << 'SQLEOF'
-- Create separate schemas for each service

-- Each service only accesses its own schema
CREATE SCHEMA IF NOT EXISTS accounts;
CREATE SCHEMA IF NOT EXISTS payments;
CREATE SCHEMA IF NOT EXISTS transactions;
CREATE SCHEMA IF NOT EXISTS notifications;