import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit } from '@angular/core';
import { NgForm } from '@angular/forms';
import { TicketService } from '../ticket.service';
import { ActivatedRoute } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';

@Component({
  selector: 'app-add-new-ticket',
  templateUrl: './add-new-ticket.component.html',
  styleUrls: ['./add-new-ticket.component.css']
})
export class AddNewTicketComponent implements OnInit {
  salles: any[] = [];
  /** Salles grouped by branch for the dropdown (branch label + list of salles). */
  sallesByBranch: { branchId: number; branchName: string; salles: any[] }[] = [];
  films: import('../film.model').Film[] = [];
  isLoadingSalles = false;
  isLoadingFilms = false;
  salleError: string | null = null;
  successMessage: string | null = null;
  errorMessage: string | null = null;

  bulkShowtimeEntries: string[] = [];
  newBulkShowtime = '';
  submitting = false;
  selectedFilmId: number | null = null;
  selectedSalleId: number | null = null;
  bulkActualPrice = 0;
  bulkDiscountedPrice = 0;

  constructor(
    private ticketService: TicketService,
    private activatedRoute: ActivatedRoute,
    private snackBar: MatSnackBar
  ) {}

  ngOnInit(): void {
    this.loadSalles();
    this.loadFilms();
    const params = this.activatedRoute.snapshot.queryParams;
    if (params['filmId']) {
      this.selectedFilmId = +params['filmId'];
    }
  }

  loadSalles() {
    this.isLoadingSalles = true;
    this.salleError = null;
    this.ticketService.getAllSalles().subscribe(
      (data) => {
        this.salles = data || [];
        this.sallesByBranch = this.groupSallesByBranch(this.salles);
        this.isLoadingSalles = false;
        if (this.salles.length === 0) {
          this.salleError = 'No salles available. Please add salles in the system.';
        } else if (this.salles.length === 1 && this.selectedSalleId == null) {
          this.selectedSalleId = this.salles[0].salleId;
        }
      },
      (error: HttpErrorResponse) => {
        this.isLoadingSalles = false;
        this.salleError = 'Failed to load salles. Please check your connection or contact support.';
        console.error('Error fetching salles:', error);
      }
    );
  }

  loadFilms() {
    this.isLoadingFilms = true;
    this.ticketService.getFilms().subscribe({
      next: (data) => {
        this.films = data || [];
        this.isLoadingFilms = false;
      },
      error: () => {
        this.films = [];
        this.isLoadingFilms = false;
      }
    });
  }

  onSubmit(ticketForm: NgForm) {
    this.submitBulk(ticketForm);
  }

  /** Group salles by branch so the dropdown can show Branch → Screen 1, Screen 2, etc. */
  groupSallesByBranch(salles: any[]): { branchId: number; branchName: string; salles: any[] }[] {
    const map = new Map<number, { branchId: number; branchName: string; salles: any[] }>();
    const noBranchKey = -1;
    for (const s of salles) {
      const b = s.branch;
      const branchId = b && b.branchId != null ? b.branchId : noBranchKey;
      const branchName = (b && b.branchName) ? b.branchName : 'Other';
      if (!map.has(branchId)) map.set(branchId, { branchId: branchId === noBranchKey ? 0 : branchId, branchName, salles: [] });
      map.get(branchId)!.salles.push(s);
    }
    return Array.from(map.values()).sort((a, b) => a.branchName.localeCompare(b.branchName));
  }

  /** Display label for a salle: "Branch – Screen" when branch exists, else just screen name. */
  getSalleDisplayName(s: any): string {
    if (!s) return '';
    if (s.branch && s.branch.branchName) return `${s.branch.branchName} – ${s.salleName || 'Screen'}`;
    return s.salleName || `Screen ${s.salleId}`;
  }

  getSelectedSalle(): { salleId: number; salleName: string; totalSeats: number } | null {
    if (!this.salles || this.salles.length === 0 || this.selectedSalleId == null) return null;
    return this.salles.find(s => s.salleId === this.selectedSalleId) || null;
  }

  addBulkShowtime(): void {
    const raw = (this.newBulkShowtime || '').trim();
    if (!raw) return;
    let normalized = raw;
    if (normalized.length === 16) normalized = normalized + ':00';
    this.bulkShowtimeEntries.push(normalized);
    this.newBulkShowtime = '';
  }

  removeBulkShowtime(index: number): void {
    this.bulkShowtimeEntries.splice(index, 1);
  }

  formatShowtimeForDisplay(entry: string): string {
    if (!entry) return '';
    const s = entry.length === 19 ? entry : entry.length === 16 ? entry + ':00' : entry;
    try {
      const d = new Date(s);
      return d.toLocaleString(undefined, {
        year: 'numeric',
        month: 'short',
        day: 'numeric',
        hour: '2-digit',
        minute: '2-digit'
      });
    } catch {
      return entry;
    }
  }

  submitBulk(ticketForm: NgForm) {
    if (this.bulkShowtimeEntries.length === 0) {
      this.snackBar.open('Add at least one showtime using the date & time picker.', 'Close', { duration: 4000 });
      return;
    }
    if (this.selectedFilmId == null) {
      this.snackBar.open('Please select a film.', 'Close', { duration: 4000 });
      return;
    }
    const salle = this.getSelectedSalle();
    if (!salle || !salle.salleId) {
      this.snackBar.open('Please select a screen (salle).', 'Close', { duration: 4000 });
      return;
    }
    const showTimes: string[] = this.bulkShowtimeEntries.map(line => {
      const s = line.trim();
      return s.length === 16 ? s + ':00' : s;
    });
    this.submitting = true;
    const price = this.bulkDiscountedPrice ?? 0;
    const body = {
      filmId: this.selectedFilmId,
      salleId: salle.salleId,
      actualPrice: price,
      discountedPrice: price,
      showTimes
    };
    this.ticketService.createBulkShowtimes(body).subscribe(
      (created) => {
        this.submitting = false;
        this.snackBar.open(`Created ${created.length} showtime(s) successfully.`, 'Close', { duration: 3000 });
        ticketForm.resetForm();
        this.bulkShowtimeEntries = [];
        this.newBulkShowtime = '';
        this.selectedFilmId = null;
        this.bulkActualPrice = 0;
        this.bulkDiscountedPrice = 0;
        this.selectedSalleId = this.salles.length === 1 ? this.salles[0].salleId : null;
      },
      (err: HttpErrorResponse) => {
        this.submitting = false;
        this.snackBar.open(err?.error?.message || 'Failed to create showtimes.', 'Close', { duration: 4000 });
      }
    );
  }
}
