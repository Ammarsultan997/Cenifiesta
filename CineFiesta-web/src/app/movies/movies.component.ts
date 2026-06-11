import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import { MovieTicket } from '../movieticket.model';
import { TicketService } from '../ticket.service';

export interface MovieCard {
  movieName: string;
  filmId?: number;
  /** Catalog genre string (often comma-separated, e.g. "Action, Sci-Fi"). */
  genre?: string;
  representativeTicket: MovieTicket;
  /** Showtimes in the next 30 days (from today). */
  showtimeCount: number;
  hadPastScreening: boolean;
  hasUpcomingScreening: boolean;
}

@Component({
  selector: 'app-movies',
  templateUrl: './movies.component.html',
  styleUrls: ['./movies.component.css']
})
export class MoviesComponent implements OnInit {
  /** All films with screening stats (unfiltered). */
  movieCards: MovieCard[] = [];
  /** When true, list also includes films screened in the past with no upcoming showtimes. */
  includePastScreened = false;
  /** Free-text: title or any part of genre. */
  searchText = '';
  /** One catalog genre label, or empty for all. */
  selectedGenre = '';
  loading = false;

  constructor(
    private ticketService: TicketService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.loadDistinctMovies();
  }

  /** Distinct genre labels from the catalog (for dropdown). */
  get genreOptions(): string[] {
    const set = new Set<string>();
    for (const c of this.movieCards) {
      for (const g of this.splitGenreLabels(c.genre)) {
        set.add(g);
      }
    }
    return Array.from(set).sort((a, b) => a.localeCompare(b, undefined, { sensitivity: 'base' }));
  }

  /** Cards visible for schedule, genre, and text search. */
  get displayedMovieCards(): MovieCard[] {
    let list = this.movieCards.filter(c => {
      if (this.includePastScreened) {
        return c.hasUpcomingScreening || c.hadPastScreening;
      }
      return c.hasUpcomingScreening;
    });
    if (this.selectedGenre) {
      const sel = this.selectedGenre.toLowerCase();
      list = list.filter(c =>
        this.splitGenreLabels(c.genre).some(g => g.toLowerCase() === sel)
      );
    }
    const q = (this.searchText || '').trim().toLowerCase();
    if (q) {
      list = list.filter(c => this.matchesSearchQuery(c, q));
    }
    return list;
  }

  hasActiveSearchOrGenre(): boolean {
    return (this.searchText || '').trim().length > 0 || !!this.selectedGenre;
  }

  clearSearchFilters(): void {
    this.searchText = '';
    this.selectedGenre = '';
  }

  private splitGenreLabels(genre: string | undefined): string[] {
    if (!genre || typeof genre !== 'string') return [];
    return genre
      .split(/[,/&|]/)
      .map(s => s.trim())
      .filter(Boolean);
  }

  private matchesSearchQuery(card: MovieCard, q: string): boolean {
    const name = (card.movieName || '').toLowerCase();
    if (name.includes(q)) return true;
    const genreBlob = (card.genre || '').toLowerCase();
    if (genreBlob.includes(q)) return true;
    const ticketGenre = (card.representativeTicket && card.representativeTicket.genre || '').toLowerCase();
    if (ticketGenre.includes(q)) return true;
    return false;
  }

  private loadDistinctMovies(): void {
    this.loading = true;
    forkJoin({
      films: this.ticketService.getFilms(),
      /** Full list so we can tell past vs upcoming; counts still use “next 30 days” in aggregateTickets. */
      showtimes: this.ticketService.getShowtimes()
    }).subscribe({
      next: ({ films, showtimes }) => {
        const filmsList = films || [];
        const tickets = showtimes || [];
        const { countByFilmId, hadPastByFilmId, ticketSampleByFilmId, countByName, hadPastByName, ticketSampleByName } =
          this.aggregateTickets(tickets);
        this.movieCards = filmsList.map(f => {
          const name = f.movieName || 'Unknown';
          const fid = f.filmId;
          let showtimeCount = 0;
          let hadPastScreening = false;
          let sample: MovieTicket | undefined;
          if (fid != null) {
            showtimeCount = countByFilmId.get(fid) || 0;
            hadPastScreening = hadPastByFilmId.get(fid) || false;
            sample = ticketSampleByFilmId.get(fid);
          }
          if (showtimeCount === 0 && !hadPastScreening) {
            showtimeCount = countByName.get(name) || 0;
            hadPastScreening = hadPastByName.get(name) || false;
            sample = ticketSampleByName.get(name);
          }
          const representativeTicket = sample || {
            moviePoster: f.moviePoster || [],
            duration: f.duration,
            movieName: f.movieName,
            filmId: f.filmId
          } as MovieTicket;
          if (representativeTicket.filmId == null && f.filmId != null) {
            representativeTicket.filmId = f.filmId;
          }
          return {
            movieName: name,
            filmId: f.filmId,
            genre: f.genre,
            representativeTicket,
            showtimeCount,
            hadPastScreening,
            hasUpcomingScreening: showtimeCount > 0
          };
        });
        this.loading = false;
      },
      error: () => { this.loading = false; this.movieCards = []; }
    });
  }

