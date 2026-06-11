# CineFiesta – Features Report

## Summary of Changes vs. Original Web App

This document lists the main differences and new features in the current CineFiesta application compared to the original capstone starter web app.

---

## 1. Data Model & Backend

### 1.1 Distinct Films vs. Showtimes

- **Before:** Movie metadata (name, genre, director, description, actors, language) and posters were stored on every **movie_ticket** row. “Total Movies” in admin reflected the number of showtimes (e.g. 1050), not distinct films.
- **After:**
  - New **Film** entity: one row per distinct movie (filmId, movieName, genre, director, actors, language, description, **duration**).
  - **MovieTickets** represent **showtimes only**: film_id, salle_id, actual_price, discounted_price, show_time. Movie name and poster come from the linked **Film** (delegation).
  - Posters are linked to **Film** via **film_posters** (many-to-many). One set of posters per film.

### 1.2 Film Duration

- **New:** Film has a **duration** field (e.g. "2h 10m"). Shown on film detail, movies list, and admin film form.

### 1.3 Past Showtimes Filtered

- **Before:** All showtimes were returned, including ones that had already started.
- **After:** Backend filters out past showtimes in:
  - `getShowtimesByDateRange`
  - `getAllShowtimesOrdered`
  So only future showtimes appear on Home, Movies, and film detail.

### 1.4 Admin “Total Movies” KPI

- **Before:** Counted rows in movie_tickets.
- **After:** Counts distinct **Film** entities (`filmDao.count()`).

### 1.5 Film CRUD & Bulk Showtimes

- **New:** Full CRUD for **Film** (create, read, update, delete) including poster uploads. Endpoints under `/films`.
- **New:** Bulk add showtimes by **filmId** (no multipart; JSON body with filmId, salleId, actualPrice, discountedPrice, showTimes). Single “add ticket” can still create a new film + one showtime (AddTicketRequestDto).

---

## 2. Frontend – Public Pages

### 2.1 Home Page

- **Hero section:** Full-screen hero with background image (cinema scene), overlay text (“Welcome to CineFiesta”, “Your next favourite night out”, tagline), and “Browse movies” CTA.
- **Films carousel:** “Now showing” section with a carousel of all films that have showtimes in the next 30 days (4 per slide, prev/next, auto-advance). Clicking a card goes to film details.
- **Schedule:** Unchanged concept (branch, day, showtimes per film) but:
  - **Add to cart:** Each showtime has both “Book seats” and **“Add to cart”**. Add to cart requires login; success snackbar with “View cart” link.
- **Removed:** Dedicated **Showtimes** page (date range + table of all showtimes). Navigation link and route removed; that flow is covered by Home (schedule) and Movies.

### 2.2 Movies & Film Detail

- **Movies:** List of distinct films (from showtimes in next 30 days) with poster, title, duration, “Plays X times”. Click → film detail.
- **Film detail:** Shows description, genre, director, cast, language, **duration**, “See showtimes & book” (goes to Home filtered by film name).

### 2.3 Cart

- **Before:** Cart page existed but there was no obvious “Add to cart” in the main user flow (only on ticket view details).
- **After:** **Add to cart** on Home (Schedule) next to each showtime. Cart shows items; “Proceed” goes to seat selection for that item.

---

## 3. Frontend – Admin

- **Films:** New **Admin Films** page (`/admin/films`) to list, add, edit, delete films (including posters). “Add showtimes for this film” links to Add Ticket (bulk) with film pre-selected.
- **Add Ticket / Showtimes:**
  - **Single showtime:** Can still create a new film + one showtime (with poster).
  - **Bulk:** Uses a **Film** dropdown (existing films from `/films`). Sends filmId, salleId, prices, showTimes as JSON (no multipart for bulk).
- **Dashboard:** “Total Movies” now shows count of distinct films.
- **Navigation:** “Films” and “Add Ticket / Showtimes” in header/dashboard. Dedicated “Showtimes” (public) link removed; admin “Showtimes” still points to Show All Tickets.

---

## 4. UI/UX (Design System)

- **Global design:** Centralised CSS variables (dark theme: colours, typography, spacing, radii, shadows). Google Fonts (e.g. DM Sans, Outfit).
- **Contrast:** Overrides for Angular Material and Bootstrap so labels, inputs, placeholders, and table text are readable (no white-on-white).
- **Cards & tables:** Dark backgrounds and light text for `.card` and `.table` across the app.
- **Footer:** Multi-section footer (brand, quick links, about, copyright) with correct “Register” link (`/userReg`).
- **Responsive:** Container padding and horizontal scroll for tables on small screens; hero and carousel scale for mobile.

---

## 5. Database & Migration

- **New tables:** `film`, `film_posters` (join). **movie_tickets** has `film_id`; redundant movie columns and `ticket_posters` removed by a one-time migration script (`migrate_drop_redundant_ticket_columns.sql`).
- **Seed:** Seed script inserts distinct films and showtimes by film_id; run backend once (e.g. ddl-auto=update) before running the seed.

---

## 6. Summary Table

| Area           | Old behaviour                          | New behaviour |
|----------------|----------------------------------------|---------------|
| Films          | Metadata on every showtime             | Distinct Film entity; MovieTickets = showtimes only |
| Posters        | Per showtime (ticket_posters)          | Per film (film_posters) |
| Duration       | Not stored                             | Stored on Film, shown in UI |
| Past showtimes | Shown                                  | Filtered out in backend |
| Admin “Movies”| Count of showtimes                     | Count of films |
| Add to cart    | Only from ticket view details          | From Home (Schedule) next to each showtime |
| Showtimes page| Separate page (date range + table)     | Removed; Home + Movies cover the flow |
| Home           | Simple schedule                        | Hero + carousel + schedule; Add to cart on showtimes |
| Admin films    | N/A                                    | CRUD films + posters; bulk showtimes by filmId |
| UI             | Inconsistent contrast                  | Dark theme, design system, readable text |

