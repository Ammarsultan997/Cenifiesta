# Analysis: Database schema (Figure 4) vs report text and web application

This document checks (1) whether the database schema diagram (Figure 4) matches the report’s “Database scheme” section, and (2) whether the schema matches the CineFiesta web application’s database (as implemented by the JPA entities and any migrations).

---

## 1. Database schema diagram vs report text

### 1.1 Poster storage (movie_poster and film_posters)

| Report statement | Diagram | Match? |
|------------------|---------|--------|
| One table stores poster image data; one table only links films to posters. | `movie_poster` (poster_id, name, pic, type) and `film_posters` (film_id, poster_id). | ✅ Yes |
| movie_poster: identifier, name, type, binary image data. | poster_id (BIGINT PK), name, pic (MEDIUMBLOB), type. | ✅ Yes |
| film_posters: association table, no image data; film_id and poster_id; many-to-many film ↔ movie_poster. | film_posters has only film_id and poster_id (composite PK, FKs); links film and movie_poster. | ✅ Yes |

### 1.2 List of tables

The report lists 13 tables. The diagram includes all of them plus `hibernate_sequence` (implementation detail). All 13 are present with correct roles. ✅

### 1.3 Table attributes and types

Comparison of report vs diagram for each table shows alignment:

- **branch:** branch_id (INT PK), branch_name, address — match.
- **salle:** salle_id (INT PK), salle_name, total_seats, branch_id (FK) — match.
- **seat:** seat_id (INT PK), seat_number, order_id (FK), salle_id (FK), reserved_at, reserved_by_user_name, seat_state, col_index, row_index — match (diagram shows these; report notes seat_state only, no redundant is_booked).
- **film:** film_id (INT PK), movie_name, genre, director, actors, language, description, duration — match.
- **movie_tickets:** ticket_id (INT PK), actual_price, discounted_price, show_time, salle_id (FK), film_id (FK) — match.
- **movie_poster:** poster_id (BIGINT PK), name, pic (MEDIUMBLOB), type — match.
- **film_posters:** film_id, poster_id (composite PK, FKs) — match.
- **users:** user_name (PK), full_name, userpassword, enabled — match.
- **role:** role_name (PK), role_description — match.
- **user_role:** user_id, role_id (composite PK, FKs) — match.
- **cart:** cart_id (INT PK), movie_ticket_ticket_id (FK), user_user_name (FK) — match.
- **order_detail:** order_id (INT PK), order_alternate_number, order_amount, order_contact_number, order_full_address, order_fullname, order_status, transaction_id, movie_ticket_ticket_id (FK), user_user_name (FK), qr_code_image_base64, order_date — match.
- **payment:** payment_id (INT PK), order_id (FK), amount, payment_status, transaction_id, payment_method, payment_date, created_at — match.

### 1.4 Relationships (One-to-Many, Many-to-One, Many-to-Many)

All relationships described in the report are represented in the diagram with correct cardinalities and foreign keys:

- branch ↔ salle, salle ↔ seat, salle ↔ movie_tickets, film ↔ movie_tickets, film ↔ film_posters, movie_poster ↔ film_posters (many-to-many film–movie_poster).
- order_detail ↔ seat (order_id), order_detail ↔ payment, movie_tickets ↔ order_detail, users ↔ order_detail, users ↔ cart, movie_tickets ↔ cart, users ↔ user_role, role ↔ user_role (many-to-many users–role).

**Conclusion:** The report text and the database schema diagram (Figure 4) are consistent. Tables, attributes, types, and relationships match.

---

## 2. Database schema vs web application

The application uses JPA entities and, where relevant, migrations. The following compares the report/diagram to the actual implementation.

### 2.1 Tables and entities

| Report/Diagram table | Application entity / table | Match? |
|----------------------|----------------------------|--------|
| branch | Branch (default table `branch`) | ✅ Yes |
| salle | Salle (default `salle`), branch_id FK | ✅ Yes |
| seat | Seat (default `seat`), salle_id FK | ✅ Yes (see 2.3 for order_id) |
| film | Film @Table(name = "film") | ✅ Yes |
| movie_tickets | MovieTickets @Table(name = "movie_tickets"), film_id, salle_id | ✅ Yes |
| movie_poster | Posters @Table(name = "movie_poster"), posterId (long), name, type, pic (byte[]) | ✅ Yes |
| film_posters | Join table from Film @JoinTable(name = "film_posters") | ✅ Yes |
| users | User @Table(name = "users") | ✅ Yes |
| role | Role (default `role`) | ✅ Yes |
| user_role | User @JoinTable(name = "USER_ROLE", USER_ID, ROLE_ID) | ⚠️ Name/case (see 2.2) |
| cart | Cart (default `cart`), movieTicket, user (→ movie_ticket_ticket_id, user_user_name) | ✅ Yes |
| order_detail | OrderDetail (default `order_detail`), movieTicket, user, transactionId, qrCodeImageBase64, orderDate, etc. | ✅ Yes |
| payment | Payment @Table(name = "payment"), order_id FK, amount, payment_status, transaction_id, payment_method, payment_date, created_at | ✅ Yes |

