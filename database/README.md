# Database Schema & Seed Scripts (US-02)

- **Engine:** MySQL 8+ / MariaDB (XAMPP compatible)
- **Setup & Seed (idempotent):**
  ```bash
  mysql -u root -p < database/01_schema.sql
  mysql -u root -p < database/02_seed.sql
  mysql -u root -p < database/02_seed.sql