---

*Report generated for CineFiesta – reflects features and structure as of the current codebase.*

---

## 7. Suggested Features to Make the Logic Solid

These are recommended additions so the cinema app behaves correctly under load, avoids double-booking, and handles edge cases.

### 7.1 Seat Availability per Showtime (Critical)

- **Issue:** Seats are currently loaded by `salleId` only. The same salle is used for many showtimes. Seats must be “available for this **showtime** (ticket)”, not just “in this salle”.
- **Change:** Backend: add an endpoint or parameter like `getSeatsAvailableForShowtime(ticketId)` (or `salleId` + `showTime`) that returns seats not already tied to an order for **that** showtime. Frontend: call it when opening seat selection for a given ticket.
- **Why:** Prevents the same physical seat being sold twice for the same screening.

### 7.2 Cart and Checkout Validation (Showtime Expiry)

- **Issue:** Users can keep items in cart or proceed to checkout even after the showtime has passed.
- **Change:**
  - When loading cart, filter out or mark items whose showtime is in the past; optionally remove them from cart via API.
  - Before “Proceed to checkout” and before “Place order”, validate that the showtime is still in the future; if not, show a clear message and block or redirect.
- **Why:** Avoids placing orders for screenings that have already started.

### 7.3 Seat Reservation Timeout

- **Issue:** Reserved seats stay reserved until payment or cancel. Users can hold seats indefinitely by not completing payment.
- **Change:**
  - Backend: store `reserved_at` (you have it on seat) and enforce a timeout (e.g. 10–15 minutes). A job or on-next-request check releases seats whose reservation has expired.
  - Optionally: frontend shows “Seats held for X minutes” and a countdown; when time is up, refresh and show “Seats released” if backend released them.
- **Why:** Frees seats for other customers and reduces no-shows.

### 7.4 Double-Booking and Concurrency

- **Issue:** Two users can select the same seat; the last one to place order wins, the other gets a generic error.
- **Change:**
  - Backend: when reserving seats or placing order, use DB constraints or optimistic locking (e.g. version on seat or a unique constraint on “showtime + seat”) so only one order can own a seat for a given showtime.
  - Return a clear error (e.g. “One or more seats were just taken”) and let the user refresh and choose again.
- **Why:** Prevents overbooking and gives predictable, fair behaviour.

### 7.5 Order Placement Validation (Quantity vs Seats)

- **Issue:** `orderTicketQuantity` and `seatIds` can theoretically be out of sync.
- **Change:** Backend (and optionally frontend): when placing order, require that `seatIds.length` equals the total quantity for that ticket in `orderTicketQuantity`, and that all `seatIds` belong to the correct salle and are still available for that showtime.
- **Why:** Keeps data consistent and avoids partial or invalid bookings.

### 7.6 Cancel Order Window (Business Rule)

- **Issue:** Cancel is allowed regardless of how close the showtime is.
- **Change:** Backend: when cancelling, check that the order’s showtime is still in the future and, if you want, that it’s at least X hours/minutes away. If not, return a clear error (e.g. “Cancellation not allowed within 1 hour of showtime”).
- **Why:** Aligns with real cinema policies and reduces last-minute no-shows.

### 7.7 Max Seats per Order

- **Issue:** No limit on how many seats one user can book in a single order.
- **Change:** Backend (and optionally frontend): enforce a maximum (e.g. 10 seats per order). Reject place order or add-to-cart if the limit would be exceeded.
- **Why:** Fair access and reduces abuse (e.g. bulk reselling).

### 7.8 Re-validate Seats Before Payment

- **Issue:** Between seat selection and payment, seats could be taken by someone else or released by timeout.
- **Change:** Right before “Place order” (or before showing payment), call an API that checks that all selected seats are still available for this showtime. If not, show a message and send the user back to seat selection.
- **Why:** Fewer failed orders and clearer UX.

### 7.9 Idempotent Payment / Double-Submit Prevention

- **Issue:** User double-clicks “Pay” or refreshes and payment might be applied twice.
- **Change:** Frontend: disable the pay button after first click and show loading. Backend: use an idempotency key (e.g. orderId + client token or idempotency-key header) so that repeating the same payment request does not create duplicate charges or double status update.
- **Why:** Prevents duplicate payments and duplicate “Completed” updates.

### 7.10 Admin: Protect Showtimes with Orders

- **Issue:** Admin could delete or heavily edit a showtime that already has orders, breaking history or seat links.
- **Change:** Backend: when deleting or changing a movie_ticket (showtime), check if any order_detail references it. If yes, either block the operation or only allow safe changes (e.g. no delete, or soft-delete). Frontend: show a warning when the showtime has orders.
- **Why:** Keeps order history and reporting consistent.

---

### Summary Table – Suggested Logic Improvements

| Feature | Purpose |
|--------|--------|
| Seat availability per showtime | Prevent same seat sold twice for same screening |
| Cart/checkout showtime expiry | No orders for past showtimes |
| Reservation timeout | Release abandoned seats after X minutes |
| Concurrency / double-booking guard | One seat = one order per showtime |
| Quantity vs seats validation | Consistent order data |
| Cancel order window | Business rule (e.g. no cancel within 1 h) |
| Max seats per order | Fairness and anti-abuse |
| Re-validate before payment | Fewer failed orders |
| Idempotent payment | No double charge / double status update |
| Admin protect showtimes with orders | Safe admin operations |
