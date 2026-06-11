import { NgModule } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { HttpClientModule, HTTP_INTERCEPTORS } from '@angular/common/http';
import { AuthInterceptor } from './auth.interceptor';
import { AppRoutingModule } from './app-routing.module';
import { AppComponent } from './app.component';
import { AddNewTicketComponent } from './add-new-ticket/add-new-ticket.component';
import { AdminComponent } from './admin/admin.component';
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
import { MockPaymentPanelComponent } from './mock-payment-panel/mock-payment-panel.component';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatRadioModule } from '@angular/material/radio';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatGridListModule } from '@angular/material/grid-list';
import { MatSelectModule } from '@angular/material/select';
import { MatDialogModule } from '@angular/material/dialog';
import { MatButtonToggleModule } from '@angular/material/button-toggle';
import { MatSnackBarModule } from '@angular/material/snack-bar';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { MatCheckboxModule } from '@angular/material/checkbox';
import { MatTooltipModule } from '@angular/material/tooltip';
import { FormsModule } from '@angular/forms';
import { BrowserAnimationsModule } from '@angular/platform-browser/animations';

@NgModule({
  declarations: [
    AppComponent,
    AddNewTicketComponent,
    AdminComponent,
    BuyTicketComponent,
    CartComponent,
    ForbiddenComponent,
    HeaderComponent,
    HomeComponent,
    LoginComponent,
    MyOrdersComponent,
    OrderConfirmationMsgComponent,
    SeatSelectionComponent,
    ShowAllOrdersComponent,
    ShowAllTicketsComponent,
    ShowMoviePosterDialogComponent,
    TicketViewDetailsComponent,
    UserRegisterComponent,
    UserComponent,
    PaymentComponent,
    PaymentSuccessComponent,
    PaymentCancelComponent,
    PaymentErrorComponent,
    OrderTicketDetailsComponent,
    AdminDashboardComponent,
    UserManagementComponent,
    MoviesComponent,
    FilmDetailComponent,
    AdminFilmsComponent,
    AdminFilmFormComponent,
    ManagerApplyComponent,
    AdminManagerRequestsComponent,
    MockPaymentPanelComponent
  ],
  imports: [
    BrowserModule,
    HttpClientModule,
    AppRoutingModule,
    MatFormFieldModule,
    MatRadioModule,
    MatInputModule,
    MatButtonModule,
    MatIconModule,
    MatGridListModule,
    MatSelectModule,
    MatDialogModule,
    MatButtonToggleModule,
    MatSnackBarModule,
    MatProgressSpinnerModule,
    MatProgressBarModule,
    MatCheckboxModule,
    MatTooltipModule,
    FormsModule,
    BrowserAnimationsModule,
  ],
  providers: [
    { provide: HTTP_INTERCEPTORS, useClass: AuthInterceptor, multi: true }
  ],
  bootstrap: [AppComponent]
})
export class AppModule { }