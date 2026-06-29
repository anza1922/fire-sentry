-- Migration v2.0: fitur lanjutan Fire Sentry
USE fire_sentry;

-- Kolom tambahan fire_reports
ALTER TABLE fire_reports
    ADD COLUMN IF NOT EXISTS latitude DECIMAL(10, 7) NULL,
    ADD COLUMN IF NOT EXISTS longitude DECIMAL(10, 7) NULL,
    ADD COLUMN IF NOT EXISTS photo_path VARCHAR(500) NULL,
    ADD COLUMN IF NOT EXISTS status_updated_at DATETIME NULL,
    ADD COLUMN IF NOT EXISTS verified_at DATETIME NULL,
    ADD COLUMN IF NOT EXISTS verified_by INT NULL,
    ADD COLUMN IF NOT EXISTS resolved_at DATETIME NULL,
    ADD COLUMN IF NOT EXISTS resolved_by INT NULL;

-- Kolom tambahan users
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS language VARCHAR(10) DEFAULT 'id',
    ADD COLUMN IF NOT EXISTS last_login_at DATETIME NULL;

-- Tabel audit_logs
CREATE TABLE IF NOT EXISTS audit_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NULL,
    username VARCHAR(50) NOT NULL,
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(50) NULL,
    entity_id INT NULL,
    details TEXT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_audit_logs_created ON audit_logs(created_at DESC);

-- Tabel settings
CREATE TABLE IF NOT EXISTS settings (
    setting_key VARCHAR(100) PRIMARY KEY,
    setting_value TEXT NOT NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

INSERT IGNORE INTO settings (setting_key, setting_value) VALUES
    ('language', 'id'),
    ('dark_mode', 'false'),
    ('api_key', '');

-- Tabel api_keys
CREATE TABLE IF NOT EXISTS api_keys (
    id INT AUTO_INCREMENT PRIMARY KEY,
    api_key VARCHAR(64) NOT NULL UNIQUE,
    key_name VARCHAR(100) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
