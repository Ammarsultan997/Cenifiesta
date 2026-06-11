import { Component, OnInit } from '@angular/core';
import { TicketService } from '../ticket.service';
import { MyOrderDetails } from '../myorders.model';
import { MatSnackBar } from '@angular/material/snack-bar';

@Component({
  selector: 'app-show-all-orders',
  templateUrl: './show-all-orders.component.html',
  styleUrls: ['./show-all-orders.component.css']
})
export class ShowAllOrdersComponent implements OnInit {
  orderDetails: MyOrderDetails[] = [];
  selectedStatus = 'All';
  searchOrderId: number | null = null;
  searchUserName = '';
  searchStatus = 'All';
  searchFrom = '';
  searchTo = '';
  loading = false;

  constructor(
    private ticketService: TicketService,
    private snackBar: MatSnackBar
  ) {}

  ngOnInit(): void {
    this.filterOrders();
  }

  setQuickStatus(status: string): void {
    this.selectedStatus = status;
    this.filterOrders();
  }

  filterOrders(): void {
    this.loading = true;
    this.ticketService.getAllOrderDetails(this.selectedStatus).subscribe({
      next: (response: MyOrderDetails[]) => {
        this.orderDetails = (response || []).map(order => ({ ...order, newStatus: order.orderStatus }));
        this.loading = false;
      },
      error: (err) => {
        console.error('Error fetching order details:', err);
        this.snackBar.open('Failed to load orders. Please try again.', 'Close', { duration: 4000 });
        this.loading = false;
      }
    });
  }

  searchOrders(): void {
    const orderId = this.searchOrderId != null && this.searchOrderId > 0 ? this.searchOrderId : undefined;
    const userName = this.searchUserName?.trim() || undefined;
    const status = this.searchStatus && this.searchStatus !== 'All' ? this.searchStatus : undefined;
    const from = this.searchFrom?.trim() || undefined;
    const to = this.searchTo?.trim() || undefined;
    this.loading = true;
    this.ticketService.searchOrders(orderId, userName, status, from, to).subscribe({
      next: (response: MyOrderDetails[]) => {
        this.orderDetails = (response || []).map(order => ({ ...order, newStatus: order.orderStatus }));
        this.loading = false;
        this.snackBar.open('Search complete.', 'Close', { duration: 2000 });
      },
      error: (err) => {
        console.error('Error searching orders:', err);
        this.snackBar.open('Search failed. Please try again.', 'Close', { duration: 4000 });
        this.loading = false;
      }
    });
  }

  updateOrderStatus(order: MyOrderDetails, status: string): void {
    if (!status || !order?.orderId) {
      this.snackBar.open('Please select a valid status.', 'Close', { duration: 3000 });
      return;
    }
    this.ticketService.updateOrderStatus(order.orderId, status).subscribe({
      next: (updated) => {
        Object.assign(order, updated);
        order.newStatus = updated.orderStatus;
        this.snackBar.open(`Order #${order.orderId} updated to ${status}.`, 'Close', { duration: 3000 });
      },
      error: (err) => {
        console.error('Error updating order status:', err);
        this.snackBar.open('Failed to update status. Please try again.', 'Close', { duration: 4000 });
      }
    });
  }

  getSeatNumbers(order: MyOrderDetails): string {
    return order.seats?.map(seat => seat.seatNumber).join(', ') || '—';
  }

  ticketIsActive(order: MyOrderDetails): boolean {
    return order.ticketActive !== false;
  }

  primaryPaymentStatus(order: MyOrderDetails): string {
    const p = order.payments?.[0];
    return p?.paymentStatus ?? '—';
  }
}