### 2.2 user_role table name and column case

- **Report/diagram:** table `user_role`, columns `user_id`, `role_id` (lowercase).
- **Application:** `User` entity uses `@JoinTable(name = "USER_ROLE", joinColumns = @JoinColumn(name = "USER_ID"), inverseJoinColumns = @JoinColumn(name = "ROLE_ID"))`.

So the logical schema is the same (association table between users and role with two FKs). The only possible difference is table/column naming (USER_ROLE vs user_role, USER_ID vs user_id) depending on the database’s naming strategy (e.g. Hibernate’s default or a physical-naming strategy). If the DB stores them in lowercase, the diagram and report match the actual schema. ✅ (or ⚠️ naming only)

### 2.3 Order–seat relationship: report/diagram vs application

- **Report and diagram:** `seat` has an `order_id` column (FK to `order_detail.order_id`). One order_detail can be associated with many seats; many seats can be part of one order.
- **Application:** The relationship is implemented as a **join table**:
  - `OrderDetail` has `@ManyToMany` with `@JoinTable(name = "order_detail_seats", joinColumns = @JoinColumn(name = "order_id"), inverseJoinColumns = @JoinColumn(name = "seat_id"))`.
  - The `Seat` entity has **no** `order_id` field.
  - A migration (`OrderSeatMigrationRunner`) was used to move data from `seat.order_id` into `order_detail_seats`; the current design is that the seat table no longer has `order_id`.

So:

- **Semantically:** Report, diagram, and application all model “one order has many seats” and “many seats can belong to one order.” ✅
- **Structurally:** Report and Figure 4 show `seat.order_id`; the application uses table `order_detail_seats (order_id, seat_id)` and no `order_id` on `seat`. This is a **structural difference** (FK on seat vs join table); behaviour is the same.

### 2.4 Other attributes and types

- **Seat:** Application has `seatState`, `reservedAt`, `reservedByUserName`, `rowIndex`, `colIndex`, `salle_id`; no `is_booked` (report correctly states 3NF, seat_state only). ✅
- **Payment:** Application has all reported columns including `created_at` (NOT NULL). ✅
- **Posters:** `pic` is `byte[]` with `@Column(length = 5000000)`; in MySQL this typically maps to a BLOB type (e.g. MEDIUMBLOB as in the report). ✅
- **order_detail:** Application uses `orderFullname`, `orderFullAddress`, etc.; JPA maps these to snake_case columns (order_fullname, order_full_address, …) as in the report. ✅

### 2.5 hibernate_sequence

The diagram includes `hibernate_sequence` (next_val). This is used by Hibernate for ID generation and is an implementation detail; it does not conflict with the report’s logical schema. ✅

---

## 3. Summary

| Comparison | Result |
|------------|--------|
| **Database schema diagram (Figure 4) vs report text** | **Match.** All 13 tables, attributes, types, and relationships (one-to-many, many-to-one, many-to-many) described in the report are represented correctly in the diagram. Poster storage (movie_poster + film_posters) and the film–movie_poster many-to-many are aligned. |
| **Database schema vs application** | **Largely match.** All tables and relationships exist in the application. The only structural difference is the order–seat relationship: the report and diagram show `seat.order_id`, while the application uses the join table `order_detail_seats (order_id, seat_id)` and no `order_id` on `seat`. Semantically (one order, many seats) they are the same. Optional minor difference: user_role table/column naming (USER_ROLE / USER_ID / ROLE_ID vs user_role / user_id / role_id) depending on DB naming. |

**Conclusion:** Figure 4 and the report’s “Database scheme” section are consistent. The application’s database matches that schema in substance; the only structural difference is the use of `order_detail_seats` instead of `seat.order_id` for the order–seat relationship.
