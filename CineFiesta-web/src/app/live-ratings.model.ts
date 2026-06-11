/** Mirrors backend LiveRatingsDto (OMDb live scores when configured). */
export interface LiveRatings {
  available: boolean;
  source: string;
  message?: string;
  imdbRating?: number | null;
  rottenTomatoesCritics?: string | null;
  rottenTomatoesAudience?: string | null;
  metacriticScore?: number | null;
}
