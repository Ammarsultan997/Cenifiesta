export interface FilmReviewDto {
  reviewId: number;
  filmId: number;
  userName: string;
  fullName: string;
  stars: number;
  comment: string;
  createdAt: string;
}

export interface FilmReviewsResponse {
  viewerAverageStars: number;
  viewerReviewCount: number;
  reviews: FilmReviewDto[];
}
