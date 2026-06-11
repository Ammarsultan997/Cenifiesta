# Analysis: Add to Cart sequence diagram vs application and report

This document checks (1) whether the Add to Cart sequence diagram matches the CineFiesta web application, and (2) whether the report text matches the diagram.

---

## 1. Sequence diagram vs web application

| Diagram step | Application implementation | Match? |
|--------------|----------------------------|--------|
| **User → Angular:** Click "Add to cart" (showtime) | Home page and ticket-view-details have "Add to cart" / "Add To Cart" buttons; `addToCart(ticketId)` is called on click. | ✅ Yes |
| **Angular → Spring Boot:** GET /addToCart/{ticketId} (JWT) | `CartController`: `@GetMapping("/addToCart/{ticketId}")`. Frontend: `this.httpClient.get(\`${baseUrl}/addToCart/${ticketId}\`, { headers: this.createHeaders() })` — `createHeaders()` adds `Authorization: Bearer <token>`. | ✅ Yes |
| **Spring Boot → MySQL:** Load MovieTickets, User | `CartService.addToCart(ticketId)`: `mtDao.findById(ticketId)` for the ticket; `userDao.findById(username)` for the user, where `username = JwtRequestFilter.CURRENT_USER`. | ✅ Yes |
| **MySQL → Spring Boot:** ticket, user | Both entities are returned from the DAOs. | ✅ Yes |
| **Spring Boot (internal):** Create Cart(ticket, user) | `Cart cart = new Cart(movieTicket, user);` | ✅ Yes |
| **Spring Boot → MySQL:** Save Cart | `return cartDao.save(cart);` | ✅ Yes |
| **MySQL → Spring Boot:** Cart | `cartDao.save(cart)` returns the saved `Cart`. | ✅ Yes |
| **Spring Boot → Angular:** 200 Cart | Controller returns `Cart`; Spring Boot sends 200 OK with the cart in the response body. | ✅ Yes |
| **Angular → User:** "Added to cart" (e.g. snackbar) | `this.snackBar.open('Added to cart', 'View cart', { duration: 4000 });` in `home.component.ts`. | ✅ Yes |

**Conclusion:** The sequence diagram matches the actual add-to-cart flow in the application. Participants (User, Angular, Spring Boot, MySQL), HTTP method and endpoint, JWT usage, database load/save, cart creation, and user feedback (snackbar) all align with the code.

---

## 2. Report text vs sequence diagram

| Report statement | Diagram / diagram elements | Match? |
|------------------|----------------------------|--------|
| "The figure demonstrates the flow of adding a movie showtime to the cart in the CineFiesta web application." | Diagram title and flow are "Add to Cart" for a showtime. | ✅ Yes |
| "The user selects a showtime on the schedule (e.g. on the home page) and clicks 'Add to cart'." | First message: User → Angular: "Click 'Add to cart' (showtime)". | ✅ Yes |
| "The client (frontend – Angular) sends a GET request to the /addToCart/{ticketId} endpoint, including the JWT in the Authorization header so the backend can identify the current user." | Angular → Spring Boot: "GET /addToCart/{ticketId} (JWT)". | ✅ Yes |
| "The backend (Spring Boot) loads the movie ticket (showtime) and the authenticated user from the database (MySQL)." | Spring Boot → MySQL: "Load MovieTickets, User"; MySQL → Spring Boot: "ticket, user". | ✅ Yes |
| "It creates a Cart entity linking that ticket and user, saves it to the database, and returns the created cart to the client." | Spring Boot self-call: "Create Cart(ticket, user)"; Spring Boot → MySQL: "Save Cart"; MySQL → Spring Boot: "Cart"; Spring Boot → Angular: "200 Cart". | ✅ Yes |
| "The client then confirms to the user that the item was added, for example by showing a snackbar or toast message such as 'Added to cart'." | Angular → User: "'Added to cart' (e.g. snackbar)". | ✅ Yes |
| "The diagram shows the interaction between the user, the client (frontend – Angular), the backend (Spring Boot), and the database (MySQL)..." | Participants are User, Angular, Spring Boot, MySQL. | ✅ Yes |
| "...illustrates how add-to-cart is handled in an authenticated, user-scoped manner: each cart entry is tied to a specific user and showtime, and the operation requires a valid JWT." | JWT in the request; loading User from DB; Cart(ticket, user) ties one showtime and one user per cart entry. | ✅ Yes |

**Conclusion:** The report text matches the sequence diagram. Each sentence corresponds to one or more diagram steps, and the participants and concepts (JWT, user-scoped, cart entry = user + showtime) are consistent.

---

## 3. Overall summary

- **Diagram ↔ application:** The Add to Cart sequence diagram accurately represents the implemented flow (GET /addToCart/{ticketId} with JWT, load ticket and user, create and save Cart, return cart, show "Added to cart" snackbar).
- **Report ↔ diagram:** The report paragraph is an accurate description of the diagram and of the same flow.

No mismatches were found; the diagram, the application, and the report are aligned.
