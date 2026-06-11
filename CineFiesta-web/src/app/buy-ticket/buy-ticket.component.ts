import { Component, OnInit, OnDestroy, ChangeDetectorRef } from '@angular/core';
import { take } from 'rxjs/operators';
import { NgForm } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { BookingPolicy } from '../booking-policy.model';
import { MovieTicket } from '../movieticket.model';
import { OrderDetails } from '../order_detail.model';
import { TicketService } from '../ticket.service';

@Component({
  selector: 'app-buy-ticket',
  templateUrl: './buy-ticket.component.html',
  styleUrls: ['./buy-ticket.component.css']
})
export class BuyTicketComponent implements OnInit, OnDestroy {
  ticketDetails: MovieTicket[] = [];
  orderDetails: OrderDetails = {
    fullName: '',
    fullAddress: '',
    contactNumber: '',
    contactEmail: '',
    alternateContactNumber: '',
    transactionId: '',
    orderTicketQuantity: [],
    seatIds: []
  };
  isSingleTicketCheckout: string = '';
  selectedSeatIds: number[] = [];
  paymentError: string | null = null;
  orderId: number | null = null;
  showPaymentSection: boolean = false;
  paymentInProgress: boolean = false;
  /** Prevents double-submit on "Proceed" creating two pending orders (same timestamp, wrong order id paid). */
  placingOrder: boolean = false;
  bookingPolicy: BookingPolicy | null = null;

  constructor(
    private activatedRoute: ActivatedRoute,
    private ticketService: TicketService,
    private router: Router,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.ticketDetails = this.activatedRoute.snapshot.data['ticketDetails'] || [];
    this.isSingleTicketCheckout = this.activatedRoute.snapshot.paramMap.get("isSingleTicketCheckout") || '';
    const seatIdsParam = this.activatedRoute.snapshot.queryParams['seatIds'];
    this.selectedSeatIds = seatIdsParam ? seatIdsParam.split(',').map((id: string) => +id) : [];

    if (this.ticketDetails.length > 0 && this.ticketDetails[0].showTime) {
      const showTime = new Date(this.ticketDetails[0].showTime);
      if (showTime.getTime() < Date.now()) {
        this.paymentError = 'This showtime has already passed.';
        this.router.navigate(['/home']).then(() => {});
        return;
      }
    }

    // One showtime per order: quantity must match number of seats selected (backend validation)
    const quantity = this.selectedSeatIds.length > 0 ? this.selectedSeatIds.length : 1;
    this.ticketDetails.forEach(x =>
      this.orderDetails.orderTicketQuantity.push({ ticketId: x.ticketId!, quantity })
    );
    this.orderDetails.seatIds = this.selectedSeatIds;

    this.ticketService.getBookingPolicy().pipe(take(1)).subscribe(p => (this.bookingPolicy = p));
  }

  ngOnDestroy(): void {
    if (this.orderId == null && this.selectedSeatIds.length > 0) {
      this.ticketService.releaseSeats(this.selectedSeatIds).subscribe(
        () => console.log('Seats released'),
        (err) => console.error('Error releasing seats:', err)
      );
    }
  }

  proceedToOrder(orderForm: NgForm) {
    if (orderForm.invalid) {
      orderForm.form.markAllAsTouched();
      return;
    }
    if (this.placingOrder) {
      return;
    }

    this.paymentError = null;
    const ticketId = this.ticketDetails[0]?.ticketId;
    if (ticketId == null || !this.selectedSeatIds.length) {
      this.paymentError = 'Invalid order. Please select seats again.';
      return;
    }

    this.placingOrder = true;
    this.ticketService.validateReservation(ticketId, this.selectedSeatIds).subscribe(
      () => {
        this.ticketService.placeOrder(this.orderDetails, this.isSingleTicketCheckout === 'true').subscribe(
          (orderId: number) => {
            this.orderId = orderId;
            this.showPaymentSection = true;
            this.cdr.detectChanges();
          },
          (err) => {
            console.error('Error creating order:', err);
            this.placingOrder = false;
            this.paymentError = err?.error?.message || 'Failed to create order. Please try again.';
            this.cdr.detectChanges();
          }
        );
      },
      (err) => {
        this.placingOrder = false;
        const msg = err?.error?.message || 'One or more seats are no longer available. Please select seats again.';
        this.paymentError = msg;
        alert(msg);
        this.router.navigate(['/seat-selection'], {
          queryParams: { ticketId, cartId: this.activatedRoute.snapshot.queryParams['cartId'] }
        }).then(() => {});
      }
    );
  }

  confirmMockPayment(): void {
    if (!this.orderId) {
      this.paymentError = 'Order creation failed. Please try again.';
      return;
    }
    this.paymentInProgress = true;
    this.paymentError = null;
    this.orderDetails.transactionId = 'MOCK-TXN-' + this.orderId;
    this.ticketService.updateOrder(this.orderId, this.orderDetails.transactionId, 'Completed').subscribe(
      () => {
        console.log('Order updated successfully');
        this.paymentInProgress = false;
        this.router.navigate(['/orderConfirm'], { state: { orderId: this.orderId } });
      },
      (err) => {
        console.error('Error updating order:', err);
        this.paymentInProgress = false;
        this.paymentError = err?.error?.message || 'Payment failed. Please try again.';
        this.router.navigate(['/payment-error']);
      }
    );
  }

  cancelPayment(): void {
    if (!this.orderId) return;
    this.paymentInProgress = true;
    this.ticketService.cancelOrder(this.orderId).subscribe(
      () => {
        console.log('Order canceled');
        this.paymentInProgress = false;
        this.router.navigate(['/payment-cancel']);
      },
      (err) => {
        console.error('Error canceling order:', err);
        this.paymentInProgress = false;
        this.router.navigate(['/payment-cancel']);
      }
    );
  }

  getCalculatedTotal(ticketId: number, discountedPrice: number) {
    return this.selectedSeatIds.length * discountedPrice;
  }

  getCalculatedGrandTotal() {
    return this.ticketDetails[0]?.discountedPrice * this.selectedSeatIds.length || 0;
  }
}
