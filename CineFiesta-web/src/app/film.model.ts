import { FileHandle } from './file-handle.model';

export interface Film {
  filmId?: number;
  movieName: string;
  genre?: string;
  director?: string;
  actors?: string;
  language?: string;
  description?: string;
  duration?: string; // e.g. "2h 10m"
  moviePoster?: FileHandle[];
  /** Curated demo values (not live third-party APIs). */
  imdbRating?: number;
  rottenTomatoesCritics?: string;
  rottenTomatoesAudience?: string;
  metacriticScore?: number;
}
