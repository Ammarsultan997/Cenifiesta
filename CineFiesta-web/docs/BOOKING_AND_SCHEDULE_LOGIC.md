# Booking and Schedule Logic – Deep Analysis

This document describes how seat booking works across **3 branches**, **different showtimes**, and **different days**, and how **past showtimes** are handled.

---

## 1. High-Level Model

- **Branch** → has many **Salles** (screens). Each **Salle** has 50 **Seats** (same physical seats for every show in that screen).
- **MovieTickets** = one **showtime**: one **Film** + one **Salle** + one **LocalDateTime** (`showTime`). Each showtime has a unique `ticketId`.
- **OrderDetail** = one order: one **MovieTickets** (one showtime) + one **User** + a **list of Seats** (many-to-many via `order_detail_seats`).
- So: **the same physical seat (e.g. Seat 5 in Salle 1, Branch North) can be in different orders for different showtimes** (e.g. 14:00 and 19:00 on the same day).

---

## 2. Per-Showtime Seat Availability (Backend)

### 2.1 How “booked” is defined

A seat is **booked for a given showtime** if it appears in a **Pending** or **Completed** order for **that showtime** (that `ticketId`). Both statuses block the seat so that:
- No other user can see it as available or reserve it for the same showtime.
- Double-booking (e.g. two users or double-submit for the same seats) is prevented.

- Backend: [SeatService.getSeatsAvailableForShowtime(ticketId)](../CineFiesta-Backend1/src/main/java/com/simplilearn/capstone2/service/SeatService.java)
  - Loads the **MovieTickets** by `ticketId` → gets its **Salle**.
  - Loads **all seats** for that salle.
  - For each seat, sets `availableForShowtime = !isBookedForThisShowtime(seat, ticketId)`.
- **isBookedForThisShowtime(seat, ticketId)**:
  - Finds all **OrderDetail** with `movieTicket.ticketId == ticketId` and `orderStatus` in **("Pending", "Completed")**.
  - Checks whether **any** of those orders’ **seats** list contains this seat (by `seatId`).
  - If yes → seat is **booked for this showtime** → not available for this showtime.
  - If no → seat is **available for this showtime**.

So:

- Seat 5 in Salle 1 can be **booked** for showtime A (ticketId 100) and **available** for showtime B (ticketId 200) in the same Salle 1.
- Bookings in **other branches** (other salles) do **not** affect this salle’s availability.

### 2.2 Reservation (temporary hold)

- User selects seats and clicks “Proceed to checkout” → frontend calls **reserve** (seat IDs + current user).
- Backend: [SeatService.reserveSeats(seatIds, userName)](../CineFiesta-Backend1/src/main/java/com/simplilearn/capstone2/service/SeatService.java)
  - A seat can be reserved if:
    - It is **AVAILABLE**, or
    - It is **RESERVED** and expired (past `reservationTimeoutMinutes`), or
    - It is **RESERVED** by the **same user** (re-reserve to refresh timeout), or
    - It is **BOOKED** for **another showtime** (same physical seat, different screening).
  - Reservation sets: `seatState = RESERVED`, `reservedAt = now`, `reservedByUserName = userName`.
- **Expired reservations** are released automatically every **60 seconds** by [SeatReservationScheduler](../CineFiesta-Backend1/src/main/java/com/simplilearn/capstone2/service/SeatReservationScheduler.java) (`@Scheduled(fixedRate = 60000)`), which calls `SeatService.releaseExpiredReservations()` (uses `app.seat.reservation-timeout-minutes`, default 5).

### 2.3 Placing the order (booking seats for this showtime)

- Backend: [OrderDetailService.placeOrder](../CineFiesta-Backend1/src/main/java/com/simplilearn/capstone2/service/OrderDetailService.java)
  - One order = **one showtime** (one `ticketId`) + list of **seatIds**.
  - Validates: showtime not in the past; seats belong to the showtime’s salle; seats are still **RESERVED** for the current user.
  - **Double-booking safeguard:** Before creating the order, loads all **Pending** and **Completed** orders for this `ticketId` and builds the set of seat IDs already taken. If any requested `seatId` is in that set, throws so the same seat cannot be added to two orders for the same showtime (e.g. double-submit or race).
  - Creates **OrderDetail** with `movieTicket` = that showtime, `user`, and adds the selected **Seats** to `order.seats` (many-to-many).
  - Calls **SeatService.bookSeats(seats, order)**:
    - Adds each seat to `order.getSeats()` (no longer sets a single `order` on the seat).
    - Sets seat state to **AVAILABLE** and clears reserved fields (so the same seat can be reserved/sold for another showtime later).

So: **booking is always per showtime**. The same seat in the same screen can be sold for different showtimes on different days (or same day) because availability is computed per `ticketId` and orders are linked to one `ticketId` each.

---

## 3. Past Showtimes – Automatically Excluded from Schedule

### 3.1 Backend

- **GET /showtimes**
  - If `from` and `to` (dates) are provided: [MovieTicketService.getShowtimesByDateRange(from, to)](../CineFiesta-Backend1/src/main/java/com/simplilearn/capstone2/service/MovieTicketService.java)
    - Uses `MovieTicketDao.findByShowTimeBetweenOrderByShowTimeAsc(from, to)`.
    - Then **filters** with `.filter(t -> t.getShowTime().isAfter(now))` → only **future** showtimes in that range are returned.
  - If `from`/`to` are not provided: [MovieTicketService.getAllShowtimesOrdered()](../CineFiesta-Backend1/src/main/java/com/simplilearn/capstone2/service/MovieTicketService.java)
    - Loads all showtimes ordered by time, then **filters** with `.filter(t -> t.getShowTime().isAfter(now))` → only **future** showtimes.

