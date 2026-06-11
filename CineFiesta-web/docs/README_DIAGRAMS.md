# PlantUML Diagrams – CineFiesta

This folder contains PlantUML source files for the project diagrams. You can render them to PNG/SVG using any PlantUML-compatible tool.

## Files

| File | Description |
|------|-------------|
| `use-case-diagram.puml` | Use case diagram: Admin and Client actors, system use cases, include/extend relationships |
| `database-schema.puml` | Database ERD: tables (film, movie_tickets, salle, seat, cart, order_detail, users, role, etc.) and relationships |
| `component-diagram.puml` | Component diagram: Frontend (Admin, Client), Backend services (Film, Order, Cart, JWT, Admin Dashboard, etc.), MySQL |
| `activity-diagram-booking.puml` | Activity diagram: Book a movie ticket (browse → select showtime → seat selection → reserve → place order → pay). |
| `activity-diagram-add-movie-ticket.puml` | Activity diagram: Admin adds a movie ticket (select salle, enter film & showtime, upload poster, submit → DB). |
| `state-diagram-order-seat.puml` | State chart – Order: Pending → Completed | Canceled. |
| `state-diagram-seat.puml` | State chart – Seat: AVAILABLE ↔ RESERVED → BOOKED; transitions on reserve, release, place order, cancel. |

## Sequence diagrams (all use: User → Client Frontend → Backend → Database)

| File | Flow |
|------|------|
| `sequence-diagram-authentication.puml` | **Authentication**: Login (POST /authenticate, JWT) and Register (POST /registerNewUser). |
| `sequence-diagram-load-showtimes.puml` | **Load showtimes**: User selects day/branch → GET /showtimes → DB → schedule displayed. |
| `sequence-diagram-reserve-seats.puml` | **Reserve seats**: User selects seats → POST /seats/reserve → DB update seat_state (RESERVED). |
| `sequence-diagram-place-order.puml` | **Place order**: User submits order → POST /place/order → DB (order_detail, payment, seats). |
| `sequence-diagram-cancel-order.puml` | **Cancel order**: User cancels → POST /cancelOrder/{id} → DB (release seats, order status). |

## How to render

1. **Online:** Paste the contents of a `.puml` file into [PlantUML Online](https://www.plantuml.com/plantuml/uml/).
2. **VS Code:** Install the "PlantUML" extension, open a `.puml` file, then use "Export Current Diagram" (Alt+D).
3. **Command line:** If you have [PlantUML](https://plantuml.com/) (Java) installed:
   ```bash
   java -jar plantuml.jar docs/*.puml
   ```
   Or individually: `sequence-diagram-authentication.puml`, `sequence-diagram-load-showtimes.puml`, `sequence-diagram-reserve-seats.puml`, `sequence-diagram-place-order.puml`, `sequence-diagram-cancel-order.puml`, etc.

## Related

- **FEATURES_REPORT.md** – Summary of new features and differences from the original starter template.
