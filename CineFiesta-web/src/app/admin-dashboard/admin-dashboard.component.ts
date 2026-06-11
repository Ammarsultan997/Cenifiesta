import { Component, OnInit } from '@angular/core';
import { TicketService } from '../ticket.service';

@Component({
  selector: 'app-admin-dashboard',
  templateUrl: './admin-dashboard.component.html',
  styleUrls: ['./admin-dashboard.component.css']
})
export class AdminDashboardComponent implements OnInit {
  stats: { totalRevenue: number; totalTicketsSold: number; totalMovies: number; totalOrders: number } | null = null;
  ordersByStatus: { Pending: number; Completed: number; Canceled: number } | null = null;
  moviePerformance: { ticketId: number; movieName: string; ticketsSold: number; revenue: number }[] = [];
  sallePerformance: { salleId: number; salleName: string; totalSeats: number; bookedSeats: number; showtimesCount?: number; capacitySlots?: number; occupancyPercent: number; forDate?: string }[] = [];
  salleOccupancyDate: string = '';
  revenueByPeriodFrom: string = '';
  revenueByPeriodTo: string = '';
  revenueByPeriodResult: number | null = null;
  revenueError: string | null = null;
  reviewInsights: {
    totalSubscriberReviews: number;
    filmsWithReviews: number;
    overallAverageStars: number | null;
    highestRated: { filmId: number; movieName: string; averageStars: number; reviewCount: number } | null;
    lowestRated: { filmId: number; movieName: string; averageStars: number; reviewCount: number } | null;
    mostReviewedFilm: { filmId: number; movieName: string; averageStars: number; reviewCount: number } | null;
  } | null = null;
  loading = true;

  constructor(private ticketService: TicketService) {}

  ngOnInit(): void {
    const today = new Date();
    this.salleOccupancyDate = this.formatDate(today);
    const firstOfMonth = new Date(today.getFullYear(), today.getMonth(), 1);
    this.revenueByPeriodFrom = this.formatDate(firstOfMonth);
    this.revenueByPeriodTo = this.formatDate(today);
    this.loadDashboard();
  }

  private formatDate(d: Date): string {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  loadDashboard(): void {
    this.loading = true;
    this.ticketService.getDashboardStats().subscribe(
      (data) => { this.stats = data; this.loading = false; },
      () => { this.loading = false; }
    );
    this.ticketService.getDashboardOrdersByStatus().subscribe(
      (data) => this.ordersByStatus = data,
      () => {}
    );
    this.ticketService.getDashboardMoviePerformance().subscribe(
      (data) => this.moviePerformance = data || [],
      () => {}
    );
    this.ticketService.getDashboardReviewInsights().subscribe(
      (data) => { this.reviewInsights = data; },
      () => { this.reviewInsights = null; }
    );
    this.loadSallePerformance();
  }

  loadSallePerformance(): void {
    const date = this.salleOccupancyDate || this.formatDate(new Date());
    this.ticketService.getDashboardSallePerformance(date).subscribe(
      (data) => this.sallePerformance = data || [],
      () => {}
    );
  }

  loadRevenueByPeriod(): void {
    this.revenueError = null;
    if (!this.revenueByPeriodFrom || !this.revenueByPeriodTo) {
      this.revenueError = 'Please select both From and To dates.';
      return;
    }
    if (this.revenueByPeriodFrom > this.revenueByPeriodTo) {
      this.revenueError = 'From date must be before or equal to To date.';
      return;
    }
    this.ticketService.getDashboardRevenueByPeriod(this.revenueByPeriodFrom, this.revenueByPeriodTo).subscribe(
      (data) => { this.revenueByPeriodResult = data.revenue; this.revenueError = null; },
      () => { this.revenueByPeriodResult = null; this.revenueError = 'Could not load revenue.'; }
    );
  }
}
