import { NgModule } from '@angular/core';
import { Routes, RouterModule } from '@angular/router';
import { AddNewTicketComponent } from './add-new-ticket/add-new-ticket.component';
import { AdminComponent } from './admin/admin.component';
import { AuthGuard } from './auth.guard';
import { BuyTicketResolverService } from './buy-ticket-resolver.service';
import { BuyTicketComponent } from './buy-ticket/buy-ticket.component';
import { CartComponent } from './cart/cart.component';
import { ForbiddenComponent } from './forbidden/forbidden.component';
import { HeaderComponent } from './header/header.component';
import { HomeComponent } from './home/home.component';
import { LoginComponent } from './login/login.component';
import { MyOrdersComponent } from './my-orders/my-orders.component';
import { OrderConfirmationMsgComponent } from './order-confirmation-msg/order-confirmation-msg.component';
import { SeatSelectionComponent } from './seat-selection/seat-selection.component';
import { ShowAllOrdersComponent } from './show-all-orders/show-all-orders.component';
import { ShowAllTicketsComponent } from './show-all-tickets/show-all-tickets.component';
import { ShowMoviePosterDialogComponent } from './show-movie-poster-dialog/show-movie-poster-dialog.component';
import { TicketResolverService } from './ticket-resolver.service';
import { TicketViewDetailsComponent } from './ticket-view-details/ticket-view-details.component';
import { UserRegisterComponent } from './user-register/user-register.component';
import { UserComponent } from './user/user.component';
import { PaymentComponent } from './payment/payment.component';
import { PaymentSuccessComponent } from './payment-success/payment-success.component';
import { PaymentCancelComponent } from './payment-cancel/payment-cancel.component';
import { PaymentErrorComponent } from './payment-error/payment-error.component';
import { OrderTicketDetailsComponent } from './order-ticket-details/order-ticket-details.component';
import { AdminDashboardComponent } from './admin-dashboard/admin-dashboard.component';
import { UserManagementComponent } from './user-management/user-management.component';
import { MoviesComponent } from './movies/movies.component';
import { FilmDetailComponent } from './film-detail/film-detail.component';
import { AdminFilmsComponent } from './admin-films/admin-films.component';
import { AdminFilmFormComponent } from './admin-film-form/admin-film-form.component';
import { ManagerApplyComponent } from './manager-apply/manager-apply.component';
import { AdminManagerRequestsComponent } from './admin-manager-requests/admin-manager-requests.component';

const STAFF_ROLES = ['Admin', 'ManagerFull', 'ManagerLimited'];
const MAIN_OR_FULL_MANAGER = ['Admin', 'ManagerFull'];
const CUSTOMER_OR_STAFF = ['User', 'Admin', 'ManagerFull', 'ManagerLimited'];

const routes: Routes = [
  { path: '', component: HomeComponent },
  { path: 'movies', component: MoviesComponent },
  { path: 'movies/film', component: FilmDetailComponent },
  { path: 'admin', component: AdminComponent, canActivate: [AuthGuard], data: { roles: STAFF_ROLES } },
  { path: 'admin/dashboard', component: AdminDashboardComponent, canActivate: [AuthGuard], data: { roles: STAFF_ROLES } },
  { path: 'admin/films', component: AdminFilmsComponent, canActivate: [AuthGuard], data: { roles: STAFF_ROLES } },
  { path: 'admin/films/add', component: AdminFilmFormComponent, canActivate: [AuthGuard], data: { roles: STAFF_ROLES } },
  { path: 'admin/films/edit/:id', component: AdminFilmFormComponent, canActivate: [AuthGuard], data: { roles: STAFF_ROLES } },
  { path: 'admin/users', component: UserManagementComponent, canActivate: [AuthGuard], data: { roles: MAIN_OR_FULL_MANAGER } },
  { path: 'admin/manager-requests', component: AdminManagerRequestsComponent, canActivate: [AuthGuard], data: { roles: ['Admin'] } },
  { path: 'apply-manager', component: ManagerApplyComponent },
  { path: 'user', component: UserComponent, canActivate: [AuthGuard], data: { roles: ['User'] } },
  { path: 'login', component: LoginComponent },
  { path: 'header', component: HeaderComponent },
  { path: 'forbidden', component: ForbiddenComponent },
  { path: 'addNewTicket', component: AddNewTicketComponent, canActivate: [AuthGuard], data: { roles: STAFF_ROLES } },
  { path: 'showAllTickets', component: ShowAllTicketsComponent, canActivate: [AuthGuard], data: { roles: STAFF_ROLES } },
  { path: 'showPoster', component: ShowMoviePosterDialogComponent },
  { path: 'ticketViewDetails', component: TicketViewDetailsComponent, resolve: { movieTicket: TicketResolverService } },
  { path: 'seat-selection', component: SeatSelectionComponent, resolve: { movieTicket: TicketResolverService } },
  { path: 'buyTicket', component: BuyTicketComponent, canActivate: [AuthGuard], data: { roles: CUSTOMER_OR_STAFF }, resolve: { ticketDetails: BuyTicketResolverService } },
  { path: 'orderConfirm', component: OrderConfirmationMsgComponent, canActivate: [AuthGuard], data: { roles: CUSTOMER_OR_STAFF } },
  { path: 'userReg', component: UserRegisterComponent },
  { path: 'cart', component: CartComponent, canActivate: [AuthGuard], data: { roles: CUSTOMER_OR_STAFF } },
  { path: 'myOrder', component: MyOrdersComponent, canActivate: [AuthGuard], data: { roles: CUSTOMER_OR_STAFF } },
  { path: 'myOrder/order-ticket-details/:orderId', component: OrderTicketDetailsComponent, canActivate: [AuthGuard], data: { roles: CUSTOMER_OR_STAFF } },
  { path: 'showAllOrder', component: ShowAllOrdersComponent, canActivate: [AuthGuard], data: { roles: STAFF_ROLES } },
  { path: 'payment', component: PaymentComponent },
  { path: 'payment-success', component: PaymentSuccessComponent },
  { path: 'payment-cancel', component: PaymentCancelComponent },
  { path: 'payment-error', component: PaymentErrorComponent }
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule {}