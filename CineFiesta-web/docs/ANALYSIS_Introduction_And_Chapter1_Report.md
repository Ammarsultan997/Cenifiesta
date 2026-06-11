# Analysis: Introduction and Chapter 1 vs web application

This document checks whether the **Introduction**, **Research goal and objectives**, **Structure of the work**, **Analysis of subject area (1.1, 1.2, 1.3)**, and **Functional and non-functional requirements (2.1)** match the CineFiesta web application.

---

## Summary

| Section | Match? | Notes |
|--------|--------|-------|
| Introduction / Topicality | ✅ Yes | Aligns with app purpose (films, showtimes, seats, booking, payment). |
| Research goal and objectives | ✅ Yes | All three objectives match the application. |
| Structure of the work | ✅ Yes | Descriptive; no conflict with the app. |
| 1.1 Problem statement | ✅ Yes | Fits need for unified platform for users and admins. |
| 1.2 Comparative analysis | ✅ Yes | Content is about analogues (Kinoafisha, etc.); no app mismatch. |
| 1.3 Development tools | ✅ Yes / ⚠️ | Tools match; **reference numbers**: Java [3] clashes with Kinopoisk [3]—check reference list. |
| 2.1 Functional requirements | ✅ Yes / ⚠️ | One phrase to correct: **"copy to future weeks"** (see below). |
| 2.1 Non-functional requirements | ✅ Yes | Matches performance, security, reliability, compatibility, scalability. |

**Verdict:** The text is **largely matched** to the application. There is **one clear correction** (admin showtimes: remove or rephrase "copy to future weeks") and one **reference-number check** (avoid [3] for both Kinopoisk and Java).

---

## 1. Introduction and objectives

- **Topicality:** The description (digital cinema, online booking, convenience, films and showtimes, seat selection, payment) matches what the application provides. CineFiesta is correctly described.
- **Research goal and objectives:**
  - Objective 1 (user-friendly portal, browse films and showtimes, purchase tickets): ✅ Implemented (home, movies, schedule, seat selection, checkout, orders).
  - Objective 2 (admin system for films, showtimes, orders, users): ✅ Implemented (dashboard, films CRUD, add/bulk showtimes, show all tickets, show all orders, user management).
  - Objective 3 (mock payment, scope for real gateway): ✅ Implemented (mock payment; no real gateway yet).

No mistakes found in these parts.

---

## 2. Structure of the work

- Four chapters (analysis, design/requirements, implementation/HMI, testing), introduction, conclusion, appendix, references: ✅ Descriptive only; consistent with the rest of the report.
- Page count and number of sources: Not verifiable against the app; no mismatch.

---

## 3. Section 1.1 – Problem statement

- Unified platform, user-friendly, ticket sales, showtimes, customer data, end users and administrators: ✅ Matches the application’s goals and features.

---

## 4. Section 1.2 – Comparative analysis

- Kinoafisha, Yandex.Afisha, Kinopoisk: ✅ External analogues; no requirement for the app to implement their features.
- **Reference numbers:** In the full report, ensure Kinopoisk [3] and Java [3] in 1.3 are not both [3]. Typically analogues are [1][2][3] and tools start from [4] or use a separate numbering scheme.

---

## 5. Section 1.3 – Development tools

All listed tools are used in the project:

