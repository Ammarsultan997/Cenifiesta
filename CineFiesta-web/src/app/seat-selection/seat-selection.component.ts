import { Component, OnDestroy, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { EMPTY, Subscription, timer } from 'rxjs';
import { switchMap } from 'rxjs/operators';
import { MovieTicket } from '../movieticket.model';
import { TicketService } from '../ticket.service';
import { UserAuthService } from '../user-auth.service';

export interface SeatRow {
  row: string;
  seats: any[];
}

const MAX_SEATS_PER_ORDER = 10;
/** Refresh seat map so other customers' holds / sales stay accurate while this page is open */
const SEAT_MAP_REFRESH_MS = 12000;

@Component({
  selector: 'app-seat-selection',
  templateUrl: './seat-selection.component.html',
  styleUrls: ['./seat-selection.component.css']
})
export class SeatSelectionComponent implements OnInit, OnDestroy {
  ticketId: number | undefined;
  availableSeats: any[] = [];
  seatRows: SeatRow[] = [];
  selectedSeats: number[] = [];
  movieTicket: MovieTicket | undefined;
  maxSeatsMessage: string | null = null;
  mapLoadError: string | null = null;

  private querySub?: Subscription;
  private refreshSub?: Subscription;

  constructor(
    private ticketService: TicketService,
    private route: ActivatedRoute,
    private router: Router,
    private userAuthService: UserAuthService
  ) {}

  ngOnInit(): void {
    this.querySub = this.route.queryParams.subscribe(params => {
      this.stopRefreshTimer();
      const raw = params['ticketId'];
      const nextId = raw != null && raw !== '' ? +raw : undefined;
      if (nextId !== this.ticketId) {
        this.selectedSeats = [];
        this.maxSeatsMessage = null;
      }
      this.ticketId = Number.isFinite(nextId as number) ? nextId : undefined;

      if (!this.ticketId) {
        this.mapLoadError = 'No showtime was selected. Pick a film and showtime from the schedule.';
        this.movieTicket = undefined;
        this.availableSeats = [];
        this.seatRows = [];
        this.stopRefreshTimer();
        return;
      }

      this.ticketService.GetTicketById(this.ticketId.toString()).subscribe(
        (ticket: MovieTicket) => {
          this.movieTicket = ticket;
          this.mapLoadError = null;
          this.loadAvailableSeats();
          this.startRefreshTimer();
        },
        () => {
          this.movieTicket = undefined;
          this.mapLoadError = 'Could not load this showtime. It may have been removed.';
          this.availableSeats = [];
          this.seatRows = [];
          this.stopRefreshTimer();
        }
      );
    });
  }

  ngOnDestroy(): void {
    this.querySub?.unsubscribe();
    this.stopRefreshTimer();
  }

  private startRefreshTimer(): void {
    this.stopRefreshTimer();
    this.refreshSub = timer(SEAT_MAP_REFRESH_MS, SEAT_MAP_REFRESH_MS)
      .pipe(
        switchMap(() =>
          this.ticketId != null
            ? this.ticketService.getSeatsAvailableForShowtime(this.ticketId)
            : EMPTY
        )
      )
      .subscribe(
        seats => this.applySeatMap(seats, true),
        () => {}
      );
  }

  private stopRefreshTimer(): void {
    this.refreshSub?.unsubscribe();
    this.refreshSub = undefined;
  }

  loadAvailableSeats(): void {
    if (!this.ticketId) {
      return;
    }
    this.ticketService.getSeatsAvailableForShowtime(this.ticketId).subscribe(
      seats => {
        this.mapLoadError = null;
        this.applySeatMap(seats, false);
      },
      err => {
        const msg = err?.error?.message || err?.message || '';
        if (err?.status === 400 && typeof msg === 'string' && msg.toLowerCase().includes('passed')) {
          this.mapLoadError = 'This showtime has already started or ended. Please choose another screening.';
        } else {
          this.mapLoadError = 'Could not load the seat map. Try again or pick another showtime.';
        }
        this.availableSeats = [];
        this.seatRows = [];
      }
    );
  }

  /**
   * Server is the source of truth: {@code availableForShowtime} includes sold seats for this screening
   * and active short-holds by other users. {@code seatHeldByYou} marks your reservation timer hold.
   */
  private applySeatMap(seats: any[], fromTimer: boolean): void {
    this.availableSeats = seats;
    this.buildSeatRows();
    if (fromTimer) {
      this.selectedSeats = this.selectedSeats.filter(id => {
        const s = this.availableSeats.find(x => x.seatId === id);
        return s && s.availableForShowtime === true;
      });
    }
  }

  buildSeatRows(): void {
    const rowMap = new Map<string, any[]>();
    for (const seat of this.availableSeats) {
      let row: string;
      let colNum: number;
      if (seat.rowIndex != null && seat.colIndex != null) {
        row = String.fromCharCode(65 + seat.rowIndex);
        colNum = seat.colIndex;
      } else {
        const sn = seat.seatNumber || '';
        row = sn.charAt(0) || 'A';
        const colPart = sn.substring(1);
        colNum = parseInt(colPart, 10) || 0;
      }
      if (!rowMap.has(row)) {
        rowMap.set(row, []);
      }
      rowMap.get(row)!.push({ ...seat, _colNum: colNum });
    }
    this.seatRows = [];
    const sortedRows = Array.from(rowMap.keys()).sort();
    for (const row of sortedRows) {
      const seats = rowMap.get(row)!;
      seats.sort((a, b) => a._colNum - b._colNum);
      this.seatRows.push({ row, seats });
    }
  }

  isSeatSelectable(seat: any): boolean {
    return seat.availableForShowtime === true;
  }

  isYourHold(seat: any): boolean {
    return seat.seatHeldByYou === true;
  }

  toggleSeat(seat: any): void {
    if (!this.isSeatSelectable(seat)) {
      return;
    }
    const seatId = seat.seatId;
    const index = this.selectedSeats.indexOf(seatId);
    if (index === -1) {
      if (this.selectedSeats.length >= MAX_SEATS_PER_ORDER) {
        this.maxSeatsMessage = `Maximum ${MAX_SEATS_PER_ORDER} seats per order.`;
        return;
      }
      this.maxSeatsMessage = null;
      this.selectedSeats.push(seatId);
    } else {
      this.maxSeatsMessage = null;
      this.selectedSeats.splice(index, 1);
    }
  }

  proceedToCheckout(): void {
    if (!this.ticketId) {
      return;
    }
    if (this.selectedSeats.length === 0) {
      alert('Please select at least one seat.');
      return;
    }
    if (!this.userAuthService.isLoggedIn()) {
      const returnUrl = this.router.url;
      this.router.navigate(['/login'], { queryParams: { returnUrl } });
      return;
    }
    this.ticketService.reserveSeatsForShowtime(this.ticketId, this.selectedSeats).subscribe(
      () => {
        this.router.navigate(['/buyTicket'], {
          queryParams: {
            isSingleTicketCheckout: true,
            id: this.ticketId,
            seatIds: this.selectedSeats.join(','),
            cartId: this.route.snapshot.queryParams['cartId']
          }
        });
      },
      err => {
        const status = err?.status;
        if (status === 401 || status === 403) {
          alert('Please log in with a user account to book tickets.');
          const returnUrl = this.router.url;
          this.router.navigate(['/login'], { queryParams: { returnUrl } });
          return;
        }
        const msg = err?.error?.message || 'Some seats were just taken. Please choose again.';
        alert(msg);
        this.loadAvailableSeats();
      }
    );
  }
}
