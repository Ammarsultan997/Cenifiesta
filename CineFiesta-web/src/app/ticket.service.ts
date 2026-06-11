import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable, of, throwError } from 'rxjs';
import { catchError, shareReplay, timeout } from 'rxjs/operators';
import { BookingPolicy } from './booking-policy.model';
import { FilmReviewDto, FilmReviewsResponse } from './film-reviews.model';
import { LiveRatings } from './live-ratings.model';
import { ManagerApplicationDto } from './manager-application.model';
import { MovieTicket } from './movieticket.model';
import { MyOrderDetails } from './myorders.model';
import { OrderDetails } from './order_detail.model';
import { UserAuthService } from './user-auth.service';

export interface MyOrdersSearchParams {
  orderIdContains?: string;
  status?: string;
  movieName?: string;
  orderDay?: string;
  showDay?: string;
  minSeats?: number;
  maxSeats?: number;
}

@Injectable({
  providedIn: 'root'
})
export class TicketService {
  private baseUrl = "http://localhost:8080";
  private bookingPolicyCache$?: Observable<BookingPolicy>;

  constructor(
    private httpClient: HttpClient,
    private userAuthService: UserAuthService
  ) {}

  public getPosterImageUrl(posterId: number | undefined): string {
    if (posterId == null) return '';
    return `${this.baseUrl}/posters/${posterId}/image`;
  }

  private createHeaders(): HttpHeaders {
    const token = this.userAuthService.getToken();
    let headers = new HttpHeaders();
    if (token) {
      headers = headers.set('Authorization', `Bearer ${token}`);
    }
    return headers;
  }

  public getBookingPolicy(): Observable<BookingPolicy> {
    if (!this.bookingPolicyCache$) {
      this.bookingPolicyCache$ = this.httpClient.get<BookingPolicy>(`${this.baseUrl}/booking-policy`).pipe(
        catchError(() =>
          of({
            cancelBeforeShowtimeHours: 2,
            pendingExpiryMinutes: 5
          } as BookingPolicy)
        ),
        shareReplay({ bufferSize: 1, refCount: false })
      );
    }
    return this.bookingPolicyCache$;
  }

  public getAllOrderDetails(status: string): Observable<MyOrderDetails[]> {
    return this.httpClient.get<MyOrderDetails[]>(`${this.baseUrl}/getAllOrderDetails/${status}`, {
      headers: this.createHeaders()
    });
  }

  public getMyOrderDetails(): Observable<MyOrderDetails[]> {
    return this.httpClient.get<MyOrderDetails[]>(`${this.baseUrl}/getOrderDetails`, {
      headers: this.createHeaders()
    });
  }

  public searchMyOrders(params: MyOrdersSearchParams): Observable<MyOrderDetails[]> {
    let hp = new HttpParams();
    if (params.orderIdContains) {
      hp = hp.set('orderIdContains', params.orderIdContains);
    }
    if (params.status) {
      hp = hp.set('status', params.status);
    }
    if (params.movieName) {
      hp = hp.set('movieName', params.movieName);
    }
    if (params.orderDay) {
      hp = hp.set('orderDay', params.orderDay);
    }
    if (params.showDay) {
      hp = hp.set('showDay', params.showDay);
    }
    if (params.minSeats != null) {
      hp = hp.set('minSeats', String(params.minSeats));
    }
    if (params.maxSeats != null) {
      hp = hp.set('maxSeats', String(params.maxSeats));
    }
    return this.httpClient.get<MyOrderDetails[]>(`${this.baseUrl}/getOrderDetails/search`, {
      params: hp,
      headers: this.createHeaders()
    });
  }

  public deleteCartItem(cartId: number) {
    return this.httpClient.delete(`${this.baseUrl}/deleteCartItem/${cartId}`, {
      headers: this.createHeaders()
    });
  }

  public addTicket(ticket: FormData) {
    return this.httpClient.post<MovieTicket>(`${this.baseUrl}/movieticket/add`, ticket, {
      headers: this.createHeaders()
    });
  }

  public getAllTickets() {
    return this.httpClient.get<MovieTicket[]>(`${this.baseUrl}/movieticket/showall`, {
      headers: this.createHeaders()
    });
  }

  public deleteTicket(ticketId: number) {
    return this.httpClient.delete(`${this.baseUrl}/deleteticket/${ticketId}`, {
      headers: this.createHeaders()
    });
  }