| Tool in report | In application | Match? |
|----------------|----------------|--------|
| Java | Backend (Spring Boot) | ✅ |
| Spring Boot | Backend framework | ✅ |
| Maven | Backend build (pom.xml) | ✅ |
| Hibernate | JPA/ORM (Spring Data JPA) | ✅ |
| Spring Data JPA | DAOs / repositories | ✅ |
| RESTful APIs | Controllers, HTTP methods | ✅ |
| Angular 10.2 | package.json @angular/* ~10.2.4 | ✅ |
| TypeScript | Angular project | ✅ |
| HTML | Templates | ✅ |
| CSS | Styles | ✅ |
| Bootstrap | package.json bootstrap ^5.2.3 | ✅ |
| RxJS | package.json rxjs ~6.6.0 | ✅ |
| Angular Material | package.json @angular/material ^10.2.7 | ✅ |
| Node.js and npm | Frontend tooling | ✅ |
| MySQL | application.properties, cinefiesta_db1 | ✅ |
| JWT | JwtUtil, /authenticate, Bearer token | ✅ |

**Note:** Report says "Angular 10.2"; project uses Angular 10.2.x (e.g. 10.2.4). ✅ Correct.

---

## 6. Section 2.1 – Functional requirements

- **1. User Registration and Authentication:** ✅ Implemented (register, login, JWT, BCrypt, roles, guards, stateless).
- **2. Browse Movies and Showtimes:** ✅ Films and showtimes separate, future showtimes only, home with hero/carousel/branch/day, "Book seats" and "Add to cart", Movies page, film detail, public APIs.
- **3. Seat Selection:** ✅ Interactive map, per-showtime availability, reserve with timeout, scheduler releases expired reservations, server validation, max seats per order, release on leave.
- **4. Add to Cart:** ✅ Add from schedule, cart list, remove, proceed to checkout → seat selection, cart cleared for placed orders.
- **5. Place Order, Payment, Order Management:** ✅ One showtime and seats per order, validation, Pending/Completed/Canceled, mock payment, transaction id, QR code, My Orders with View Ticket / Proceed to Payment / Cancel Order, cancel rules and seat release.
- **6. Admin Dashboard and Administration:** ✅ Dashboard (revenue, tickets sold, films, orders, by period, by status, movie/screen performance), links to Films, Add New Ticket, Show All Tickets, Show All Orders; films CRUD and poster upload; showtimes single and **bulk** add; Show All Tickets with poster and delete; salles add and list; user management enable/disable and role changes; Show All Orders search, filter, status updates, cancel releases seats.

**One mismatch to fix:**

- Report says: *"Admins manage films (CRUD, poster upload) and showtimes (**single or bulk add, copy to future weeks**)."*
- Application: Admins can add showtimes **single or bulk** only. There is **no** "copy showtimes to future weeks" feature (it was dropped from scope).
- **Recommendation:** Change to: *"Admins manage films (CRUD, poster upload) and showtimes (single or bulk add)."*  
  Or, if you want to keep a forward-looking note: *"Admins manage films (CRUD, poster upload) and showtimes (single or bulk add; copy to future weeks is not in the current version)."*

---

## 7. Section 2.1 – Non-functional requirements

- **Performance:** Future showtimes only, per-showtime availability, stateless auth, scheduler for reservations, configurable timeout and max seats, frontend build: ✅ Matches.
- **Security:** JWT, BCrypt, role-based access, CORS, guard and interceptor, validation, global handler, mock payment with scope for real gateway: ✅ Matches.
- **Reliability:** Global exception handler, server-side rules, transactional order placement, reservation timeout and release, cancel releases seats: ✅ Matches.
- **Compatibility:** Angular, Bootstrap, Angular Material, responsive layout, CORS and build: ✅ Matches.
- **Scalability and maintainability:** Films/showtimes separation, configurable limits, dashboard, layered backend, centralised exceptions/DTOs, routes/guards/resolvers: ✅ Matches.

No mistakes found in the non-functional requirements.

---

## 8. Corrections checklist

| Item | Action |
|------|--------|
| **"copy to future weeks"** in admin showtimes (2.1) | Remove or rephrase so it does not state that the app offers "copy to future weeks" (see suggested wording above). |
| **Reference [3]** | Ensure Java and Kinopoisk do not both use [3] in the reference list; renumber if needed. |

---

## 9. Conclusion

The introduction, research goal and objectives, structure, problem statement, comparative analysis, development tools, and non-functional requirements **match** the web application. There are **no other mistakes** in these parts regarding the app.

The only correction needed for accuracy is in **2.1 Functional requirements**, point 6 (Admin): adjust the phrase **"single or bulk add, copy to future weeks"** so it does not claim a "copy to future weeks" feature, which the application does not have.
