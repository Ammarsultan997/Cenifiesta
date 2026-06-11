package com.simplilearn.capstone2.entity;

import java.util.ArrayList;
import java.util.List;

public class FilmReviewsResponse {

	private double viewerAverageStars;
	private long viewerReviewCount;
	private List<FilmReviewDto> reviews = new ArrayList<>();

	public FilmReviewsResponse() {
	}

	public FilmReviewsResponse(double viewerAverageStars, long viewerReviewCount, List<FilmReviewDto> reviews) {
		this.viewerAverageStars = viewerAverageStars;
		this.viewerReviewCount = viewerReviewCount;
		this.reviews = reviews != null ? reviews : new ArrayList<>();
	}

	public double getViewerAverageStars() {
		return viewerAverageStars;
	}

	public void setViewerAverageStars(double viewerAverageStars) {
		this.viewerAverageStars = viewerAverageStars;
	}

	public long getViewerReviewCount() {
		return viewerReviewCount;
	}

	public void setViewerReviewCount(long viewerReviewCount) {
		this.viewerReviewCount = viewerReviewCount;
	}

	public List<FilmReviewDto> getReviews() {
		return reviews;
	}

	public void setReviews(List<FilmReviewDto> reviews) {
		this.reviews = reviews;
	}
}
