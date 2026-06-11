import { Component, Inject } from '@angular/core';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { TicketService } from '../ticket.service';

@Component({
  selector: 'app-show-movie-poster-dialog',
  templateUrl: './show-movie-poster-dialog.component.html',
  styleUrls: ['./show-movie-poster-dialog.component.css']
})
export class ShowMoviePosterDialogComponent {
  constructor(
    @Inject(MAT_DIALOG_DATA) public data: { images: any[] },
    private ticketService: TicketService,
    private dialogRef: MatDialogRef<ShowMoviePosterDialogComponent>
  ) {}

  close(): void {
    this.dialogRef.close();
  }

  getImageUrl(item: any): string | null {
    if (!item) return null;
    if (item.posterId != null) return this.ticketService.getPosterImageUrl(item.posterId);
    return item.url ?? null;
  }
}