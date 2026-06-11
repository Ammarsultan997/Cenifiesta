import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { Film } from '../film.model';
import { TicketService } from '../ticket.service';
import { ImageProcessingService } from '../image-processing.service';
import { MatSnackBar } from '@angular/material/snack-bar';

@Component({
  selector: 'app-admin-films',
  templateUrl: './admin-films.component.html',
  styleUrls: ['./admin-films.component.css']
})
export class AdminFilmsComponent implements OnInit {
  films: Film[] = [];
  loading = false;

  constructor(
    private ticketService: TicketService,
    private imageProcessing: ImageProcessingService,
    private router: Router,
    private snackBar: MatSnackBar
  ) {}

  ngOnInit(): void {
    this.loadFilms();
  }

  loadFilms(): void {
    this.loading = true;
    this.ticketService.getFilms().subscribe({
      next: (list) => {
        this.films = (list || []).map((f: any) => this.imageProcessing.createFilmImages(f));
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.films = [];
      }
    });
  }

  addFilm(): void {
    this.router.navigate(['/admin/films/add']);
  }

  editFilm(filmId: number): void {
    this.router.navigate(['/admin/films/edit', filmId]);
  }

  addShowtimesForFilm(filmId: number): void {
    this.router.navigate(['/addNewTicket'], { queryParams: { filmId } });
  }

  deleteFilm(film: Film): void {
    if (!film.filmId) return;
    if (!confirm(`Delete film "${film.movieName}"? This may fail if showtimes exist.`)) return;
    this.ticketService.deleteFilm(film.filmId).subscribe({
      next: () => {
        this.snackBar.open('Film deleted.', 'Close', { duration: 3000 });
        this.loadFilms();
      },
      error: (err) => {
        this.snackBar.open(err?.error?.message || 'Failed to delete film. It may have showtimes.', 'Close', { duration: 4000 });
      }
    });
  }

  /** Poster image URL: use API URL by posterId when present, else inline url from upload. */
  getPosterUrl(film: any): string | null {
    const poster = film?.moviePoster && film.moviePoster[0];
    if (!poster) return null;
    if (poster.posterId != null) return this.ticketService.getPosterImageUrl(poster.posterId);
    return poster.url ?? null;
  }
}
