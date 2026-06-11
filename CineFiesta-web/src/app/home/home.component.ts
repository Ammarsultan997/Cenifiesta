import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { forkJoin } from 'rxjs';
import { MovieTicket } from '../movieticket.model';
import { TicketService } from '../ticket.service';
import { UserAuthService } from '../user-auth.service';

export interface ScheduleDay {
  label: string;
  dateStr: string; // YYYY-MM-DD
}

export interface MovieGroup {
  movieName: string;
  showtimes: MovieTicket[];
}

export interface Branch {
  branchId: number;
  branchName: string;
  address?: string;
}

export interface MovieCard {
  movieName: string;
  filmId?: number;
  representativeTicket: MovieTicket;
  showtimeCount: number;
}

@Component({
  selector: 'app-home',
  templateUrl: './home.component.html',
  styleUrls: ['./home.component.css']
})
export class HomeComponent implements OnInit {
  selectedDateStr = '';
  days: ScheduleDay[] = [];
  movieGroups: MovieGroup[] = [];
  filterMovieName: string | null = null;
  loading = false;
  branches: Branch[] = [];
  selectedBranchId: number | null = null;
  /** All films for carousel (next 30 days) */
  movieCards: MovieCard[] = [];
  carouselLoading = false;

  constructor(
    private ticketService: TicketService,
    private router: Router,
    private route: ActivatedRoute,
    public userAuthService: UserAuthService,
    private snackBar: MatSnackBar
  ) {}

  ngOnInit(): void {
    this.buildDaySelector();
    this.loadShowtimesForSelectedDate();
    this.loadAllFilmsForCarousel();
    this.ticketService.getBranches().subscribe({
      next: (list) => { this.branches = list || []; },
      error: () => { this.branches = []; }
    });
    this.route.queryParams.subscribe(params => {
      this.filterMovieName = params['movie'] || null;
      this.loadShowtimesForSelectedDate();
    });
  }

  private loadAllFilmsForCarousel(): void {
    this.carouselLoading = true;
    const today = new Date();
    const to = new Date(today);
    to.setDate(today.getDate() + 30);
    const fromStr = this.formatDateStr(today);
    const toStr = this.formatDateStr(to);
    forkJoin({
      films: this.ticketService.getFilms(),
      showtimes: this.ticketService.getShowtimes(fromStr, toStr)
    }).subscribe({
      next: ({ films, showtimes }) => {
        const filmsList = films || [];
        const tickets = showtimes || [];
        const countByName = new Map<string, number>();
        const ticketByName = new Map<string, MovieTicket>();
        for (const t of tickets) {
          const name = t.movieName || 'Unknown';
          countByName.set(name, (countByName.get(name) || 0) + 1);
          if (!ticketByName.has(name)) ticketByName.set(name, t);
        }
        this.movieCards = filmsList.map(f => {
          const name = f.movieName || 'Unknown';
          const representativeTicket = ticketByName.get(name) || {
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
            representativeTicket,
            showtimeCount: countByName.get(name) || 0
          };
        });
        this.carouselLoading = false;
      },
      error: () => { this.carouselLoading = false; this.movieCards = []; }
    });
  }

  goToFilmDetails(card: MovieCard): void {
    const q: Record<string, string | number> = { name: card.movieName };
    if (card.filmId != null) {
      q.filmId = card.filmId;
    }
    this.router.navigate(['/movies/film'], { queryParams: q });
  }

  filmDetailParamsForGroup(group: MovieGroup): Record<string, string | number> {
    const q: Record<string, string | number> = { name: group.movieName };
    const id = group.showtimes[0] && group.showtimes[0].filmId;
    if (id != null) {
      q.filmId = id;
    }
    return q;
  }

  goToScheduleForFilm(movieName: string): void {
    this.router.navigate(['/'], { queryParams: { movie: movieName } });
  }

  /** Poster URL for list: use lightweight /posters/{id}/image when posterId present, else existing url. */
  getPosterUrl(poster: any): string | null {
    if (!poster) return null;
    if (poster.url) return poster.url;
    if (poster.posterId != null) return this.ticketService.getPosterImageUrl(poster.posterId);
    return null;
  }

  /** First poster from a carousel/schedule card (Angular 10 template cannot use ?.[0]). */
  getPosterUrlForCard(card: MovieCard): string {
    const poster = card && card.representativeTicket && card.representativeTicket.moviePoster && card.representativeTicket.moviePoster[0];
    return this.getPosterUrl(poster) || 'assets/Images/b2-movie.jpg';
  }

