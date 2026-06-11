import { Injectable } from '@angular/core';
import { DomSanitizer } from '@angular/platform-browser';
import { MovieTicket } from './movieticket.model';

@Injectable({
  providedIn: 'root'
})
export class ImageProcessingService {
  constructor(private sanitizer: DomSanitizer) {}

  public createFilmImages(film: any) {
    const moviePoster: any[] = film.moviePoster || [];
    const result: any[] = [];
    for (let i = 0; i < moviePoster.length; i++) {
      const imageFileData = moviePoster[i];
      if (imageFileData?.pic && imageFileData?.type) {
        try {
          const imageBlob = this.dataURItoBlob(imageFileData.pic, imageFileData.type);
          const imageFile = new File([imageBlob], imageFileData.name || 'poster', { type: imageFileData.type });
          result.push({
            file: imageFile,
            url: this.sanitizer.bypassSecurityTrustUrl(window.URL.createObjectURL(imageFile))
          });
        } catch (_) { }
      } else if (imageFileData?.posterId != null) {
        result.push({ posterId: imageFileData.posterId });
      }
    }
    film.moviePoster = result;
    return film;
  }

  public createImages(ticket: MovieTicket) {
    const moviePoster: any[] = ticket.moviePoster || [];
    const result: any[] = [];

    for (let i = 0; i < moviePoster.length; i++) {
      const imageFileData = moviePoster[i];
      if (imageFileData?.pic && imageFileData?.type) {
        try {
          const imageBlob = this.dataURItoBlob(imageFileData.pic, imageFileData.type);
          const imageFile = new File([imageBlob], imageFileData.name || 'poster', { type: imageFileData.type });
          result.push({
            file: imageFile,
            url: this.sanitizer.bypassSecurityTrustUrl(window.URL.createObjectURL(imageFile))
          });
        } catch (_) { }
      } else if (imageFileData?.posterId != null) {
        result.push({ posterId: imageFileData.posterId });
      }
    }

    ticket.moviePoster = result;
    return ticket;
  }

  public dataURItoBlob(pic: string, type: string) {
    const byteString = window.atob(pic);
    const arrayBuffer = new ArrayBuffer(byteString.length);
    const int8Array = new Uint8Array(arrayBuffer);

    for (let i = 0; i < byteString.length; i++) {
      int8Array[i] = byteString.charCodeAt(i);
    }

    return new Blob([int8Array], { type: type });
  }
}