# Enterprise Inventory & Loss-Prevention System

A full-stack **Inventory Management & Loss-Prevention System** built with **Java 21, Spring Boot, Spring Security, Spring Data JPA, and MySQL**. Designed around real-world pharmaceutical supply chain operations, the application replaces flat stock counters with batch-level **FEFO (First-Expired, First-Out)** allocation, an immutable audit ledger, cost-based shrinkage reconciliation, and concurrency-safe checkout locking.

---

## Core Engineering & Domain Features

- **FEFO (First-Expired, First-Out) Dispatch Engine:** Tracks inventory by batch number, unit cost price, and expiry date. Custom JPQL queries automatically exclude expired batches and deduct stock from the earliest-expiring valid batch first.
- **Immutable Append-Only Stock Ledger:** Every stock movement (`PURCHASE`, `SALE`, `DAMAGED`, `AUDIT_LOSS`, `AUDIT_GAIN`) inserts a permanent, traceable record linked to its exact SKU and batch.
- **Optimistic Concurrency Locking (`@Version`):** Prevents race conditions and negative stock when simultaneous orders target the same batch, verified via a multi-threaded **JUnit 5** (`CountDownLatch`) test.
- **Physical vs. System Shrinkage Reconciliation:** Compares physical shelf counts against live system totals, reconciles batch quantities, computes shrinkage percentage, and calculates financial loss using **actual batch cost price** rather than retail price.
- **Automated Reorder Point (ROP) Alerts:** Dynamically flags low-stock SKUs whenever current valid stock drops to or below:
  $$\text{Reorder Point} = (\text{Average Daily Sales} \times \text{Supplier Lead Time}) + \text{Safety Stock}$$
- **Pareto ABC Inventory Classification:** Ranks all SKUs by annual consumption value ($\text{Unit Price} \times \text{Average Daily Sales} \times 365$) into **Class A** (top 80% cumulative value), **Class B** (next 15%), and **Class C** (bottom 5%).
- **Scheduled 30-Day Expiry Scanner:** Background `@Scheduled` cron job (`0 0 8 * * *`) plus a live REST endpoint flagging near-expiry batches and stock value at risk.
- **Role-Based Access Control (RBAC):** Spring Security with BCrypt password hashing enforcing permissions across `WAREHOUSE_STAFF`, `INVENTORY_ANALYST`, and `ADMIN` roles.
- **Executive Dashboard & CSV Export:** Vanilla JavaScript, HTML5/CSS3, and **Chart.js** dashboard featuring live KPIs, ABC doughnut visualization, batch/ledger traceability inspector, and one-click CSV reporting.

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **Backend** | Java 21, Spring Boot 4.2.0, Spring Web, Spring Data JPA, Spring Security, Jakarta Validation |
| **Database** | MySQL 8.0 (5 normalized tables, foreign keys, composite FEFO index) |
| **Frontend** | HTML5, CSS3, Vanilla JavaScript (ES6 Fetch API), Chart.js |
| **Testing & Build** | JUnit 5, Maven (`mvnw`), Git |

---

## Database Schema

1. **`users`** — Stores usernames, BCrypt password hashes, and RBAC roles (`WAREHOUSE_STAFF`, `INVENTORY_ANALYST`, `ADMIN`).
2. **`products`** — Master SKU catalog with pricing, daily sales velocity, supplier lead time, safety stock, and ABC class.
3. **`batches`** — Batch-level stock quantities, unit cost prices, expiry dates, and JPA `@Version` optimistic lock column.
4. **`stock_ledger`** — Immutable audit trail of every inventory movement (`PURCHASE`, `SALE`, `DAMAGED`, `AUDIT_LOSS`, `AUDIT_GAIN`).
5. **`audit_records`** — Historical log of physical cycle counts, variances, and cost-valued shrinkage losses.

---

## REST API Reference

| Method | Endpoint | Allowed Roles | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/auth/me` | Authenticated | Returns current logged-in username and role |
| `POST` | `/api/products` | `ADMIN` | Register a new SKU with ROP parameters |
| `GET` | `/api/products` | All Roles | List all SKUs with live stock and ROP alert status |
| `GET` | `/api/products/{id}` | All Roles | Fetch single SKU details and ROP status |
| `POST` | `/api/inventory/receive` | `WAREHOUSE_STAFF`, `ADMIN` | Receive a new supplier batch and log `PURCHASE` |
| `POST` | `/api/inventory/dispatch` | `WAREHOUSE_STAFF`, `ADMIN` | Execute FEFO stock deduction (`SALE` or `DAMAGED`) |
| `GET` | `/api/inventory/products/{id}/batches` | All Roles | View all batches for a SKU sorted by expiry date |
| `GET` | `/api/inventory/products/{id}/ledger` | All Roles | View immutable stock movement history for a SKU |
| `POST` | `/api/audits` | `INVENTORY_ANALYST`, `ADMIN` | Reconcile physical shelf count and calculate shrinkage loss |
| `GET` | `/api/audits/products/{id}` | All Roles | Retrieve historical shrinkage audit reports for a SKU |
| `GET` | `/api/alerts/expiring?days=30` | All Roles | List batches expiring within the specified window |
| `GET` | `/api/analytics/dashboard` | All Roles | Fetch executive KPIs, shrinkage totals, and ABC counts |
| `POST` | `/api/analytics/recalculate-abc` | `INVENTORY_ANALYST`, `ADMIN` | Re-rank all SKUs using Pareto 80/15/5 annual value rules |

---

## Local Setup & Running

### 1. Prerequisites
- Java 21 JDK
- MySQL 8.0+
- Maven (or included `./mvnw` wrapper)

### 2. Configure MySQL
Create the database in MySQL:
```sql
CREATE DATABASE enterprise_inventory;
