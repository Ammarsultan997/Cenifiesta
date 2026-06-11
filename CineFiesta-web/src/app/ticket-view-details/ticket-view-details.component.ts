import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { map } from 'rxjs/operators';
import { ImageProcessingService } from '../image-processing.service';
import { MovieTicket } from '../movieticket.model';
import { TicketService } from '../ticket.service';

@Component({
  selector: 'app-ticket-view-details',
  templateUrl: './ticket-view-details.component.html',
  styleUrls: ['./ticket-view-details.component.css']
})
export class TicketViewDetailsComponent implements OnInit {
  selectedPosterIndex = 0;
  movieTicket: MovieTicket | undefined;

  constructor(
    private activatedRoute: ActivatedRoute,
    private router: Router,
    private ticketService: TicketService,
    private imageProcessing: ImageProcessingService
  ) {}

  ngOnInit(): void {
    this.movieTicket = this.activatedRoute.snapshot.data['movieTicket'];
    console.log(this.movieTicket);
  }

  changeIndex(index: number) {
    this.selectedPosterIndex = index;
  }

  // ticket-view-details.component.ts
selectSeats(ticketId: number | undefined) {
  if (ticketId) {
      this.router.navigate(['/seat-selection'], {
          queryParams: { ticketId: ticketId }
      });
  }
}

  addToCart(ticketId: number | undefined) {
    if (ticketId) {
      this.ticketService.addToCart(ticketId).subscribe(
        (response) => console.log(response),
        (error) => console.log(error)
      );
    }
  }
}