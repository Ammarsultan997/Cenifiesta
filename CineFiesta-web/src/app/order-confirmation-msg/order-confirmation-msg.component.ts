import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { TicketService } from '../ticket.service';
import { MyOrderDetails } from '../myorders.model';

@Component({
  selector: 'app-order-confirmation-msg',
  templateUrl: './order-confirmation-msg.component.html',
  styleUrls: ['./order-confirmation-msg.component.css']
})
export class OrderConfirmationMsgComponent implements OnInit {
  orderDetails: MyOrderDetails | null = null;
  loading = true;

  constructor(
    private router: Router,
    private ticketService: TicketService
  ) {}

  ngOnInit(): void {
    const orderId = history.state?.orderId;
    if (orderId != null) {
      this.ticketService.getMyOrderDetails().subscribe(
        (orders) => {
          this.orderDetails = orders.find((o: MyOrderDetails) => o.orderId === orderId) || null;
          this.loading = false;
        },
        () => { this.loading = false; }
      );
    } else {
      this.loading = false;
    }
  }

  getSeatNumbers(order: MyOrderDetails): string {
    if (!order.seats || order.seats.length === 0) return '—';
    return order.seats.map(s => s.seatNumber).join(', ');
  }
}
