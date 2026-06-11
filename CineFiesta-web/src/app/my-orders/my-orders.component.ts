import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, ChangeDetectorRef, Component, OnInit, OnDestroy } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { forkJoin, of, Subject, Subscription } from 'rxjs';
import { catchError, debounceTime } from 'rxjs/operators';
import { Film } from '../film.model';
import {
  cancelEligibility,
  cancelEligibilityMessage,
  cancellationWindowDeadline,
  extractApiErrorMessage,
  formatCancelWindowRemaining,
  userMayCancelByPolicy
} from '../booking-cancellation.utils';
import { BookingPolicy } from '../booking-policy.model';
import { MyOrderDetails } from '../myorders.model';
import { MyOrdersSearchParams, TicketService } from '../ticket.service';

const FALLBACK_CANCEL_HOURS = 2;
const FALLBACK_PENDING_MINUTES = 5;
/** UI countdown refresh; keep low to avoid heavy change detection on large tables. */
const LIVE_REFRESH_MS = 5000;

type CancelState = ReturnType<typeof cancelEligibility>;

interface MyOrderRowVm {
  order: MyOrderDetails;
  seatCount: number;
  /** True when server marked the booking voided (admin/user cancel, expiry, demotion). */
  ticketActive: boolean;
  refunded: boolean;
  pendingTimerText: string;
  pendingTimerExpired: boolean;
  showProceedToPayment: boolean;
  showCancelUi: boolean;
  canCancelOrder: boolean;
  cancelState: CancelState;
  cancelBlockedHint: string;
  cancelDeadline: Date | null;
  cancelCountdownLive: string;
  /** Does this row require periodic refresh for countdown strings? */
  needsLiveRefresh: boolean;
}

