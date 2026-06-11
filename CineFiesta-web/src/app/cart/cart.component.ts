// In cart.component.ts
import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { TicketService } from '../ticket.service';

@Component({
  selector: 'app-cart',
  templateUrl: './cart.component.html',
  styleUrls: ['./cart.component.css']
})
export class CartComponent implements OnInit {
  cartDetails: any[] = [];

  constructor(
    private ticketService: TicketService,
    private router: Router
  ) {}

  ngOnInit(): void {
    this.getCartDetails();
  }

  getCartDetails() {
    this.ticketService.getCartDetails().subscribe(
      (response: any[]) => {
        console.log('Cart Details:', response);
        this.cartDetails = response;
      },
      (error) => {
        console.error('Error fetching cart details:', error);
        alert('Failed to load cart details. Please try again.');
      }
    );
  }

  proceedToCheckout(cartId: number) {
    this.ticketService.proceedToCheckout(cartId).subscribe(
      (cartItem: any) => {
        if (!cartItem?.movieTicket?.ticketId) {
          alert('Invalid cart item. Please try again.');
          return;
        }
        const ticketId = cartItem.movieTicket.ticketId;
        this.router.navigate(['/seat-selection'], {
          queryParams: { 
            ticketId: ticketId, 
            fromCart: true,
            cartId: cartId // Pass cartId to track which item is being processed
          }
        }).catch(err => {
          console.error('Navigation error:', err);
          alert('Failed to navigate to seat selection. Please try again.');
        });
      },
      (error) => {
        console.error('Error proceeding to checkout:', error);
        const msg = error?.error?.message || 'Failed to proceed to checkout. Please try again.';
        alert(msg);
      }
    );
  }

  delete(cartId: number) {
    this.ticketService.deleteCartItem(cartId).subscribe(
      (resp) => {
        console.log('Delete response:', resp);
        this.getCartDetails();
      },
      (error) => {
        console.error('Error deleting cart item:', error);
        alert('Failed to delete cart item. Please try again.');
      }
    );
  }
}