# Analysis: Component diagram vs report text and application

This document checks (1) whether the component diagram (Figure 5 – Architecture of the system) matches the report paragraph, and (2) whether the diagram matches the CineFiesta web application.

---

## 1. Component diagram vs report text

The report and the diagram use the same simplified architecture (Frontend, Backend, Database).

| Report element | Diagram (Figure 5) | Match? |
|----------------|--------------------|--------|
| **Three layers:** Frontend, Backend, Database | Packages: Frontend, Backend, Database. | ✅ Yes |
| **Frontend: User interface and Admin interface** | Frontend contains package User (User Interface: Movies, Cart, Booking, Orders) and package Admin (Admin Interface: Dashboard, Films, Users, Orders). | ✅ Yes |
| **Shared: Router, UserService, TicketService, Auth** | Frontend contains Router (AuthGuard), UserService, TicketService, Auth (Interceptor). | ✅ Yes |
| **UserService and TicketService call Backend (REST, JWT)** | userSvc and ticketSvc have dependencies to REST API with label REST / JWT. | ✅ Yes |
| **Backend: REST API, Security (JWT), Business Services, Data Access (JPA)** | Backend package contains REST API, Security (JWT), Business Services, Data Access (JPA). | ✅ Yes |
| **Database: MySQL** | Database package contains MySQL. | ✅ Yes |
| **Data Access connects to MySQL via JPA** | dao (Data Access) has dependency to db (MySQL) with label JPA. | ✅ Yes |

**Conclusion:** The report paragraph and the component diagram (Figure 5) are aligned. The three layers (Frontend, Backend, Database), the User and Admin interfaces, the shared frontend components, the four backend components (REST API, Security, Business Services, Data Access), and the Database (MySQL) with JPA connection all match.

---

## 2. Component diagram vs web application

The diagram is a simplified architectural view (Frontend, Backend, Database with a few components each). The application implements the full set of features underneath these components.

### 2.1 Frontend

| Diagram | Application | Match? |
|---------|-------------|--------|
| User interface (Movies, Cart, Booking, Orders) | Angular: home, movies, film detail, seat selection, cart, buy ticket, my orders, order details, payment, login, register. | ✅ Yes |
| Admin interface (Dashboard, Films, Users, Orders) | Angular: admin, admin/dashboard, admin/films, admin/users, addNewTicket, showAllTickets, showAllOrder; AuthGuard for Admin. | ✅ Yes |
| Router, UserService, TicketService, Auth | AppRoutingModule, AuthGuard; UserService (login, register), TicketService (films, showtimes, cart, orders, seats, etc.); AuthInterceptor (JWT). | ✅ Yes |

### 2.2 Backend

| Diagram | Application | Match? |
|---------|-------------|--------|
| REST API | All controllers (Jwt, User, MovieTicket, OrderDetail, Cart, Film, Seat, Poster, Branch, Salle, Admin, Payment). | ✅ Yes |
| Security (JWT) | JwtRequestFilter, Spring Security, JWT validation. | ✅ Yes |
| Business Services | Services behind controllers (e.g. JwtService, OrderDetailService, CartService, FilmService, SeatService, AdminDashboardService). | ✅ Yes |
| Data Access (JPA) | JPA repositories / DAOs (UserDao, MovieTicketDao, OrderDetailDao, CartDao, FilmDao, SeatDao, PosterDao, BranchDao, SalleDao, RoleDao). | ✅ Yes |

### 2.3 Database
| Report / diagram dependency | Application | Match? |
|-----------------------------|-------------|--------|
| Orders → Tickets, Users, Seats, QR, Payment | OrderDetailService uses MovieTicketDao, UserDao, SeatDao, SeatService, QrCodeService, PaymentDao. | ✅ Yes |
| Cart → Users, Tickets | CartService uses UserDao, MovieTicketDao (and JwtRequestFilter for user). | ✅ Yes |
| Payment updates Order | PaymentService / OrderDetailService update order status and payment records. | ✅ Yes |
| Scheduler → Seats | SeatReservationScheduler calls SeatService.releaseExpiredReservations(). | ✅ Yes |
| Tickets → Salles, Films | MovieTicketService uses Salle, Film (showtime = film + salle + time). | ✅ Yes |
| Films → Poster | Film entity has poster association; poster storage and delivery in app. | ✅ Yes |
| Dashboard → Orders (and ticket data) | AdminDashboardService uses order/ticket data for stats and performance. | ✅ Yes |

### 2.4 Database


| Diagram | Application | Match? |
|---------|-------------|--------|
| MySQL | Spring Data JPA / Hibernate; entities map to MySQL (e.g. cinefiesta_db1). | ✅ Yes |

**Conclusion:** The component diagram is a correct high-level view of the application. The Frontend (User and Admin interfaces, Router, UserService, TicketService, Auth), Backend (REST API, Security, Business Services, Data Access), and Database (MySQL) correspond to the implemented Angular app, Spring Boot API, and MySQL persistence.

---

## 3. Minor notes (no mismatch)

- **Naming:** The report and diagram use "User" and "Admin" for the two frontend interfaces (User Interface, Admin Interface). They correspond to client and admin roles in the app.
- **Simplified view:** The diagram shows Frontend, Backend, and Database with a small number of components. The report describes the same structure. The application implements the full set of controllers, services, and DAOs under these logical components.

---

## 4. Overall summary

| Comparison | Result |
|------------|--------|
| **Component diagram (Figure 5) vs report paragraph** | **Match.** The report accurately describes the diagram’s layers, UIs, four backend components (REST API, Security, Business Services, Data Access) with JPA to MySQL. |
| **Component diagram vs application** | **Match.** The diagram is a correct high-level view; the Angular frontend and Spring Boot backend implement all features under these components. |

The architecture described in the report and shown in the component diagram is consistent with each other and with the CineFiesta web application.
