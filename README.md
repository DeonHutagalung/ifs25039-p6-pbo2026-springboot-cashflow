# Cashflow — Spring Boot + Vaadin + JDBC PostgreSQL + AI

Studi kasus Praktikum 6 PBO 2026 (Clean Architecture).

## Langkah awal
1. Ganti placeholder `username`: `(sudah diganti ke ifs25039)
2. Buat DB: `CREATE DATABASE pbo2026_cashflow;`
3. Sesuaikan `.env` (DB_*, ROOT_*, SESSION_SECRET, OPENAI_*).
4. `git init -b main`
5. Maven Wrapper (`mvnw`, `mvnw.cmd`, `.mvn/`) tidak disertakan: salin dari proyek Initializr IntelliJ,
   atau jalankan `mvn wrapper:wrapper`.

## Menjalankan
```
.\mvnw.cmd spring-boot:run
.\mvnw.cmd clean package -Pproduction     # JAR produksi
.\mvnw.cmd clean verify                   # tes + Jacoco
.\mvnw.cmd clean verify -Djacoco.minimum=1.00   # cek target 100%
```
Login admin: `ROOT_USERNAME` / `ROOT_PASSWORD` di `.env` (default admin/admin).

## Catatan desain
- `TransactionBoard` dipakai bersama oleh `FinanceView` (milik sendiri) dan `UserTransactionsView` (admin, read-only).
- Cookie `cashflow_uid` ditandatangani HMAC (`SESSION_SECRET`) agar id tidak bisa dipalsukan.
- Adapter AI memakai parser JSON mini sendiri (`SimpleJson`), tidak bergantung versi Jackson.
- Login/Register sinkron (butuh menulis cookie); AI, simpan, dan hapus berjalan async + ProgressBar (`@Push`).
