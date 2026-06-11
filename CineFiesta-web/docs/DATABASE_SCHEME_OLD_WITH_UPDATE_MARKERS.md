# Database scheme – OLD TEXT WITH UPDATE MARKERS

Use this file as a checklist. Where you see **← UPDATE** or **← ADD**, change or add the text as indicated. Then replace the corresponding section in your main report with the updated version.

---

## Database scheme

The database has one table that stores poster image data and one table that only links films to those posters. The table movie_poster holds the actual poster images (one row per image: identifier, name, type, and binary image data). The table film_posters is an association table: it has no image data, only film_id and poster_id, and it implements the many-to-many relationship between film and movie_poster (one film can have several posters; the same poster row could in principle be linked to more than one film). So there is a single poster-storage table (movie_poster); film_posters is the link table.

The tables in the database are:
- the "branch" table;
- the "cart" table;
- the "film" table;
- the "movie_poster" table;
- the "film_posters" table;
- the "movie_tickets" table;
- the "order_detail" table;
- the "payment" table;
- the "role" table;
- the "salle" table;
- the "seat" table;
- **← ADD:** the "order_detail_seats" table (join table linking order_detail and seat);
- the "user_role" table; **← UPDATE:** add: (or USER_ROLE, depending on database naming)
- the "users" table.

The relationships between the tables can be classified as follows.

**1. One-to-Many**
- branch to salle: One branch can have many salles, linked by branch_id.
- salle to seat: One salle can have many seats, linked by salle_id.
- salle to movie_tickets: One salle can be associated with many movie_tickets (showtimes), linked by salle_id.
- film to movie_tickets: One film can have many movie_tickets (showtimes), linked by film_id.
- film to film_posters: One film can have many rows in film_posters (each row links that film to one poster), linked by film_id.
- movie_poster to film_posters: One movie_poster row can appear in many film_posters rows (one poster linked to several films), linked by poster_id.
- **← UPDATE:** order_detail to seat: One order_detail can be associated with many seats, **linked via the join table order_detail_seats (order_id, seat_id).** *(Replace: "linked by order_id".)*
- order_detail to payment: One order_detail can have many payment records (e.g. one Pending, then Completed; or refunds), linked by order_id.
- movie_tickets to order_detail: One movie_ticket can be referenced by many orders, linked by movie_ticket_ticket_id.
- users to order_detail: One user can have many orders, linked by user_user_name.
- users to cart: One user can have many cart entries, linked by user_user_name.
- movie_tickets to cart: One movie_ticket can appear in many cart entries, linked by movie_ticket_ticket_id.
- users to user_role: One user can have multiple role assignments, linked by user_id.
- role to user_role: One role can be assigned to many users, linked by role_id.

**2. Many-to-One**
- salle to branch: Many salles belong to one branch, linked by branch_id.
- seat to salle: Many seats belong to one salle, linked by salle_id.
- **← UPDATE:** seat to order_detail: Many seats can be part of one order, **linked via the join table order_detail_seats (seat_id, order_id).** *(Replace: "linked by order_id".)*
- payment to order_detail: Many payment records can belong to one order, linked by order_id.
- movie_tickets to salle: Many movie_tickets reference one salle, linked by salle_id.
- movie_tickets to film: Many movie_tickets reference one film, linked by film_id.
- order_detail to movie_tickets: Many orders can reference one movie_ticket, linked by movie_ticket_ticket_id.
- order_detail to users: Many orders belong to one user, linked by user_user_name.
- cart to movie_tickets: Many cart entries can reference one movie_ticket, linked by movie_ticket_ticket_id.
- cart to users: Many cart entries belong to one user, linked by user_user_name.
- film_posters to film: Many film_posters rows reference one film, linked by film_id.
- film_posters to movie_poster: Many film_posters rows reference one poster, linked by poster_id.
- user_role to users: Many user_role entries reference one user, linked by user_id.
- user_role to role: Many user_role entries reference one role, linked by role_id.

**3. Many-to-Many**
- film to movie_poster: Films and poster images are related in a many-to-many way. The association table film_posters holds the pairs (film_id, poster_id); it does not store any poster data.

---

## Tables and attributes (see Figure X for the database schema)

The branch table:
- branch_id: INT, NOT NULL, PRIMARY KEY;
- branch_name: VARCHAR(255), DEFAULT NULL;
- address: VARCHAR(255), DEFAULT NULL.

The cart table:
- cart_id: INT, NOT NULL, PRIMARY KEY;
- movie_ticket_ticket_id: INT, DEFAULT NULL, FOREIGN KEY to movie_tickets.ticket_id;
- user_user_name: VARCHAR(255), DEFAULT NULL, FOREIGN KEY to users.user_name.

The film table:
- film_id: INT, NOT NULL, PRIMARY KEY;
- movie_name: VARCHAR(255), DEFAULT NULL;
- genre: VARCHAR(255), DEFAULT NULL;
- director: VARCHAR(255), DEFAULT NULL;
- actors: VARCHAR(255), DEFAULT NULL;
- language: VARCHAR(255), DEFAULT NULL;
- description: VARCHAR(255), DEFAULT NULL;
- duration: VARCHAR(255), DEFAULT NULL.

