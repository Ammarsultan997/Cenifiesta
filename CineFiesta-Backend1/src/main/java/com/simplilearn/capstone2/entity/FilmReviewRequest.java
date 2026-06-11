package com.simplilearn.capstone2.entity;

/**
 * Body for POST /films/{id}/reviews
 */
public class FilmReviewRequest {

	private int stars;
	private String comment;

	public int getStars() {
		return stars;
	}

	public void setStars(int stars) {
		this.stars = stars;
	}

	public String getComment() {
		return comment;
	}

	public void setComment(String comment) {
		this.comment = comment;
	}
}
