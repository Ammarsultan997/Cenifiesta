import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { BookingPolicy } from '../booking-policy.model';
import { MyOrderDetails } from '../myorders.model';
import { TicketService } from '../ticket.service';

@Component({
  selector: 'app-payment',
  templateUrl: './payment.component.html',
  styleUrls: ['./payment.component.css']
})
export class PaymentComponent implements OnInit {
  orderId: number | null = null;
  order: MyOrderDetails | null = null;
  loading = true;
  notFound = false;
  paymentInProgress = false;
  paymentError: string | null = null;
  bookingPolicy: BookingPolicy | null = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private ticketService: TicketService
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.queryParamMap.get('orderId');
    if (id) {
      this.orderId = +id;
      this.loadOrder();
    } else {
      this.loading = false;
    }
  }

  private loadOrder(): void {
    if (this.orderId == null) {
      this.loading = false;
      return;
    }
    forkJoin({
      policy: this.ticketService.getBookingPolicy(),
      orders: this.ticketService.getMyOrderDetails().pipe(catchError(() => of([] as MyOrderDetails[])))
    }).subscribe({
      next: ({ policy, orders }) => {
        this.bookingPolicy = policy;
        this.order = orders.find(o => o.orderId === this.orderId!) || null;
        this.loading = false;
        this.notFound = !this.order;
        if (this.order && this.order.orderStatus !== 'Pending') {
          this.notFound = true;
          this.paymentError = 'This order is no longer pending.';
        } else if (this.order && this.order.ticketActive === false) {
          this.notFound = true;
          this.paymentError =
            'This order is no longer open for payment (for example, it was updated by the cinema). See My Orders for details.';
        }
      },
      error: () => {
        this.loading = false;
        this.notFound = true;
      }
    });
  }

  confirmMockPayment(): void {
    if (this.orderId == null || !this.order) return;
    this.paymentInProgress = true;
    this.paymentError = null;
    const transactionId = 'MOCK-TXN-' + this.orderId;
    this.ticketService.updateOrder(this.orderId, transactionId, 'Completed').subscribe(
      () => {
        this.paymentInProgress = false;
        this.router.navigate(['/orderConfirm'], { state: { orderId: this.orderId } });
      },
      (err) => {
        this.paymentInProgress = false;
        this.paymentError = err?.error?.message || 'Payment failed. Please try again.';
      }
    );
  }

  backToMyOrders(): void {
    this.router.navigate(['/myOrder']);
  }
}
