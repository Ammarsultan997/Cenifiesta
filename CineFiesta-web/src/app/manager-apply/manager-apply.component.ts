import { Component, OnInit } from '@angular/core';
import { NgForm } from '@angular/forms';
import { Router } from '@angular/router';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ManagerApplicationDto } from '../manager-application.model';
import { TicketService } from '../ticket.service';

@Component({
  selector: 'app-manager-apply',
  templateUrl: './manager-apply.component.html',
  styleUrls: ['./manager-apply.component.css']
})
export class ManagerApplyComponent implements OnInit {
  loading = true;
  submitting = false;
  pending = false;
  modelEmail = '';
  modelPhone = '';
  modelMotivation = '';
  existing?: ManagerApplicationDto;
  errorMsg: string | null = null;

  constructor(
    private ticketService: TicketService,
    private snackBar: MatSnackBar,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.ticketService.getMyManagerApplicationStatus().subscribe({
      next: (res) => {
        this.pending = res.pending;
        this.existing = res.application;
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.errorMsg = 'Could not load application status.';
      }
    });
  }

  submit(form: NgForm): void {
    if (form.invalid || this.submitting) return;
    this.submitting = true;
    this.errorMsg = null;
    const v = form.value;
    this.ticketService
      .submitManagerApplication({
        email: (v.email || '').trim(),
        phone: (v.phone || '').trim() || undefined,
        motivation: (v.motivation || '').trim()
      })
      .subscribe({
        next: () => {
          this.submitting = false;
          this.snackBar.open('Application submitted. A main administrator will review it.', 'Close', { duration: 5000 });
          this.router.navigate(['/user']);
        },
        error: (err) => {
          this.submitting = false;
          const msg = err?.error?.message || err?.error || err?.message || 'Submit failed';
          this.errorMsg = typeof msg === 'string' ? msg : 'Submit failed';
        }
      });
  }
}
