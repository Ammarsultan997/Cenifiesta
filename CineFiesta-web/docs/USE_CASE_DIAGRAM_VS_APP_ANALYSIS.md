# Use Case Diagram vs Application – Analysis Report

This document compares the **CineFiesta use case diagram** (provided) with the **CineFiesta** web application (Angular + Spring Boot) to see how well they match.

---

## Summary

| Category | Result |
|----------|--------|
| **Client use cases** | **Fully matched** – All diagram use cases are implemented. |
| **Admin use cases** | **Mostly matched** – Two items are partial or missing (Copy Showtimes to Weeks, Create New Role / Add Salle UI). |
| **In app but not in diagram** | Login, Register (Client). |

**Verdict:** The application **matches the use case diagram to a high degree**. The main gaps are: one admin feature not implemented (Copy Showtimes to Weeks), and two admin features that exist in the backend but have no or limited UI (Create New Role, Add Salle).

---

## 1. Client (User) Use Cases

| Use case in diagram | In app? | Evidence |
|----------------------|--------|----------|
| **Proceed to Checkout from Cart** | ✅ Yes | Cart → “Proceed to checkout” → seat-selection (with `cartId`); includes seat selection. |
| **Proceed to Checkout Single Ticket** | ✅ Yes | Home “Book seats” → seat-selection → Select Seats → buyTicket. |
| **Select Seats** | ✅ Yes | SeatSelectionComponent; GET `/seats/available-for-showtime/{ticketId}`, POST `/seats/reserve`. |
| **View Cart** | ✅ Yes | Route `/cart`, CartComponent, `getCartDetails()`. |
| **Place Order** | ✅ Yes | BuyTicketComponent, POST `/place/order`. |
| **Pay for Order** | ✅ Yes | Mock payment in buy-ticket; POST `/update/order/{orderId}`; payment-success / payment-cancel / payment-error. |
| **Payment Result Success-Cancel-Error** | ✅ Yes | Routes `payment-success`, `payment-cancel`, `payment-error`. |
| **Cancel Order** | ✅ Yes | My Orders “Cancel Order” → POST `/cancelOrder/{orderId}`. |
| **View My Orders** | ✅ Yes | Route `/myOrder`, `getOrderDetails()`. |
| **View Order Ticket Details** | ✅ Yes | Route `/myOrder/order-ticket-details/:orderId`, OrderTicketDetailsComponent. |
| **Complete Payment from My Orders** | ✅ Yes | “Proceed to Payment” for Pending orders → `/payment?orderId=...`. |
| **View All Movies** | ✅ Yes | Route `/movies`, MoviesComponent, GET `/films`. |
| **View Home and Schedule** | ✅ Yes | Route `/`, HomeComponent; showtimes by date; branch filter. |
| **View Film Details** | ✅ Yes | Route `/movies/film`, FilmDetailComponent (by film name). |
| **View Showtimes** | ✅ Yes | Home schedule; GET `/showtimes` (from/to). |
| **View Ticket Details** | ✅ Yes | Ticket details in schedule; “Book seats” uses ticketId; TicketViewDetailsComponent / resolver. |
| **Add to Cart** | ✅ Yes | Home “Add to cart” → GET `/addToCart/{ticketId}`. |
| **View Branches** | ✅ Yes | GET `/branches`, HomeComponent branch filter. |

**Conclusion:** All Client use cases from the diagram are implemented.

---

## 2. Admin Use Cases

