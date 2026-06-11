import { MovieTicket } from "./movieticket.model";

export interface OrderPaymentSummary {
    paymentId?: number;
    paymentStatus?: string;
    amount?: number;
    transactionId?: string;
}

export interface MyOrderDetails {
    orderId: number;
    orderFullname: string;
    orderFullAddress: string;
    orderContactNumber: string;
    orderAmount: number;
    orderAlternateNumber: string;
    contactEmail?: string;
    orderStatus: string;
    /** From server: false when booking was voided (admin cancel/demote, user cancel, expiry). */
    ticketActive?: boolean;
    movieTicket: MovieTicket;
    user: any;
    seats?: { seatId: number; seatNumber: string; isBooked: boolean; salle: any; order: any }[];
    payments?: OrderPaymentSummary[];
    newStatus?: string;
    qrCodeImageBase64?: string;
    orderDate?: string;
}