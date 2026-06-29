-- =========================================================
-- FIRE SENTRY v2.0 - Skema Database SQLite
-- Sistem Pelaporan & Analisis Risiko Kebakaran
-- =========================================================

-- ---------------------------------------------------------
-- Tabel roles
-- ---------------------------------------------------------
CREATE TABLE IF NOT EXISTS roles (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    role_name TEXT NOT NULL UNIQUE
);

INSERT INTO roles (role_name)
SELECT 'ADMIN'
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name = 'ADMIN');

INSERT INTO roles (role_name)
SELECT 'PETUGAS'
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE role_name = 'PETUGAS');

-- ---------------------------------------------------------
-- Tabel users
-- ---------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    password TEXT NOT NULL,
    full_name TEXT NOT NULL,
    role_id INTEGER NOT NULL,
    status TEXT DEFAULT 'AKTIF',
    language TEXT DEFAULT 'id',
    last_login_at TEXT,
    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (role_id) REFERENCES roles(id)
);

-- User admin default (password: admin123 - BCrypt hash)
INSERT INTO users (username, password, full_name, role_id, status)
SELECT 'admin', '$2a$12$y.Rt4Yo6j4rH.xHVa2Rla.HEqyqfTk90fh.xANfO18inek.TM80Qa',
       'Administrator', (SELECT id FROM roles WHERE role_name='ADMIN'), 'AKTIF'
WHERE NOT EXISTS (SELECT 1 FROM users WHERE username = 'admin');

-- ---------------------------------------------------------
-- Tabel fire_reports
-- ---------------------------------------------------------
CREATE TABLE IF NOT EXISTS fire_reports (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    location TEXT NOT NULL,
    report_date TEXT NOT NULL,
    reporter_id INTEGER NOT NULL,
    fire_cause TEXT,
    severity_level TEXT NOT NULL,
    estimated_loss REAL DEFAULT 0,
    description TEXT,
    risk_score INTEGER DEFAULT 0,
    risk_level TEXT,
    status TEXT DEFAULT 'BARU',
    latitude REAL,
    longitude REAL,
    photo_path TEXT,
    status_updated_at TEXT,
    verified_at TEXT,
    verified_by INTEGER,
    resolved_at TEXT,
    resolved_by INTEGER,
    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (reporter_id) REFERENCES users(id)
);

CREATE INDEX IF NOT EXISTS idx_fire_reports_location ON fire_reports(location);

-- ---------------------------------------------------------
-- Tabel audit_logs
-- ---------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_logs (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id INTEGER NULL,
    username TEXT NOT NULL,
    action TEXT NOT NULL,
    entity_type TEXT NULL,
    entity_id INTEGER NULL,
    details TEXT NULL,
    created_at TEXT DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_audit_logs_created ON audit_logs(created_at DESC);

-- ---------------------------------------------------------
-- Tabel settings
-- ---------------------------------------------------------
CREATE TABLE IF NOT EXISTS settings (
    setting_key TEXT PRIMARY KEY,
    setting_value TEXT NOT NULL,
    updated_at TEXT DEFAULT CURRENT_TIMESTAMP
);

INSERT OR IGNORE INTO settings (setting_key, setting_value) VALUES
    ('language', 'id'),
    ('dark_mode', 'false'),
    ('api_key', '');

-- ---------------------------------------------------------
-- Tabel api_keys
-- ---------------------------------------------------------
CREATE TABLE IF NOT EXISTS api_keys (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    api_key TEXT NOT NULL UNIQUE,
    key_name TEXT NOT NULL,
    is_active INTEGER DEFAULT 1,
    created_at TEXT DEFAULT CURRENT_TIMESTAMP
);
