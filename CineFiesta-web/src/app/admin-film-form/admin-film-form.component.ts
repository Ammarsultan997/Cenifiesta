import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { NgForm } from '@angular/forms';
import { Film } from '../film.model';
import { TicketService } from '../ticket.service';
import { ImageProcessingService } from '../image-processing.service';
import { FileHandle } from '../file-handle.model';
import { DomSanitizer } from '@angular/platform-browser';
import { MatSnackBar } from '@angular/material/snack-bar';

@Component({
  selector: 'app-admin-film-form',
  templateUrl: './admin-film-form.component.html',
  styleUrls: ['./admin-film-form.component.css']
})
export class AdminFilmFormComponent implements OnInit {
  film: Film = {
    movieName: '',
    genre: '',
    director: '',
    actors: '',
    language: '',
    description: '',
    duration: '',
    moviePoster: []
  };
  /** Duration as separate fields for easier input; synced to film.duration on submit. */
  durationHours = 0;
  durationMinutes = 0;
  isEdit = false;
  filmId: number | null = null;
  submitting = false;
  loading = false;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private ticketService: TicketService,
    private imageProcessing: ImageProcessingService,
    private sanitizer: DomSanitizer,
    private snackBar: MatSnackBar
  ) {}

  ngOnInit(): void {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.isEdit = true;
      this.filmId = +id;
      this.loading = true;
      this.ticketService.getFilmById(this.filmId).subscribe({
        next: (f: any) => {
          this.loading = false;
          const processed = this.imageProcessing.createFilmImages({ ...f });
          this.film = {
            filmId: processed.filmId,
            movieName: processed.movieName || '',
            genre: processed.genre || '',
            director: processed.director || '',
            actors: processed.actors || '',
            language: processed.language || '',
            description: processed.description || '',
            duration: processed.duration || '',
            moviePoster: processed.moviePoster || []
          };
          const { hours, minutes } = this.parseDuration(this.film.duration);
          this.durationHours = hours;
          this.durationMinutes = minutes;
        },
        error: () => {
          this.loading = false;
          this.snackBar.open('Failed to load film.', 'Close', { duration: 3000 });
        }
      });
    }
  }

  /** New uploads only (required when creating a film). */
  hasNewPosterFiles(): boolean {
    const posters = (this.film.moviePoster || []) as FileHandle[];
    return posters.some(p => !!p.file);
  }

  onSubmit(form: NgForm): void {
    if (form.invalid) {
      form.form.markAllAsTouched();
      return;
    }
    if (!this.isEdit && !this.hasNewPosterFiles()) {
      this.snackBar.open('Add at least one official poster image before creating the film.', 'Close', { duration: 5000 });
      return;
    }
    const formData = this.prepareFormData();
    this.submitting = true;
    if (this.isEdit && this.filmId != null) {
      this.ticketService.updateFilm(this.filmId, formData).subscribe({
        next: () => {
          this.submitting = false;
          this.snackBar.open('Film updated.', 'Close', { duration: 3000 });
          this.router.navigate(['/admin/films']);
        },
        error: () => {
          this.submitting = false;
          this.snackBar.open('Failed to update film.', 'Close', { duration: 3000 });
        }
      });
    } else {
      this.ticketService.createFilm(formData).subscribe({
        next: () => {
          this.submitting = false;
          this.snackBar.open('Film created.', 'Close', { duration: 3000 });
          this.router.navigate(['/admin/films']);
        },
        error: (err) => {
          this.submitting = false;
          const msg = err?.error?.message || 'Failed to create film.';
          this.snackBar.open(msg, 'Close', { duration: 5000 });
        }
      });
    }
  }

  /** Parse "2h 10m", "2h", "90m" etc. into hours and minutes. */
  parseDuration(s: string | undefined): { hours: number; minutes: number } {
    let hours = 0, minutes = 0;
    if (!s || typeof s !== 'string') return { hours: 0, minutes: 0 };
    const trimmed = s.trim();
    const hMatch = trimmed.match(/(\d+)\s*h/i);
    const mMatch = trimmed.match(/(\d+)\s*m/i);
    if (hMatch) hours = Math.min(12, Math.max(0, parseInt(hMatch[1], 10)));
    if (mMatch) minutes = Math.min(59, Math.max(0, parseInt(mMatch[1], 10)));
    return { hours, minutes };
  }

  /** Build duration string from hours and minutes for the API. */
  buildDurationString(): string {
    if (this.durationHours === 0 && this.durationMinutes === 0) return '';
    const parts: string[] = [];
    if (this.durationHours > 0) parts.push(`${this.durationHours}h`);
    if (this.durationMinutes > 0) parts.push(`${this.durationMinutes}m`);
    return parts.join(' ') || '';
  }

  prepareFormData(): FormData {
    this.film.duration = this.buildDurationString();
    const formData = new FormData();
    formData.append('film', new Blob([JSON.stringify({
      movieName: this.film.movieName,
      genre: this.film.genre,
      director: this.film.director,
      actors: this.film.actors,
      language: this.film.language,
      description: this.film.description,
      duration: this.film.duration
    })], { type: 'application/json' }));
    const posters = (this.film.moviePoster || []) as FileHandle[];
    if (posters.length > 0) {
      for (const p of posters) {
        if (p.file) {
          formData.append('posters', p.file, p.file.name);
        }
      }
    }
    return formData;
  }

  onFileSelect(event: any): void {
    if (event.target?.files) {
      const files = event.target.files;
      for (let i = 0; i < files.length; i++) {
        const file = files[i];
        const url = this.sanitizer.bypassSecurityTrustUrl(window.URL.createObjectURL(file));
        (this.film.moviePoster || []).push({ file, url });
      }
    }
  }

  removeImage(index: number): void {
    (this.film.moviePoster || []).splice(index, 1);
  }

  /** URL for a poster item: from API (posterId) or from new upload (url). */
  getPosterItemUrl(p: any): string | null {
    if (!p) return null;
    if (p.posterId != null) return this.ticketService.getPosterImageUrl(p.posterId);
    return p.url ?? null;
  }

  back(): void {
    this.router.navigate(['/admin/films']);
  }
}
