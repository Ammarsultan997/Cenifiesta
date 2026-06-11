import { OrderQuantity } from "./order_quantity.model";

export interface OrderDetails {
    fullName: string;
    fullAddress: string;
    contactNumber: string;
    /** Used for ticket copy and all booking notifications */
    contactEmail: string;
    alternateContactNumber: string;
    transactionId: string;
    orderTicketQuantity: OrderQuantity[];
    seatIds?: number[]; // New field for selected seat IDs
}