  public GetTicketById(ticketId: string | null) {
    return this.httpClient.get<MovieTicket>(`${this.baseUrl}/getTicketById/${ticketId}`, {
      headers: this.createHeaders()
    });
  }

  public getTicketDetails(isSingleTicketCheckout: string | null, ticketId: string | null) {
    return this.httpClient.get<MovieTicket[]>(`${this.baseUrl}/getTicketDetails/${isSingleTicketCheckout}/${ticketId}`, {
      headers: this.createHeaders()
    });
  }

  public placeOrder(orderDetails: OrderDetails, isCartCheckout: boolean) {
    return this.httpClient.post(`${this.baseUrl}/place/order`, orderDetails, {
      headers: this.createHeaders()
    });
  }

  public updateOrder(orderId: number, transactionId: string, status: string) {
    const body = { transactionId, status };
    return this.httpClient.post(`${this.baseUrl}/update/order/${orderId}`, body, {
      headers: this.createHeaders()
    }).pipe(
      timeout(15000),
      catchError((err: any) => {
        if (err?.name === 'TimeoutError') {
          return throwError({
            error: {
              message:
                'Payment server did not respond in time. Make sure the backend is running on http://localhost:8080 and try again.'
            }
          });
        }
        return throwError(err);
      })
    );
  }

  public addToCart(ticketId: number) {
    return this.httpClient.get(`${this.baseUrl}/addToCart/${ticketId}`, {
      headers: this.createHeaders()
    });
  }

  public getCartDetails() {
    return this.httpClient.get(`${this.baseUrl}/getCartDetails`, {
      headers: this.createHeaders()
    });
  }

  public getAllSalles(): Observable<any[]> {
    return this.httpClient.get<any[]>(`${this.baseUrl}/salle/all`, {
      headers: this.createHeaders()
    });
  }

  public getAvailableSeats(salleId: number): Observable<any[]> {
    return this.httpClient.get<any[]>(`${this.baseUrl}/seats/available/${salleId}`, {
      headers: this.createHeaders()
    });
  }

  public getSeatsForSalle(salleId: number): Observable<any[]> {
    return this.httpClient.get<any[]>(`${this.baseUrl}/seats/salle/${salleId}`, {
      headers: this.createHeaders()
    });
  }

  public getSeatsAvailableForShowtime(ticketId: number): Observable<any[]> {
    return this.httpClient.get<any[]>(`${this.baseUrl}/seats/available-for-showtime/${ticketId}`, {
      headers: this.createHeaders()
    });
  }

  public reserveSeats(seatIds: number[]): Observable<void> {
    return this.httpClient.post<void>(`${this.baseUrl}/seats/reserve`, seatIds, {
      headers: this.createHeaders()
    });
  }

  public reserveSeatsForShowtime(ticketId: number, seatIds: number[]): Observable<void> {
    return this.httpClient.post<void>(`${this.baseUrl}/seats/reserve-for-showtime`, { ticketId, seatIds }, {
      headers: this.createHeaders()
    });
  }

  public releaseSeats(seatIds: number[]): Observable<void> {
    return this.httpClient.post<void>(`${this.baseUrl}/seats/release`, seatIds, {
      headers: this.createHeaders()
    });
  }

  public validateReservation(ticketId: number, seatIds: number[]): Observable<void> {
    return this.httpClient.post<void>(`${this.baseUrl}/seats/validate-reservation`, { ticketId, seatIds }, {
      headers: this.createHeaders()
    });
  }

  public proceedToCheckout(cartId: number): Observable<any> {
    return this.httpClient.get(`${this.baseUrl}/proceedToCheckout/${cartId}`, {
      headers: this.createHeaders()
    });
  }

  public cancelOrder(orderId: number): Observable<any> {
    return this.httpClient.post(`${this.baseUrl}/cancelOrder/${orderId}`, {}, {
      headers: this.createHeaders()
    });
  }

  public updateOrderStatus(orderId: number, status: string): Observable<MyOrderDetails> {
    const body = { status };
    return this.httpClient.post<MyOrderDetails>(`${this.baseUrl}/admin/update/order/${orderId}`, body, {
      headers: this.createHeaders()
    });
  }

