import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { Router } from '@angular/router';
import { map } from 'rxjs/operators';
import { ImageProcessingService } from '../image-processing.service';
import { MovieTicket } from '../movieticket.model';
import { ShowMoviePosterDialogComponent } from '../show-movie-poster-dialog/show-movie-poster-dialog.component';
import { TicketService } from '../ticket.service';

@Component({
  selector: 'app-show-all-tickets',
  templateUrl: './show-all-tickets.component.html',
  styleUrls: ['./show-all-tickets.component.css']
})
export class ShowAllTicketsComponent implements OnInit {
  ticketDetails: MovieTicket[] = [];

  constructor(
    private ticketService: TicketService,
    public posterDialog: MatDialog,
    private imageProcessing: ImageProcessingService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.getAllTickets();
  }

  getAllTickets() {
    this.ticketService.getAllTickets()
      .pipe(
        map((tickets: MovieTicket[]) => tickets.map(ticket => this.imageProcessing.createImages(ticket)))
      )
      .subscribe(data => this.ticketDetails = data);
  }

  formatShowTime(showTime: string | undefined): string {
    if (!showTime) return '—';
    const d = new Date(showTime);
    return d.toLocaleString(undefined, {
      year: 'numeric',
      month: 'short',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
  }

  confirmDeleteTicket(mt: MovieTicket): void {
    if (!mt.ticketId) return;
    const when = this.formatShowTime(mt.showTime);
    const msg = `Remove this showtime?\n\n${mt.movieName} — ${when}\n\nThis cannot be undone. Showtimes that already have orders cannot be deleted.`;
    if (!confirm(msg)) return;
    this.deleteTicket(mt.ticketId);
  }

  public deleteTicket(ticketId: number | undefined) {
    if (ticketId) {
      this.ticketService.deleteTicket(ticketId).subscribe(
        () => {
          this.getAllTickets();
        },
        (error: HttpErrorResponse) => {
          const msg = (error.error && typeof error.error === 'object' && error.error.message)
            ? error.error.message
            : 'Failed to delete showtime. Please try again.';
          alert(msg);
        }
      );
    }
  }

  showPoster(movieticket: MovieTicket) {
    this.posterDialog.open(ShowMoviePosterDialogComponent, {
      data: { images: movieticket.moviePoster },
      height: '500px',
      width: '800px',
      disableClose: false
    });
  }

  editTicket(mt: MovieTicket) {
    const filmId = mt.filmId;
    this.router.navigate(['/addNewTicket'], {
      queryParams: filmId != null ? { filmId } : {}
    });
  }
}