  /**
   * Past = showtime before start of today. Upcoming window = today through today+30 (inclusive days).
   */
  private aggregateTickets(tickets: MovieTicket[]): {
    countByFilmId: Map<number, number>;
    hadPastByFilmId: Map<number, boolean>;
    ticketSampleByFilmId: Map<number, MovieTicket>;
    countByName: Map<string, number>;
    hadPastByName: Map<string, boolean>;
    ticketSampleByName: Map<string, MovieTicket>;
  } {
    const dayStart = new Date();
    dayStart.setHours(0, 0, 0, 0);
    const windowEnd = new Date(dayStart);
    windowEnd.setDate(windowEnd.getDate() + 30);
    windowEnd.setHours(23, 59, 59, 999);

    const countByFilmId = new Map<number, number>();
    const hadPastByFilmId = new Map<number, boolean>();
    const ticketSampleByFilmId = new Map<number, MovieTicket>();
    const countByName = new Map<string, number>();
    const hadPastByName = new Map<string, boolean>();
    const ticketSampleByName = new Map<string, MovieTicket>();

    for (const t of tickets) {
      if (!t.showTime) continue;
      const st = new Date(t.showTime);
      if (isNaN(st.getTime())) continue;
      const inPast = st < dayStart;
      const inUpcoming30 = st >= dayStart && st <= windowEnd;

      if (t.filmId != null) {
        if (inPast) {
          hadPastByFilmId.set(t.filmId, true);
        }
        if (inUpcoming30) {
          countByFilmId.set(t.filmId, (countByFilmId.get(t.filmId) || 0) + 1);
          ticketSampleByFilmId.set(t.filmId, t);
        } else if (inPast && !ticketSampleByFilmId.has(t.filmId)) {
          ticketSampleByFilmId.set(t.filmId, t);
        }
      }
      const name = t.movieName || 'Unknown';
      if (inPast) {
        hadPastByName.set(name, true);
      }
      if (inUpcoming30) {
        countByName.set(name, (countByName.get(name) || 0) + 1);
        ticketSampleByName.set(name, t);
      } else if (inPast && !ticketSampleByName.has(name)) {
        ticketSampleByName.set(name, t);
      }
    }
    return {
      countByFilmId,
      hadPastByFilmId,
      ticketSampleByFilmId,
      countByName,
      hadPastByName,
      ticketSampleByName
    };
  }

  private formatDate(d: Date): string {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  goToSchedule(movieName: string): void {
    this.router.navigate(['/'], { queryParams: { movie: movieName } });
  }

  goToFilmDetails(card: MovieCard): void {
    const q: Record<string, string | number> = { name: card.movieName };
    if (card.filmId != null) {
      q.filmId = card.filmId;
    }
    this.router.navigate(['/movies/film'], { queryParams: q });
  }

  /** Poster URL for list: use lightweight /posters/{id}/image when posterId present, else existing url. */
  getPosterUrl(poster: any): string | null {
    if (!poster) return null;
    if (poster.url) return poster.url;
    if (poster.posterId != null) return this.ticketService.getPosterImageUrl(poster.posterId);
    return null;
  }

  /** First poster from a movie card (Angular 10 template cannot use ?.[0]). */
  getPosterUrlForCard(card: MovieCard): string {
    const poster = card && card.representativeTicket && card.representativeTicket.moviePoster && card.representativeTicket.moviePoster[0];
    return this.getPosterUrl(poster) || 'assets/Images/b2-movie.jpg';
  }

  /** Short status when the expanded filter is on (past vs current schedule). */
  scheduleStatusLine(card: MovieCard): string | null {
    if (!this.includePastScreened) return null;
    if (card.hasUpcomingScreening && card.hadPastScreening) {
      return 'Still on the schedule';
    }
    if (card.hasUpcomingScreening && !card.hadPastScreening) {
      return null;
    }
    if (!card.hasUpcomingScreening && card.hadPastScreening) {
      return 'Previously screened — not on the schedule';
    }
    return null;
  }
}