So: **past showtimes are never returned** by the schedule API. They are filtered out on the server using `LocalDateTime.now()`.

### 3.2 Frontend

- **Home – Schedule**
  - [home.component.ts](src/app/home/home.component.ts): user picks a **day** (Today, Tomorrow, or next 5 days). `loadShowtimesForSelectedDate()` calls `getShowtimes(selectedDateStr, selectedDateStr)` (same day for from and to).
  - The backend returns only **future** showtimes for that day; the UI does not do any extra date filtering.
- **Home – Carousel** and **Movies**
  - Use `getShowtimes(fromStr, toStr)` for “next 30 days”. Again, backend returns only future showtimes in that range.

So: **as time passes, showtimes that have already started disappear from the schedule automatically** because every call to `/showtimes` uses the backend’s “only future” filter. No extra cron or frontend logic is required for hiding past showtimes in the schedule.

---

## 4. End-to-End Booking Flow (with 3 branches and different days)

1. **Schedule (Home)**
   - User selects **date** (e.g. Tomorrow) and optionally **branch** (All or Branch North/Central/South).
   - Frontend: `getShowtimes(selectedDateStr, selectedDateStr)` → backend returns **future** showtimes for that day only.
   - Branch filter is applied **client-side**: `tickets.filter(t => t.salle?.branch?.branchId === selectedBranchId)`.
   - Each row is a **film**; each showtime shows **time, price, branch/screen**, and “Book seats” / “Add to cart”.

2. **Book seats (one showtime)**
   - User clicks “Book seats” for a showtime → navigates to **/seat-selection?ticketId=9589** (that showtime’s id).

3. **Seat selection**
   - Frontend: `getSeatsAvailableForShowtime(ticketId)` → backend returns all seats of that showtime’s **salle**, with `availableForShowtime` set per seat (based only on “Completed orders for **this** ticketId”).
   - User selects seats → “Proceed to checkout” → **reserve** those seats (with current user) → then navigate to **/buyTicket** with `ticketId` and `seatIds` (and `isSingleTicketCheckout=true` or from cart).

4. **Checkout**
   - **getTicketDetails(isSingleTicketCheckout, ticketId)** loads that showtime.
   - User fills form and submits → **validateReservation(ticketId, seatIds)** then **placeOrder** with that `ticketId` and `seatIds`.
   - Order is created: one **OrderDetail** linked to that **MovieTickets** (showtime) and those **Seats** (via `order_detail_seats`). Seat state is set back to AVAILABLE so the same seat can be used for other showtimes.

5. **Different branch / different day**
   - Another showtime (e.g. same film, same salle, different time; or different branch/salle) has a **different** `ticketId`.
   - Availability for that showtime is computed **only** from orders for **that** ticketId. So seats “booked” for the first showtime are still **available** for the second (same physical seat, different screening).

---

## 5. Summary Table

| Question | Answer |
|----------|--------|
| Are seats the same across showtimes? | **Yes.** The same physical seat (e.g. in Salle 1, Branch North) is shared by **all** showtimes that use that salle. |
| Is booking per showtime? | **Yes.** A seat is “booked” only for a **specific** showtime (ticketId). The same seat can be booked for **other** showtimes. |
| Do different branches affect each other? | **No.** Each salle belongs to one branch. Availability is per salle (and per ticketId). Branch A’s bookings do not affect Branch B. |
| Are past showtimes shown in the schedule? | **No.** Backend filters with `showTime.isAfter(now)` for both `getShowtimesByDateRange` and `getAllShowtimesOrdered`. So past showtimes are **never** returned and disappear automatically. |
| Are Pending orders treated as “booked” for a showtime? | **Yes.** A seat in a **Pending** or **Completed** order for a given `ticketId` is not available for that showtime, so double-booking is avoided. |
| How are expired seat reservations cleared? | **Automatically.** `SeatReservationScheduler` runs every 60 seconds and releases seats that have been RESERVED longer than `app.seat.reservation-timeout-minutes` (default 5). |

---

## 6. Key Files Reference

| Logic | Backend | Frontend |
|-------|---------|----------|
| Showtimes (schedule) + past filtered | `MovieTicketService.getShowtimesByDateRange`, `getAllShowtimesOrdered` | `ticket.service.ts` `getShowtimes(from, to)`, `home.component.ts` `loadShowtimesForSelectedDate()` |
| Per-showtime seat availability | `SeatService.getSeatsAvailableForShowtime(ticketId)`, `isBookedForThisShowtime` | `seat-selection.component.ts` → `getSeatsAvailableForShowtime(ticketId)` |
| Reserve / release / validate | `SeatService.reserveSeats`, `releaseSeats`, `validateSeatsForUser` | `seat-selection` → reserve; `buy-ticket` → validate then placeOrder |
| Place order (one showtime + seats) | `OrderDetailService.placeOrder`, `SeatService.bookSeats` | `buy-ticket.component.ts` → `validateReservation` then `placeOrder` |
| Order–seat relationship | `OrderDetail` ↔ `Seat` many-to-many (`order_detail_seats`) | N/A (handled by backend) |
| Expired reservations | `SeatReservationScheduler` (every 60s), `SeatService.releaseExpiredReservations` | N/A |