@Component({
  selector: 'app-my-orders',
  templateUrl: './my-orders.component.html',
  styleUrls: ['./my-orders.component.css'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class MyOrdersComponent implements OnInit, OnDestroy {
  /** Orders returned by the server for the current filter set. */
  allOrders: MyOrderDetails[] = [];
  /** Precomputed per-row view model for fast template rendering. */
  rows: MyOrderRowVm[] = [];
  /** Movie title hints from the catalog (datalist), not only from the current result set. */
  movieTitleSuggestions: string[] = [];
  policy: BookingPolicy | null = null;
  private timerInterval: ReturnType<typeof setInterval> | null = null;
  private readonly filterChange$ = new Subject<void>();
  private filterDebounceSub?: Subscription;

  /** Search & filters (applied on the server). */
  orderIdSearch = '';
  statusFilter: 'All' | 'Completed' | 'Pending' | 'Canceled' = 'All';
  movieSearch = '';
  /** Compare calendar day in local timezone. */
  dateFilterKind: 'none' | 'showDay' | 'orderDay' = 'none';
  filterDate = '';
  minSeatsInput = '';
  maxSeatsInput = '';

  constructor(
    private ticketService: TicketService,
    private snackBar: MatSnackBar,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.filterDebounceSub = this.filterChange$.pipe(debounceTime(400)).subscribe(() => this.runSearch());
    forkJoin({
      policy: this.ticketService.getBookingPolicy(),
      films: this.ticketService.getFilms().pipe(catchError(() => of([] as Film[])))
    }).subscribe({
      next: ({ policy, films }) => {
        this.policy = policy;
        const names = new Set<string>();
        for (const f of films || []) {
          const n = (f.movieName || '').trim();
          if (n) {
            names.add(n);
          }
        }
        this.movieTitleSuggestions = Array.from(names).sort((a, b) => a.localeCompare(b));
        this.runSearch();
      },
      error: () => {
        this.snackBar.open('Could not load booking rules.', 'Close', { duration: 5000 });
        this.runSearch();
      }
    });
  }

  ngOnDestroy(): void {
    this.filterDebounceSub?.unsubscribe();
    if (this.timerInterval) {
      clearInterval(this.timerInterval);
    }
  }

  /** Hours before showtime required for self-service cancel (from server). */
  cancelHours(): number {
    return this.policy?.cancelBeforeShowtimeHours ?? FALLBACK_CANCEL_HOURS;
  }

  private pendingMinutes(): number {
    return this.policy?.pendingExpiryMinutes ?? FALLBACK_PENDING_MINUTES;
  }

  refreshOrders(): void {
    this.ticketService.getBookingPolicy().subscribe({
      next: p => {
        this.policy = p;
      },
      error: () => {}
    });
    this.runSearch();
  }

  onFilterChanged(): void {
    this.filterChange$.next();
  }

  private runSearch(): void {
    this.ticketService.searchMyOrders(this.buildSearchParams()).subscribe({
      next: orders => {
        this.allOrders = orders;
        this.rebuildRows();
      },
      error: (err: HttpErrorResponse) => {
        console.error(err);
        this.snackBar.open('Could not load your orders.', 'Close', { duration: 5000 });
        this.allOrders = [];
        this.rebuildRows();
      }
    });
  }

  private buildSearchParams(): MyOrdersSearchParams {
    const p: MyOrdersSearchParams = {};
    const id = this.orderIdSearch.trim();
    if (id) {
      p.orderIdContains = id;
    }
    if (this.statusFilter !== 'All') {
      p.status = this.statusFilter;
    }
    const m = this.movieSearch.trim();
    if (m) {
      p.movieName = m;
    }
    if (this.dateFilterKind === 'orderDay' && this.filterDate) {
      p.orderDay = this.filterDate;
    }
    if (this.dateFilterKind === 'showDay' && this.filterDate) {
      p.showDay = this.filterDate;
    }
    const minS = this.parsedOptionalInt(this.minSeatsInput);
    if (minS != null) {
      p.minSeats = minS;
    }
    const maxS = this.parsedOptionalInt(this.maxSeatsInput);
    if (maxS != null) {
      p.maxSeats = maxS;
    }
    return p;
  }

  hasActiveFilters(): boolean {
    if (this.orderIdSearch.trim()) {
      return true;
    }
    if (this.statusFilter !== 'All') {
      return true;
    }
    if (this.movieSearch.trim()) {
      return true;
    }
    if (this.dateFilterKind !== 'none' && !!this.filterDate) {
      return true;
    }
    if (this.parsedOptionalInt(this.minSeatsInput) != null) {
      return true;
    }
    if (this.parsedOptionalInt(this.maxSeatsInput) != null) {
      return true;
    }
    return false;
  }

  get summaryTotalSeats(): number {
    return this.allOrders.reduce((acc, o) => acc + (o.seats?.length ?? 0), 0);
  }

  /** Breakdown of statuses within the current result (handy when status = All). */
  get statusBreakdownLine(): string {
    const d = this.allOrders;
    if (!d.length) {
      return '';
    }
    const c = d.filter(o => o.orderStatus === 'Completed').length;
    const p = d.filter(o => o.orderStatus === 'Pending').length;
    const x = d.filter(o => o.orderStatus === 'Canceled').length;
    return `${c} completed · ${p} pending · ${x} canceled`;
  }

  /** Extra line when user is focused on completed + movie text filter. */
  get summaryMovieSeatsLine(): string {
    const q = this.movieSearch.trim().toLowerCase();
    if (!q) {
      return '';
    }
    const completed = this.allOrders.filter(o => o.orderStatus === 'Completed');
    if (completed.length === 0) {
      return '';
    }
    const seats = completed.reduce((acc, o) => acc + (o.seats?.length ?? 0), 0);
    return `${seats} seat(s) in ${completed.length} completed order(s) matching “${this.movieSearch.trim()}”.`;
  }

  trackByOrderId = (_: number, r: MyOrderRowVm): number => r.order.orderId;

  clearFilters(): void {
    this.orderIdSearch = '';
    this.statusFilter = 'All';
    this.movieSearch = '';
    this.dateFilterKind = 'none';
    this.filterDate = '';
    this.minSeatsInput = '';
    this.maxSeatsInput = '';
    this.runSearch();
  }

  setStatusQuick(s: 'All' | 'Completed' | 'Pending' | 'Canceled'): void {
    this.statusFilter = s;
    this.onFilterChanged();
  }

  private parsedOptionalInt(raw: string): number | null {
    const t = raw.trim();
    if (!t) {
      return null;
    }
    const n = parseInt(t, 10);
    return Number.isNaN(n) ? null : n;
  }

  private rebuildRows(): void {
    const h = this.cancelHours();
    this.rows = (this.allOrders || []).map(o => this.toRowVm(o, h));
    this.startLiveRefreshIfNeeded();
    this.cdr.markForCheck();
  }

  private startLiveRefreshIfNeeded(): void {
    if (this.timerInterval) {
      clearInterval(this.timerInterval);
      this.timerInterval = null;
    }
    const needsTimer = this.rows.some(r => r.needsLiveRefresh);
    if (needsTimer) {
      this.timerInterval = setInterval(() => {
        // Update only derived countdown strings; do not re-run API call.
        const h = this.cancelHours();
        for (const r of this.rows) {
          if (!r.needsLiveRefresh) continue;
          this.refreshLiveFields(r, h);
        }
        this.cdr.markForCheck();
      }, LIVE_REFRESH_MS);
    }
  }

  private toRowVm(order: MyOrderDetails, cancelHours: number): MyOrderRowVm {
    const ticketActive = order.ticketActive !== false;
    const seatCount = order.seats?.length ?? 0;
    const refunded = (order.payments ?? []).some(p => (p.paymentStatus || '').toLowerCase() === 'refunded');
    const showProceedToPayment = order.orderStatus === 'Pending' && ticketActive;
    const showCancelUi = ticketActive && (order.orderStatus === 'Pending' || order.orderStatus === 'Completed');
    const cancelState = cancelEligibility(order, cancelHours);
    const canCancelOrder = userMayCancelByPolicy(order, cancelHours);
    const cancelBlockedHint = cancelEligibilityMessage(cancelState, cancelHours);
    const cancelDeadline = cancellationWindowDeadline(order, cancelHours);
    const needsLiveRefresh =
      (order.orderStatus === 'Pending' && ticketActive) ||
      (showCancelUi && canCancelOrder);
    const row: MyOrderRowVm = {
      order,
      seatCount,
      ticketActive,
      refunded,
      pendingTimerText: '',
      pendingTimerExpired: false,
      showProceedToPayment,
      showCancelUi,
      canCancelOrder,
      cancelState,
      cancelBlockedHint,
      cancelDeadline,
      cancelCountdownLive: '',
      needsLiveRefresh
    };
    this.refreshLiveFields(row, cancelHours);
    return row;
  }

  private refreshLiveFields(row: MyOrderRowVm, cancelHours: number): void {
    row.pendingTimerText = this.computePendingTimerText(row.order);
    row.pendingTimerExpired = row.pendingTimerText.toLowerCase().includes('expired');
    row.cancelCountdownLive = row.showCancelUi ? formatCancelWindowRemaining(row.order, cancelHours) : '';
  }

  private computePendingTimerText(order: MyOrderDetails): string {
    if (order.ticketActive === false || order.orderStatus !== 'Pending' || !order.orderDate) {
      return '';
    }
    const orderDate = new Date(order.orderDate);
    const expiresAt = new Date(orderDate.getTime() + this.pendingMinutes() * 60 * 1000);
    const now = new Date();
    const remainingMs = expiresAt.getTime() - now.getTime();
    if (remainingMs <= 0) {
      return 'Payment window expired — order may be auto-canceled';
    }
    const totalSeconds = Math.floor(remainingMs / 1000);
    const minutes = Math.floor(totalSeconds / 60);
    const seconds = totalSeconds % 60;
    return `Complete payment within ${minutes}:${seconds.toString().padStart(2, '0')}`;
  }

  cancelOrder(orderId: number): void {
    if (!confirm('Are you sure you want to cancel this order?')) {
      return;
    }
    this.ticketService.cancelOrder(orderId).subscribe({
      next: () => {
        this.snackBar.open('Order canceled.', 'Close', { duration: 4000 });
        this.refreshOrders();
      },
      error: (error: HttpErrorResponse) => {
        const msg = extractApiErrorMessage(error, 'Failed to cancel order. Please try again.');
        this.snackBar.open(msg, 'Close', { duration: 7000 });
      }
    });
  }
}
