import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { forkJoin, of } from 'rxjs';
import { catchError, finalize } from 'rxjs/operators';
import { FilmReviewsResponse } from '../film-reviews.model';
import { LiveRatings } from '../live-ratings.model';
import { Film } from '../film.model';
import { MovieTicket } from '../movieticket.model';
import { TicketService } from '../ticket.service';
import { UserAuthService } from '../user-auth.service';

@Component({
  selector: 'app-film-detail',
  templateUrl: './film-detail.component.html',
  styleUrls: ['./film-detail.component.css']
})
export class FilmDetailComponent implements OnInit {
  movieName: string | null = null;
  filmId: number | null = null;
  film: Film | null = null;
  ticket: MovieTicket | null = null;
  showtimeCount = 0;
  reviewsData: FilmReviewsResponse | null = null;
  liveRatings: LiveRatings | null = null;
  liveRatingsLoading = false;
  loading = true;
  notFound = false;

  newReviewStars = 5;
  newReviewComment = '';
  reviewSubmitting = false;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private ticketService: TicketService,
    public userAuthService: UserAuthService,
    private snackBar: MatSnackBar
  ) {}

  ngOnInit(): void {
    this.route.queryParams.subscribe(() => {
      this.loadFilmDetails();
    });
  }

  private loadFilmDetails(): void {
    const params = this.route.snapshot.queryParamMap;
    const filmIdStr = params.get('filmId');
    const name = params.get('name');
    this.movieName = name;
    this.loading = true;
    this.notFound = false;
    this.film = null;
    this.filmId = null;
    this.reviewsData = null;
    this.liveRatings = null;
    this.liveRatingsLoading = false;
    this.ticket = null;

    const today = new Date();
    const to = new Date(today);
    to.setDate(today.getDate() + 30);
    const fromStr = this.formatDate(today);
    const toStr = this.formatDate(to);
    const showtimes$ = this.ticketService.getShowtimes(fromStr, toStr).pipe(
      catchError(() => of([] as MovieTicket[]))
    );

    if (filmIdStr != null && filmIdStr !== '') {
      const id = +filmIdStr;
      if (Number.isNaN(id)) {
        this.finishNotFound();
        return;
      }
      this.filmId = id;
      forkJoin({
        film: this.ticketService.getFilmById(id).pipe(catchError(() => of(null as Film | null))),
        reviews: this.ticketService.getFilmReviews(id).pipe(
          catchError(() =>
            of({ viewerAverageStars: 0, viewerReviewCount: 0, reviews: [] } as FilmReviewsResponse)
          )
        ),
        showtimes: showtimes$
      }).subscribe({
        next: ({ film, reviews, showtimes }) => {
          if (!film) {
            this.finishNotFound();
            return;
          }
          this.applyFilmShowtimesAndReviews(film, showtimes || [], reviews);
          this.loading = false;
        },
        error: () => this.finishNotFound()
      });
      return;
    }

    if (name) {
      showtimes$.subscribe(showtimes => {
        const list = showtimes || [];
        const forMovie = list.filter(t => (t.movieName || '') === name);
        if (forMovie.length > 0 && forMovie[0].filmId != null) {
          const id = forMovie[0].filmId as number;
          this.filmId = id;
          forkJoin({
            film: this.ticketService.getFilmById(id).pipe(catchError(() => of(null as Film | null))),
            reviews: this.ticketService.getFilmReviews(id).pipe(
              catchError(() =>
                of({ viewerAverageStars: 0, viewerReviewCount: 0, reviews: [] } as FilmReviewsResponse)
              )
            )
          }).subscribe({
            next: ({ film, reviews }) => {
              if (film) {
                this.applyFilmShowtimesAndReviews(film, list, reviews);
              } else {
                this.ticket = forMovie[0];
                this.showtimeCount = forMovie.length;
                this.reviewsData = reviews;
                const tid = forMovie[0].filmId;
                if (tid != null) {
                  this.fetchLiveRatings(tid);
                } else {
                  this.liveRatings = null;
                }
              }
              this.loading = false;
            },
            error: () => {
              this.ticket = forMovie[0];
              this.showtimeCount = forMovie.length;
              this.loading = false;
              const tid = forMovie[0].filmId;
              if (tid != null) {
                this.fetchLiveRatings(tid);
              } else {
                this.liveRatings = null;
              }
            }
          });
          return;
        }
        this.ticketService.getFilms().subscribe({
          next: films => {
            const f = (films || []).find(x => (x.movieName || '') === name);
            if (f && f.filmId != null) {
              this.filmId = f.filmId;
              forkJoin({
                film: this.ticketService.getFilmById(f.filmId).pipe(
                  catchError(() => of(f as Film))
                ),
                reviews: this.ticketService.getFilmReviews(f.filmId).pipe(
                  catchError(() =>
                    of({ viewerAverageStars: 0, viewerReviewCount: 0, reviews: [] } as FilmReviewsResponse)
                  )
                )
              }).subscribe({
                next: ({ film, reviews }) => {
                  this.applyFilmShowtimesAndReviews(film, list, reviews);
                  this.loading = false;
                },
                error: () => this.finishNotFound()
              });
            } else {
              this.finishNotFound();
            }
          },
          error: () => this.finishNotFound()
        });
      });
      return;
    }

    this.finishNotFound();
  }

  private applyFilmShowtimesAndReviews(film: Film, showtimes: MovieTicket[], reviews: FilmReviewsResponse): void {
    this.film = film;
    this.movieName = film.movieName;
    this.filmId = film.filmId ?? null;
    const fid = film.filmId;
    const matching =
      fid != null
        ? showtimes.filter(t => t.filmId === fid || (t.movieName || '') === (film.movieName || ''))
        : showtimes.filter(t => (t.movieName || '') === (film.movieName || ''));
    this.showtimeCount = matching.length;
    this.ticket = matching.length > 0 ? matching[0] : this.filmToTicket(film);
    this.reviewsData = reviews;
    if (fid != null) {
      this.fetchLiveRatings(fid);
    } else {
      this.liveRatings = null;
    }
  }

  private fetchLiveRatings(filmId: number): void {
    this.liveRatingsLoading = true;
    this.liveRatings = null;
    this.ticketService
      .getFilmLiveRatings(filmId)
      .pipe(
        catchError(() =>
          of({ available: false, source: 'none', message: 'Could not load live ratings.' } as LiveRatings)
        ),
        finalize(() => {
          this.liveRatingsLoading = false;
        })
      )
      .subscribe(lr => {
        this.liveRatings = lr;
      });
  }

  private finishNotFound(): void {
    this.notFound = true;
    this.loading = false;
    this.liveRatings = null;
    this.liveRatingsLoading = false;
  }

  private filmToTicket(f: Film): MovieTicket {
    return {
      movieName: f.movieName || '',
      genre: f.genre,
      director: f.director,
      actors: f.actors,
      language: f.language,
      description: f.description,
      duration: f.duration,
      filmId: f.filmId,
      actualPrice: 0,
      discountedPrice: 0,
      moviePoster: f.moviePoster || []
    } as MovieTicket;
  }

  private formatDate(d: Date): string {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  goToSchedule(): void {
    if (this.movieName) {
      this.router.navigate(['/'], { queryParams: { movie: this.movieName } });
    }
  }

  goBackToMovies(): void {
    this.router.navigate(['/movies']);
  }

  getPosterUrl(poster: any): string | null {
    if (!poster) return null;
    if (poster.url) return poster.url;
    if (poster.posterId != null) return this.ticketService.getPosterImageUrl(poster.posterId);
    return null;
  }

  getPosterUrlForTicket(ticket: MovieTicket | null): string {
    const poster = ticket && ticket.moviePoster && ticket.moviePoster[0];
    return this.getPosterUrl(poster) || 'assets/Images/b2-movie.jpg';
  }

  hasExternalRatings(): boolean {
    const f = this.film;
    if (!f) return false;
    return (
      f.imdbRating != null ||
      !!f.rottenTomatoesCritics ||
      !!f.rottenTomatoesAudience ||
      f.metacriticScore != null
    );
  }

  hasLiveOmdbScores(): boolean {
    const lr = this.liveRatings;
    if (!lr || !lr.available) {
      return false;
    }
    return (
      lr.imdbRating != null ||
      !!lr.rottenTomatoesCritics ||
      !!lr.rottenTomatoesAudience ||
      lr.metacriticScore != null
    );
  }

  setStarRating(n: number): void {
    this.newReviewStars = n;
  }

  submitReview(): void {
    if (this.filmId == null) {
      return;
    }
    if (!this.userAuthService.isLoggedIn()) {
      this.snackBar.open('Please log in to post a review.', 'Close', { duration: 4000 });
      return;
    }
    const text = (this.newReviewComment || '').trim();
    if (!text) {
      this.snackBar.open('Please write a comment.', 'Close', { duration: 3000 });
      return;
    }
    this.reviewSubmitting = true;
    this.ticketService.postFilmReview(this.filmId, { stars: this.newReviewStars, comment: text }).subscribe({
      next: () => {
        this.snackBar.open('Your review was saved.', 'Close', { duration: 3500 });
        this.newReviewComment = '';
        this.reloadReviews();
        this.reviewSubmitting = false;
      },
      error: (err: HttpErrorResponse) => {
        const msg = (err.error && err.error.message) || 'Could not save review.';
        this.snackBar.open(msg, 'Close', { duration: 5000 });
        this.reviewSubmitting = false;
      }
    });
  }

  private reloadReviews(): void {
    if (this.filmId == null) return;
    this.ticketService.getFilmReviews(this.filmId).subscribe({
      next: r => (this.reviewsData = r),
      error: () => {}
    });
  }

  formatReviewDate(iso: string): string {
    try {
      const d = new Date(iso);
      return d.toLocaleString();
    } catch {
      return iso;
    }
  }

  imdbSearchUrl(): string {
    const q = encodeURIComponent(this.ticket?.movieName || '');
    return `https://www.imdb.com/find?q=${q}`;
  }

  rottenTomatoesSearchUrl(): string {
    const q = encodeURIComponent(this.ticket?.movieName || '');
    return `https://www.rottentomatoes.com/search?search=${q}`;
  }

  metacriticSearchUrl(): string {
    const q = encodeURIComponent(this.ticket?.movieName || '');
    return `https://www.metacritic.com/search/${q}`;
  }
}