  /** First poster from a schedule group (Angular 10 template cannot use ?.[0]). */
  getPosterUrlForGroup(group: MovieGroup): string {
    const firstShowtime = group && group.showtimes && group.showtimes[0];
    const poster = firstShowtime && firstShowtime.moviePoster && firstShowtime.moviePoster[0];
    return this.getPosterUrl(poster) || 'assets/Images/b2-movie.jpg';
  }

  /** Chunk films into slides of 4 for the carousel */
  getCarouselSlides(): MovieCard[][] {
    const size = 4;
    const slides: MovieCard[][] = [];
    for (let i = 0; i < this.movieCards.length; i += size) {
      slides.push(this.movieCards.slice(i, i + size));
    }
    return slides;
  }

  private buildDaySelector(): void {
    const today = new Date();
    const dayLabels = ['Today', 'Tomorrow'];
    this.days = [];
    for (let i = 0; i < 7; i++) {
      const d = new Date(today);
      d.setDate(today.getDate() + i);
      const dateStr = this.formatDateStr(d);
      const label = i === 0 ? dayLabels[0] : i === 1 ? dayLabels[1] : this.formatDayLabel(d);
      this.days.push({ label, dateStr });
    }
    this.selectedDateStr = this.days[0].dateStr;
  }

  private formatDateStr(d: Date): string {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  private formatDayLabel(d: Date): string {
    const days = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
    const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
    return `${days[d.getDay()]}, ${months[d.getMonth()]} ${d.getDate()}`;
  }

  selectBranch(branchId: number | null): void {
    this.selectedBranchId = branchId;
    this.loadShowtimesForSelectedDate();
  }

  selectDay(dateStr: string): void {
    this.selectedDateStr = dateStr;
    this.loadShowtimesForSelectedDate();
  }

  loadShowtimesForSelectedDate(): void {
    if (!this.selectedDateStr) return;
    this.loading = true;
    this.ticketService.getShowtimes(this.selectedDateStr, this.selectedDateStr).subscribe({
      next: (tickets) => {
        this.buildMovieGroups(tickets);
        this.loading = false;
      },
      error: () => { this.loading = false; this.movieGroups = []; }
    });
  }

  private buildMovieGroups(tickets: MovieTicket[]): void {
    let list = tickets;
    if (this.selectedBranchId != null) {
      list = tickets.filter(t => t.salle?.branch?.branchId === this.selectedBranchId);
    }
    const byName = new Map<string, MovieTicket[]>();
    for (const t of list) {
      const name = t.movieName || 'Unknown';
      if (!byName.has(name)) byName.set(name, []);
      byName.get(name)!.push(t);
    }
    this.movieGroups = [];
    byName.forEach((showtimes, movieName) => {
      if (this.filterMovieName && movieName !== this.filterMovieName) return;
      this.movieGroups.push({
        movieName,
        showtimes: showtimes.sort((a, b) => (a.showTime || '').localeCompare(b.showTime || ''))
      });
    });
  }

  getTimeLabel(t: MovieTicket): string {
    if (!t.showTime) return '';
    const d = new Date(t.showTime);
    return d.toLocaleTimeString('en-US', { hour: '2-digit', minute: '2-digit', hour12: false });
  }

  getSelectedBranchName(): string {
    if (this.selectedBranchId == null) return '';
    const b = this.branches.find(x => x.branchId === this.selectedBranchId);
    return b ? b.branchName : String(this.selectedBranchId);
  }

  getBranchScreenLabel(t: MovieTicket): string {
    const branch = t.salle?.branch?.branchName;
    const screen = t.salle?.salleName;
    if (branch && screen) return `${branch} – ${screen}`;
    return screen || '';
  }

  onShowtimeClick(ticketId: number | undefined): void {
    if (!ticketId) return;
    if (!this.userAuthService.isLoggedIn()) {
      this.router.navigate(['/login'], { queryParams: { returnUrl: `/seat-selection?ticketId=${ticketId}` } });
      return;
    }
    this.router.navigate(['/seat-selection'], { queryParams: { ticketId } });
  }

  addToCart(ticketId: number | undefined): void {
    if (!ticketId) return;
    if (!this.userAuthService.isLoggedIn()) {
      this.router.navigate(['/login'], { queryParams: { returnUrl: this.router.url } });
      return;
    }
    this.ticketService.addToCart(ticketId).subscribe({
      next: () => {
        const ref = this.snackBar.open('Added to cart', 'View cart', { duration: 4000 });
        ref.onAction().subscribe(() => this.router.navigate(['/cart']));
      },
      error: (err) => {
        const msg = err?.error?.message || 'Could not add to cart. Please try again.';
        this.snackBar.open(msg, 'Close', { duration: 5000 });
      }
    });
  }
}