  public searchOrders(orderId?: number, userName?: string, status?: string, from?: string, to?: string): Observable<MyOrderDetails[]> {
    let params: string[] = [];
    if (orderId != null) params.push(`orderId=${orderId}`);
    if (userName != null && userName !== '') params.push(`userName=${encodeURIComponent(userName)}`);
    if (status != null && status !== '' && status !== 'All') params.push(`status=${encodeURIComponent(status)}`);
    if (from != null && from !== '') params.push(`from=${encodeURIComponent(from)}`);
    if (to != null && to !== '') params.push(`to=${encodeURIComponent(to)}`);
    const query = params.length ? '?' + params.join('&') : '';
    return this.httpClient.get<MyOrderDetails[]>(`${this.baseUrl}/admin/orders/search${query}`, {
      headers: this.createHeaders()
    });
  }

  public getDashboardStats(): Observable<{ totalRevenue: number; totalTicketsSold: number; totalMovies: number; totalOrders: number }> {
    return this.httpClient.get<{ totalRevenue: number; totalTicketsSold: number; totalMovies: number; totalOrders: number }>(`${this.baseUrl}/admin/dashboard/stats`, {
      headers: this.createHeaders()
    });
  }

  public getDashboardOrdersByStatus(): Observable<{ Pending: number; Completed: number; Canceled: number }> {
    return this.httpClient.get<{ Pending: number; Completed: number; Canceled: number }>(`${this.baseUrl}/admin/dashboard/orders-by-status`, {
      headers: this.createHeaders()
    });
  }

  public getDashboardMoviePerformance(): Observable<{ ticketId: number; movieName: string; ticketsSold: number; revenue: number }[]> {
    return this.httpClient.get<{ ticketId: number; movieName: string; ticketsSold: number; revenue: number }[]>(`${this.baseUrl}/admin/dashboard/movie-performance`, {
      headers: this.createHeaders()
    });
  }

  public getDashboardRevenueByPeriod(from: string, to: string): Observable<{ revenue: number; from: string; to: string }> {
    return this.httpClient.get<{ revenue: number; from: string; to: string }>(`${this.baseUrl}/admin/dashboard/revenue-by-period`, {
      params: { from, to },
      headers: this.createHeaders()
    });
  }

  public getDashboardReviewInsights(): Observable<{
    totalSubscriberReviews: number;
    filmsWithReviews: number;
    overallAverageStars: number | null;
    highestRated: { filmId: number; movieName: string; averageStars: number; reviewCount: number } | null;
    lowestRated: { filmId: number; movieName: string; averageStars: number; reviewCount: number } | null;
    mostReviewedFilm: { filmId: number; movieName: string; averageStars: number; reviewCount: number } | null;
  }> {
    return this.httpClient.get<{
      totalSubscriberReviews: number;
      filmsWithReviews: number;
      overallAverageStars: number | null;
      highestRated: { filmId: number; movieName: string; averageStars: number; reviewCount: number } | null;
      lowestRated: { filmId: number; movieName: string; averageStars: number; reviewCount: number } | null;
      mostReviewedFilm: { filmId: number; movieName: string; averageStars: number; reviewCount: number } | null;
    }>(`${this.baseUrl}/admin/dashboard/review-insights`, {
      headers: this.createHeaders()
    });
  }

  public getDashboardSallePerformance(date?: string): Observable<{ salleId: number; salleName: string; totalSeats: number; bookedSeats: number; showtimesCount?: number; capacitySlots?: number; occupancyPercent: number; forDate?: string }[]> {
    const params = date ? { date } : {};
    return this.httpClient.get<{ salleId: number; salleName: string; totalSeats: number; bookedSeats: number; showtimesCount?: number; capacitySlots?: number; occupancyPercent: number; forDate?: string }[]>(
      `${this.baseUrl}/admin/dashboard/salle-performance`, { params, headers: this.createHeaders() }
    );
  }

  public getAllUsers(): Observable<{ userName: string; fullName: string; role: { roleName: string }[]; enabled: boolean }[]> {
    return this.httpClient.get<{ userName: string; fullName: string; role: { roleName: string }[]; enabled: boolean }[]>(`${this.baseUrl}/admin/users`, {
      headers: this.createHeaders()
    });
  }

  public setUserEnabled(userName: string, enabled: boolean): Observable<any> {
    return this.httpClient.put(`${this.baseUrl}/admin/users/${encodeURIComponent(userName)}/enabled`, { enabled }, {
      headers: this.createHeaders()
    });
  }

  public setUserRole(userName: string, roleName: string): Observable<any> {
    return this.httpClient.put(`${this.baseUrl}/admin/users/${encodeURIComponent(userName)}/role`, { roleName }, {
      headers: this.createHeaders()
    });
  }

