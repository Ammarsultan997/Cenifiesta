import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, OnDestroy } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import {
  cancelEligibilityMessage,
  extractApiErrorMessage,
  formatCancelWindowRemaining,
  userMayCancelByPolicy,
  cancelEligibility
} from '../booking-cancellation.utils';
import { BookingPolicy } from '../booking-policy.model';
import { MyOrderDetails } from '../myorders.model';
import { TicketService } from '../ticket.service';

@Component({
  selector: 'app-order-ticket-details',
  templateUrl: './order-ticket-details.component.html',
  styleUrls: ['./order-ticket-details.component.css']
})
export class OrderTicketDetailsComponent implements OnInit, OnDestroy {
  order: MyOrderDetails | null = null;
  policy: BookingPolicy | null = null;
  loading = true;
  notFound = false;
  cancelBusy = false;
  private timerInterval: ReturnType<typeof setInterval> | null = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private ticketService: TicketService,
    private snackBar: MatSnackBar
  ) {}

  ngOnInit(): void {
    const orderId = +this.route.snapshot.paramMap.get('orderId')!;
    forkJoin({
      policy: this.ticketService.getBookingPolicy(),
      orders: this.ticketService.getMyOrderDetails().pipe(
        catchError(() => {
          this.notFound = true;
          return of([] as MyOrderDetails[]);
        })
      )
    }).subscribe({
      next: ({ policy, orders }) => {
        this.policy = policy;
        this.order = orders.find(o => o.orderId === orderId) || null;
        this.loading = false;
        this.notFound = !this.order;
        this.startLiveRefreshIfNeeded();
      },
      error: () => {
        this.loading = false;
        this.notFound = true;
      }
    });
  }

  ngOnDestroy(): void {
    if (this.timerInterval) {
      clearInterval(this.timerInterval);
    }
  }

  private cancelHours(): number {
    return this.policy?.cancelBeforeShowtimeHours ?? 2;
  }

  private pendingMinutes(): number {
    return this.policy?.pendingExpiryMinutes ?? 5;
  }

  private startLiveRefreshIfNeeded(): void {
    if (this.timerInterval) {
      clearInterval(this.timerInterval);
      this.timerInterval = null;
    }
    const h = this.cancelHours();
    const o = this.order;
    if (!o) {
      return;
    }
    const needsTimer =
      (o.orderStatus === 'Pending' && o.ticketActive !== false) ||
      (o.orderStatus === 'Completed' && o.ticketActive !== false && userMayCancelByPolicy(o, h));
    if (needsTimer) {
      this.timerInterval = setInterval(() => {
        if (this.order) {
          this.order = { ...this.order };
        }
      }, 1000);
    }
  }

  getPendingTimerText(): string {
    if (!this.order || this.order.ticketActive === false || this.order.orderStatus !== 'Pending' || !this.order.orderDate) {
      return '';
    }
    const orderDate = new Date(this.order.orderDate);
    const expiresAt = new Date(orderDate.getTime() + this.pendingMinutes() * 60 * 1000);
    const now = new Date();
    const remainingMs = expiresAt.getTime() - now.getTime();
    if (remainingMs <= 0) {
      return 'Payment window expired — order may be auto-canceled';
    }
    const totalSeconds = Math.floor(remainingMs / 1000);
    const minutes = Math.floor(totalSeconds / 60);
    const seconds = totalSeconds % 60;
    return `${minutes}:${seconds.toString().padStart(2, '0')}`;
  }

  showCancelSection(): boolean {
    return (
      !!this.order &&
      this.order.ticketActive !== false &&
      (this.order.orderStatus === 'Pending' || this.order.orderStatus === 'Completed')
    );
  }

  ticketIsActive(): boolean {
    return this.order != null && this.order.ticketActive !== false;
  }

  hasRefundedPayment(): boolean {
    return (this.order?.payments ?? []).some(p => (p.paymentStatus || '').toLowerCase() === 'refunded');
  }

  canCancel(): boolean {
    return !!this.order && userMayCancelByPolicy(this.order, this.cancelHours());
  }

  cancelHint(): string {
    if (!this.order) {
      return '';
    }
    return cancelEligibilityMessage(cancelEligibility(this.order, this.cancelHours()), this.cancelHours());
  }

  cancelCountdown(): string {
    if (!this.order) {
      return '';
    }
    return formatCancelWindowRemaining(this.order, this.cancelHours());
  }

  cancelOrder(): void {
    if (!this.order || !this.canCancel()) {
      return;
    }
    if (!confirm('Cancel this booking?')) {
      return;
    }
    this.cancelBusy = true;
    this.ticketService.cancelOrder(this.order.orderId).subscribe({
      next: () => {
        this.cancelBusy = false;
        this.snackBar.open('Order canceled.', 'Close', { duration: 4000 });
        this.router.navigate(['/myOrder']);
      },
      error: (err: HttpErrorResponse) => {
        this.cancelBusy = false;
        this.snackBar.open(extractApiErrorMessage(err, 'Could not cancel.'), 'Close', { duration: 7000 });
      }
    });
  }

  getSeatNumbers(): string {
    if (!this.order?.seats?.length) return '-';
    return this.order.seats.map(s => s.seatNumber).join(', ');
  }

  getQrImageSrc(): string | null {
    if (!this.ticketIsActive() || !this.order?.qrCodeImageBase64) return null;
    return 'data:image/png;base64,' + this.order.qrCodeImageBase64;
  }

  backToOrders(): void {
    this.router.navigate(['/myOrder']);
  }
}
