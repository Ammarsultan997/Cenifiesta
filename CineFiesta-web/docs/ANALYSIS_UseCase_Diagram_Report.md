# Analysis: Use case diagram (Figure 5) vs report text

This document checks whether the **Use case diagram** (CineFiesta – image) matches the **report paragraph** that describes it.

---

## 1. Overall structure

| Element | Diagram | Report | Match? |
|--------|---------|--------|--------|
| System | use case CineFiesta (boundary) | CineFiesta movie-ticketing system | ✅ Yes |
| Actors | Client, Admin | Client and Admin | ✅ Yes |
| Relationships | include, extend | include and extend | ✅ Yes |

---

## 2. Client use cases

| Diagram | Report | Match? |
|---------|--------|--------|
| View All Movies | View All Movies | ✅ Yes |
| «include» View Film Details | both include View Film Details | ✅ Yes |
| View Home and Schedule | View Home and Schedule | ✅ Yes |
| «include» View Film Details | (same) | ✅ Yes |
| View Showtimes | View Showtimes | ✅ Yes |
| «include» View Ticket Details | includes View Ticket Details | ✅ Yes |
| Add to Cart «extend» View Ticket Details | Add to Cart extends View Ticket Details | ✅ Yes |
| View Branches | View Branches | ✅ Yes |
| View Cart | View Cart | ✅ Yes |
| Proceed to Checkout from Cart | proceed to checkout from cart | ✅ Yes |
| «include» Select Seats | both flows include Select Seats | ✅ Yes |
| Proceed to Checkout Single Ticket | or for a single ticket | ✅ Yes |
| Place Order | Place Order | ✅ Yes |
| Pay for Order | Pay for Order | ✅ Yes |
| «include» Payment Result Success-Cancel-Error | both payment use cases include Payment Result Success-Cancel-Error | ✅ Yes |
| View My Orders | View My Orders | ✅ Yes |
| «include» View Order Ticket Details | includes View Order Ticket Details | ✅ Yes |
| «extend» Cancel Order | Cancel Order extend (appropriate use cases) | ✅ Yes |
| «extend» Complete Payment from My Orders | Complete Payment from My Orders (extends View My Orders) | ✅ Yes |
| Complete Payment from My Orders «include» Payment Result Success-Cancel-Error | both payments include Payment Result… | ✅ Yes |

**Conclusion:** All described Client use cases and their include/extend relationships match the diagram.

---

## 3. Admin use cases

| Diagram | Report | Match? |
|---------|--------|--------|
| Add New Ticket and Showtime | Add New Ticket and Showtime | ✅ Yes |
| «include» View All Salles | includes View All Salles | ✅ Yes |
| Create Bulk Showtimes «extend» Add New Ticket and Showtime | Create Bulk Showtimes extends Add New Ticket and Showtime (Copy Showtimes to Weeks not in diagram or app) | ✅ Yes |
| Show All Tickets | Show All Tickets | ✅ Yes |
| «extend» Delete Ticket | is extended by Delete Ticket | ✅ Yes |
| Show All Orders | Show All Orders | ✅ Yes |
| «include» Search Orders | includes Search Orders | ✅ Yes |
| «extend» Update Order Status | is extended by Update Order Status | ✅ Yes |
| Manage Users | Manage Users (Create New Role removed from report and app) | ✅ Yes |
| Add Salle | Add Salle | ✅ Yes |
| Manage Films | Manage Films | ✅ Yes |
| View Admin Dashboard | View Admin Dashboard | ✅ Yes |

**Update:** The report states that both “Create Bulk Showtimes” and “Copy Showtimes to Weeks” extend “Add New Ticket and Showtime.” In the diagram image, only “Create Bulk Showtimes” is clearly described as extending that use case. If “Copy Showtimes to Weeks” does not appear on the diagram, then the report describes one more extend relationship than the figure; if it does appear, they match.

**Note on Create New Role:** The report states that “Manage Users” is extended by “Create New Role.” In the diagram image, “Manage Users” is present but “Create New Role” is not explicitly mentioned. If “Create New Role” does not appear on the diagram, the report describes an extra extension; if it does appear, they match.

---

## 4. Summary

| Area | Result |
|------|--------|
| **Client** | **Match.** All use cases and include/extend relationships in the report are present on the diagram as described. |
| **Admin** | **Match.** Report updated: only Create Bulk Showtimes extends Add New Ticket and Showtime; Manage Users has no Create New Role. Diagram and app align. |
| **Conclusion** | The report is an accurate description of the use case diagram. If the diagram does not show “Copy Showtimes to Weeks” or “Create New Role,” then the report text is slightly ahead of the figure (both features exist in the application); you can either add these use cases to the diagram or soften the report wording (e.g. “Create Bulk Showtimes extends …; the system also supports Copy Showtimes to Weeks” / “Manage Users; the system also supports Create New Role”) so the text matches the figure exactly. |

---

## 5. Recommendation

- **If Figure 5 includes “Copy Showtimes to Weeks” and “Create New Role”:** No change needed; the report and diagram already align.
- **If Figure 5 does not include them:** Either (a) add these use cases to the diagram to reflect the application, or (b) adjust the report sentence to describe only what is drawn (as in the alternative wording above).