| Use case in diagram | In app? | Evidence |
|----------------------|--------|----------|
| **Add New Ticket and Showtime** | ✅ Yes | Route `addNewTicket`, POST `/movieticket/add`; film + salle + date/time + price. |
| **View All Salles** | ✅ Yes | Add New Ticket uses salle list; GET `/salle/all`; screens grouped by branch. |
| **Create Bulk Showtimes** | ✅ Yes | Add New Ticket: bulk date/time list; POST `/admin/movieticket/bulk`. |
| **Copy Showtimes to Weeks** | ❌ No | No “copy to future weeks” or similar in backend or frontend. |
| **Show All Orders** | ✅ Yes | Route `showAllOrder`, ShowAllOrdersComponent, GET `/getAllOrderDetails/{status}`. |
| **Search Orders** | ✅ Yes | `searchOrders()`, GET `/admin/orders/search` (orderId, userName, status, from, to). |
| **Update Order Status** | ✅ Yes | Show All Orders: status dropdown; POST `/admin/update/order/{orderId}`. |
| **Show All Tickets** | ✅ Yes | Route `showAllTickets`, GET `/movieticket/showall`. |
| **Delete Ticket** | ✅ Yes | Show All Tickets: delete → DELETE `/deleteticket/{ticketId}`. |
| **Manage Users** | ✅ Yes | Route `admin/users`, UserManagementComponent; GET `/admin/users`; enable/disable; set role (Admin/User). |
| **Create New Role** | ⚠️ Partial | Backend: POST `/createNewRole` (RoleController). **No admin UI** to create a new role type; only assign existing Admin/User. |
| **Add Salle** | ⚠️ Partial | Backend: POST `/salle/add`. **No admin UI** to add a screen/salle; only list and select in Add New Ticket. |
| **Manage Films** | ✅ Yes | Routes `admin/films`, `admin/films/add`, `admin/films/edit/:id`; FilmController CRUD (GET/POST/PUT/DELETE). |
| **View Admin Dashboard** | ✅ Yes | Route `admin/dashboard`, AdminDashboardComponent; stats, orders by status, revenue, etc. |

**Conclusion:** All Admin use cases are implemented **except** “Copy Showtimes to Weeks”. “Create New Role” and “Add Salle” are implemented in the backend but not exposed as use cases in the admin UI.

---

## 3. Not in Diagram but in Application

| Feature | In app? | Note |
|---------|--------|------|
| **Login** | ✅ Yes | Route `/login`, POST `/authenticate`, JWT. |
| **Register (Client)** | ✅ Yes | Route `userReg`, POST `/registerNewUser`. |

These are standard for a web app and fit the diagram’s “Client” actor even if not drawn as use cases.

---

## 4. Include/Extend Relationships (consistency check)

- **Select Seats** is required for both checkout flows → ✅ Implemented (seat-selection before buyTicket/cart checkout).
- **Pay for Order** is part of Place Order → ✅ Implemented (order creation then payment/update).
- **View Order Ticket Details** is part of View My Orders → ✅ Implemented (list + “View Ticket” to order details).
- **Complete Payment from My Orders** extends View My Orders → ✅ Implemented (“Proceed to Payment” for Pending orders).
- **Add to Cart** extends View Showtimes / ticket context → ✅ Implemented (Add to cart from schedule).
- **Search Orders** is part of Show All Orders → ✅ Implemented (search form and API).
- **Update Order Status** extends Show All Orders → ✅ Implemented (per-order status update).
- **Create Bulk Showtimes** extends Add New Ticket and Showtime → ✅ Implemented (bulk section in same page).

---

## 5. Gaps and Recommendations

| Gap | Severity | Recommendation |
|-----|----------|----------------|
| **Copy Showtimes to Weeks** | Medium | Add an admin feature (e.g. “Copy this week’s showtimes to next N weeks”) if the product requirement is to match the diagram fully. |
| **Create New Role (UI)** | Low | Add an admin screen to create role types (e.g. “Manager”) and call POST `/createNewRole`, or remove from diagram if only Admin/User are needed. |
| **Add Salle (UI)** | Low | Add an admin page (e.g. under dashboard or “Screens”) to create salles and call POST `/salle/add`. |
| **Login / Register not in diagram** | Informational | Optionally add “Login” and “Register” as Client use cases for consistency with the app. |

---

## 6. Conclusion

The **CineFiesta use case diagram and the CineFiesta application are well aligned**. All Client use cases and most Admin use cases are implemented; include/extend relationships are respected. The main functional gap is **Copy Showtimes to Weeks**; **Create New Role** and **Add Salle** are backend-ready but missing in the admin UI. Adding these three (or adjusting the diagram if they are out of scope) would bring the diagram and the app to full alignment.
