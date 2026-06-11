import { Injectable } from '@angular/core';
import { ActivatedRouteSnapshot, Resolve, RouterStateSnapshot } from '@angular/router';
import { Observable, of } from 'rxjs';
import { map } from 'rxjs/operators';
import { ImageProcessingService } from './image-processing.service';
import { MovieTicket } from './movieticket.model';
import { TicketService } from './ticket.service';

@Injectable({
  providedIn: 'root'
})
export class TicketResolverService implements Resolve<MovieTicket> {
  constructor(
    private ticketService: TicketService,
    private imageProcessingService: ImageProcessingService
  ) {}

  resolve(route: ActivatedRouteSnapshot, state: RouterStateSnapshot): Observable<MovieTicket> {
    const id = route.paramMap.get("ticketId") || route.queryParamMap.get("ticketId");

    if (id) {
      return this.ticketService.GetTicketById(id).pipe(
        map(mt => this.imageProcessingService.createImages(mt))
      );
    } else {
      return of(this.getTicketDetails());
    }
  }

  getTicketDetails(): MovieTicket {
    return {
      movieName: "",
      genre: "",
      director: "",
      actors: "",
      language: "",
      description: "",
      actualPrice: 0,
      discountedPrice: 0,
      showTime: "",
      salle: { salleId: 0, salleName: "", totalSeats: 0, branch: undefined },
      moviePoster: []
    };
  }
}