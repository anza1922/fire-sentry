# 🔥 Fire Sentry v2.0
**Sistem Pelaporan & Analisis Risiko Kebakaran**

Aplikasi desktop Java (Swing) + MySQL untuk mencatat laporan kejadian kebakaran,
menghitung skor risiko otomatis, notifikasi realtime via Telegram & Email,
analisis area rawan, peta interaktif OpenStreetMap, AI Assistant, dan REST API.

---

## Fitur Utama

| Fitur | ADMIN | PETUGAS |
|---|:---:|:---:|
| Login dengan rate limiter & session timeout | ✓ | ✓ |
| Dashboard statistik + 3 chart interaktif | ✓ | ✓ |
| Lapor kebakaran (foto, GPS auto-geocode) | ✓ | ✓ |
| AI Assistant ARIA (Groq / Llama 3) | ✓ | ✓ |
| Analisis Risiko + Peta OpenStreetMap | ✓ | ✓ |
| Manajemen User | ✓ | — |
| Export CSV / Excel / PDF / HTML (filter tanggal) | ✓ | — |
| Import CSV / Excel | ✓ | — |
| Update status laporan | ✓ | — |
| Notifikasi Telegram & Email (realtime) | ✓ | — |
| REST API + API Key Management | ✓ | — |
| Backup Database | ✓ | — |
| Audit Log | ✓ | — |
| Dark Mode | ✓ | — |
| Laporan Terjadwal Otomatis (harian/mingguan) | ✓ | — |

### Cara Kerja Skor Risiko
Skor 0–100 dari 3 faktor → dipetakan ke kategori:
- **Tingkat keparahan** (Ringan/Sedang/Berat/Sangat Berat) — bobot terbesar (maks 65)
- **Estimasi kerugian** (Rp) — maks 30
- **Frekuensi** kejadian di lokasi yang sama — maks 20

Kategori: `RENDAH` (<30) · `SEDANG` (30–59) · `TINGGI` (60–79) · `SANGAT TINGGI` (≥80)

---

## Prasyarat

