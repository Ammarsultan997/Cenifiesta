import { Component, OnInit } from '@angular/core';
import { MatSnackBar } from '@angular/material/snack-bar';
import { ManagerApplicationDto } from '../manager-application.model';
import { TicketService } from '../ticket.service';

@Component({
  selector: 'app-admin-manager-requests',
  templateUrl: './admin-manager-requests.component.html',
  styleUrls: ['./admin-manager-requests.component.css']
})
export class AdminManagerRequestsComponent implements OnInit {
  applications: ManagerApplicationDto[] = [];
  loading = true;
  busyId: number | null = null;

  constructor(
    private ticketService: TicketService,
    private snackBar: MatSnackBar
  ) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.loading = true;
    this.ticketService.getAdminManagerApplications().subscribe({
      next: (list) => {
        this.applications = list || [];
        this.loading = false;
      },
      error: () => {
        this.loading = false;
        this.snackBar.open('Failed to load applications', 'Close', { duration: 4000 });
      }
    });
  }

  approve(app: ManagerApplicationDto, level: 'FULL' | 'LIMITED'): void {
    if (app.id == null) return;
    this.busyId = app.id;
    this.ticketService.approveManagerApplication(app.id, level).subscribe({
      next: () => {
        this.busyId = null;
        this.snackBar.open(
          level === 'FULL' ? 'Approved as full manager' : 'Approved as limited manager',
          'Close',
          { duration: 3000 }
        );
        this.load();
      },
      error: () => {
        this.busyId = null;
        this.snackBar.open('Approve failed', 'Close', { duration: 4000 });
      }
    });
  }

  reject(app: ManagerApplicationDto): void {
    if (app.id == null) return;
    this.busyId = app.id;
    this.ticketService.rejectManagerApplication(app.id).subscribe({
      next: () => {
        this.busyId = null;
        this.snackBar.open('Application rejected', 'Close', { duration: 3000 });
        this.load();
      },
      error: () => {
        this.busyId = null;
        this.snackBar.open('Reject failed', 'Close', { duration: 4000 });
      }
    });
  }

  isPending(app: ManagerApplicationDto): boolean {
    return (app.status || '').toUpperCase() === 'PENDING';
  }
}