  public getShowtimes(from?: string, to?: string): Observable<MovieTicket[]> {
    let params: string[] = [];
    if (from) params.push(`from=${encodeURIComponent(from)}`);
    if (to) params.push(`to=${encodeURIComponent(to)}`);
    const query = params.length ? '?' + params.join('&') : '';
    return this.httpClient.get<MovieTicket[]>(`${this.baseUrl}/showtimes${query}`, {
      headers: this.createHeaders()
    });
  }

  public getBranches(): Observable<{ branchId: number; branchName: string; address?: string }[]> {
    return this.httpClient.get<{ branchId: number; branchName: string; address?: string }[]>(`${this.baseUrl}/branches`, {
      headers: this.createHeaders()
    });
  }

  public getFilms(): Observable<import('./film.model').Film[]> {
    return this.httpClient.get<import('./film.model').Film[]>(`${this.baseUrl}/films`, {
      headers: this.createHeaders()
    });
  }

  public getFilmById(id: number): Observable<import('./film.model').Film> {
    return this.httpClient.get<import('./film.model').Film>(`${this.baseUrl}/films/${id}`, {
      headers: this.createHeaders()
    });
  }

  public getFilmReviews(filmId: number): Observable<FilmReviewsResponse> {
    return this.httpClient.get<FilmReviewsResponse>(`${this.baseUrl}/films/${filmId}/reviews`, {
      headers: this.createHeaders()
    });
  }

  public getFilmLiveRatings(filmId: number): Observable<LiveRatings> {
    return this.httpClient.get<LiveRatings>(`${this.baseUrl}/films/${filmId}/live-ratings`, {
      headers: this.createHeaders()
    });
  }

  public postFilmReview(filmId: number, body: { stars: number; comment: string }): Observable<FilmReviewDto> {
    return this.httpClient.post<FilmReviewDto>(`${this.baseUrl}/films/${filmId}/reviews`, body, {
      headers: this.createHeaders()
    });
  }

  public createFilm(formData: FormData): Observable<import('./film.model').Film> {
    return this.httpClient.post<import('./film.model').Film>(`${this.baseUrl}/films`, formData, {
      headers: this.createHeaders()
    });
  }

  public updateFilm(id: number, formData: FormData): Observable<import('./film.model').Film> {
    return this.httpClient.put<import('./film.model').Film>(`${this.baseUrl}/films/${id}`, formData, {
      headers: this.createHeaders()
    });
  }

  public deleteFilm(id: number): Observable<void> {
    return this.httpClient.delete<void>(`${this.baseUrl}/films/${id}`, {
      headers: this.createHeaders()
    });
  }

  public createBulkShowtimes(body: {
    filmId: number;
    salleId: number;
    actualPrice: number;
    discountedPrice: number;
    showTimes: string[];
  }): Observable<MovieTicket[]> {
    return this.httpClient.post<MovieTicket[]>(`${this.baseUrl}/admin/movieticket/bulk`, body, {
      headers: this.createHeaders()
    });
  }

  public submitManagerApplication(body: { email: string; phone?: string; motivation: string }): Observable<ManagerApplicationDto> {
    return this.httpClient.post<ManagerApplicationDto>(`${this.baseUrl}/manager-applications`, body, {
      headers: this.createHeaders()
    });
  }

  public getMyManagerApplicationStatus(): Observable<{ pending: boolean; application?: ManagerApplicationDto }> {
    return this.httpClient.get<{ pending: boolean; application?: ManagerApplicationDto }>(`${this.baseUrl}/manager-applications/me`, {
      headers: this.createHeaders()
    });
  }

  public getAdminManagerApplications(): Observable<ManagerApplicationDto[]> {
    return this.httpClient.get<ManagerApplicationDto[]>(`${this.baseUrl}/admin/manager-applications`, {
      headers: this.createHeaders()
    });
  }

  public approveManagerApplication(id: number, level: 'FULL' | 'LIMITED'): Observable<ManagerApplicationDto> {
    return this.httpClient.put<ManagerApplicationDto>(`${this.baseUrl}/admin/manager-applications/${id}/approve`, { level }, {
      headers: this.createHeaders()
    });
  }

  public rejectManagerApplication(id: number): Observable<ManagerApplicationDto> {
    return this.httpClient.put<ManagerApplicationDto>(`${this.baseUrl}/admin/manager-applications/${id}/reject`, {}, {
      headers: this.createHeaders()
    });
  }
}