- **JDK 17+** — [Download Eclipse Temurin](https://adoptium.net/)
- **MySQL 8.x** — XAMPP / Laragon / MySQL Community
- Maven sudah disertakan di `tools/apache-maven-3.9.16/` (tidak perlu install)

---

## Instalasi & Menjalankan

### 1. Setup Database
```bash
mysql -u root -p < database/schema.sql
```
Atau jalankan isi `database/schema.sql` via phpMyAdmin / MySQL Workbench.

Akan dibuat: database `fire_sentry`, semua tabel, dan 1 akun admin default.

### 2. Konfigurasi Koneksi
Edit `src/main/resources/db.properties`:
```properties
db.url=jdbc:mysql://localhost:3306/fire_sentry?useSSL=false&serverTimezone=Asia/Jakarta
db.username=root
db.password=
```

### 3. Jalankan Aplikasi
**Windows — klik 2x `run.bat`** (otomatis build + jalankan)

Atau manual:
```bash
tools\apache-maven-3.9.16\bin\mvn.cmd clean package -DskipTests
java -jar target\fire-sentry.jar
```

---

## Login Default

| Username | Password | Role |
|---|---|---|
| `admin` | `admin123` | ADMIN |

> Ganti password setelah login pertama via **Pengaturan → Ganti Password**.

---

## Konfigurasi Opsional

### AI Assistant (ARIA)
1. Daftar di [console.groq.com](https://console.groq.com) → buat API key gratis
2. Di aplikasi: **Pengaturan → AI Assistant → masukkan Groq API Key**
3. Konfigurasi disimpan di `~/.fire-sentry/ai.properties`

### Notifikasi Telegram (Realtime)
Notifikasi dikirim **langsung saat laporan kritis (SANGAT TINGGI) disimpan**.

1. Chat `@BotFather` di Telegram → `/newbot` → salin token
2. Kirim pesan ke bot, lalu buka `https://api.telegram.org/bot{TOKEN}/getUpdates` untuk dapat Chat ID
3. Di aplikasi: **Pengaturan → Notifikasi Telegram → isi Token & Chat ID → Test Kirim**

### Notifikasi Email (SMTP)
Di aplikasi: **Pengaturan → Notifikasi Email → isi konfigurasi SMTP**

Untuk Gmail: aktifkan 2FA → buat App Password di myaccount.google.com

---

## REST API

Berjalan otomatis di `http://localhost:8080` (fallback ke 8081, 8082, dll jika port busy).

| Method | Endpoint | Keterangan |
|---|---|---|
| GET | `/api/health` | Status API |
| GET | `/api/reports?page=0&size=20` | Daftar laporan (paginated) |
| GET | `/api/reports/{id}` | Detail laporan |
| POST | `/api/reports` | Buat laporan baru |
| PUT | `/api/reports/{id}/status?status=DIPROSES` | Update status |
| DELETE | `/api/reports/{id}` | Hapus laporan |

**Auth:** `Authorization: Bearer {api_key}` (kelola key di Pengaturan → REST API Key)

---

## Struktur Project

```
fire-sentry/
├── run.bat                          # Jalankan aplikasi (Windows)
├── pom.xml
├── database/
│   ├── schema.sql                   # Skema database lengkap
│   └── migration_v2.sql             # Migrasi dari v1
├── tools/apache-maven-3.9.16/       # Maven bundled
└── src/
    ├── main/
    │   ├── resources/
    │   │   ├── db.properties        # Koneksi database
    │   │   ├── logback.xml          # Konfigurasi logging
    │   │   ├── messages.properties  # Teks UI (Bahasa Indonesia)
    │   │   └── messages_en.properties # Teks UI (English)
    │   └── java/com/firesentry/
    │       ├── Main.java
    │       ├── config/              # AppContext, DatabaseConnection
    │       ├── controller/          # RestApiServer
    │       ├── dao/                 # FireReportDAO, UserDAO, ApiKeyDAO, AuditLogDAO
    │       ├── model/               # FireReport, User, Permission, ReportFilter...
    │       ├── service/             # RiskCalculator, NotificationService,
    │       │                        # TelegramNotificationService, AiAssistantService,
    │       │                        # ExportService, ImportService, BackupService...
    │       ├── util/                # I18n, PasswordUtil
    │       └── view/
    │           ├── LoginFrame.java
    │           ├── MainDashboard.java
    │           ├── ToastNotification.java
    │           ├── panel/           # DashboardPanel, FireReportPanel, MapPanel...
    │           └── theme/           # UITheme (dark mode support)
    └── test/
        └── java/com/firesentry/
            ├── dao/FireReportDAOTest.java  # 16 DAO tests (H2 in-memory)
            ├── model/                       # ReportFilterTest, UserTest
            ├── service/                     # RiskCalculatorTest, LoginRateLimiterTest
            └── util/                        # PasswordUtilTest
```

---

## Konfigurasi Lanjutan

File konfigurasi disimpan di `~/.fire-sentry/` (user home):
- `ai.properties` — Groq API key
- `notifications.properties` — SMTP & Telegram config
- `preferences.properties` — dark mode & preferensi UI

---

## Menjalankan Tests

```bash
tools\apache-maven-3.9.16\bin\mvn.cmd test
```

**43 tests** mencakup: DAO (H2 in-memory), RiskCalculator, LoginRateLimiter, PasswordUtil, User, ReportFilter.

---

## Teknologi

| Komponen | Library |
|---|---|
| UI | Java Swing |
| Database | MySQL 8 + HikariCP 5.1 |
| Password | jBCrypt 0.4 |
| Charts | JFreeChart 1.5.4 |
| Export | Apache POI 5.2.5 (Excel), iText 7.2.6 (PDF) |
| HTTP | Apache HttpClient 4.5 |
| REST API | com.sun.net.httpserver (built-in JDK) |
| JSON | Jackson Databind 2.16 |
| AI | Groq API (Llama 3.1-8B) |
| Peta | Leaflet.js + OpenStreetMap (via JEditorPane) |
| Logging | SLF4J + Logback |
| Tests | JUnit 5 + Mockito + H2 Database |