The movie_poster table:
- poster_id: BIGINT, NOT NULL, PRIMARY KEY;
- name: VARCHAR(255), DEFAULT NULL;
- pic: MEDIUMBLOB, DEFAULT NULL;
- type: VARCHAR(255), DEFAULT NULL.

The film_posters table:
- film_id: INT, NOT NULL, part of composite PRIMARY KEY, FOREIGN KEY to film.film_id;
- poster_id: BIGINT, NOT NULL, part of composite PRIMARY KEY, FOREIGN KEY to movie_poster.poster_id.

The movie_tickets table:
- ticket_id: INT, NOT NULL, PRIMARY KEY;
- actual_price: DOUBLE, NOT NULL;
- discounted_price: DOUBLE, NOT NULL;
- show_time: DATETIME, DEFAULT NULL;
- salle_id: INT, DEFAULT NULL, FOREIGN KEY to salle.salle_id;
- film_id: INT, DEFAULT NULL, FOREIGN KEY to film.film_id.

The order_detail table:
- order_id: INT, NOT NULL, PRIMARY KEY;
- order_alternate_number: VARCHAR(255), DEFAULT NULL;
- order_amount: DOUBLE, NOT NULL;
- order_contact_number: VARCHAR(255), DEFAULT NULL;
- order_full_address: VARCHAR(255), DEFAULT NULL;
- order_fullname: VARCHAR(255), DEFAULT NULL;
- order_status: VARCHAR(255), DEFAULT NULL;
- transaction_id: VARCHAR(255), DEFAULT NULL;
- movie_ticket_ticket_id: INT, DEFAULT NULL, FOREIGN KEY to movie_tickets.ticket_id;
- user_user_name: VARCHAR(255), DEFAULT NULL, FOREIGN KEY to users.user_name;
- qr_code_image_base64: LONGTEXT, DEFAULT NULL;
- order_date: DATETIME, DEFAULT NULL.

The payment table:
- payment_id: INT, NOT NULL, PRIMARY KEY;
- order_id: INT, NOT NULL, FOREIGN KEY to order_detail.order_id;
- amount: DOUBLE, DEFAULT NULL;
- payment_status: VARCHAR(50), DEFAULT NULL (e.g. Pending, Completed, Failed, Refunded);
- transaction_id: VARCHAR(255), DEFAULT NULL;
- payment_method: VARCHAR(50), DEFAULT NULL (e.g. MOCK, CARD, PAYPAL);
- payment_date: DATETIME, DEFAULT NULL;
- created_at: DATETIME, NOT NULL.

The role table:
- role_name: VARCHAR(255), NOT NULL, PRIMARY KEY;
- role_description: VARCHAR(255), DEFAULT NULL.

The salle table:
- salle_id: INT, NOT NULL, PRIMARY KEY;
- salle_name: VARCHAR(255), DEFAULT NULL;
- total_seats: INT, NOT NULL;
- branch_id: INT, DEFAULT NULL, FOREIGN KEY to branch.branch_id.

The seat table: **← UPDATE:** Add note: (3NF-compliant; booking state is represented only by seat_state; no redundant is_booked column; **no order_id—order–seat link is in order_detail_seats**).
- seat_id: INT, NOT NULL, PRIMARY KEY;
- seat_number: VARCHAR(255), DEFAULT NULL;
- **← REMOVE** order_id: INT, DEFAULT NULL, FOREIGN KEY to order_detail.order_id;
- salle_id: INT, DEFAULT NULL, FOREIGN KEY to salle.salle_id;
- reserved_at: DATETIME, DEFAULT NULL;
- reserved_by_user_name: VARCHAR(255), DEFAULT NULL;
- seat_state: VARCHAR(255), DEFAULT NULL (e.g. AVAILABLE, RESERVED, BOOKED; booked status is derived from this only);
- col_index: INT, DEFAULT NULL;
- row_index: INT, DEFAULT NULL.

**← ADD (new table):** The order_detail_seats table (join table; links order_detail and seat; one order has many seats):
- order_id: INT, NOT NULL, part of composite PRIMARY KEY, FOREIGN KEY to order_detail.order_id;
- seat_id: INT, NOT NULL, part of composite PRIMARY KEY, FOREIGN KEY to seat.seat_id.

The user_role table: **← UPDATE (optional):** Add: (or USER_ROLE, depending on database naming)
- user_id: VARCHAR(255), NOT NULL, part of composite PRIMARY KEY, FOREIGN KEY to users.user_name;
- role_id: VARCHAR(255), NOT NULL, part of composite PRIMARY KEY, FOREIGN KEY to role.role_name.

The users table:
- user_name: VARCHAR(255), NOT NULL, PRIMARY KEY;
- full_name: VARCHAR(255), DEFAULT NULL;
- userpassword: VARCHAR(255), DEFAULT NULL;
- enabled: BIT(1), NOT NULL.

---

The figure 4 – Database schema of the system
