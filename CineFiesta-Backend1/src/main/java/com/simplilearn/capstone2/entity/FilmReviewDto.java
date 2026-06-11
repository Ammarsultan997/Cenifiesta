package com.simplilearn.capstone2.entity;

import java.time.LocalDateTime;

public class FilmReviewDto {

	private Integer reviewId;
	private int filmId;
	private String userName;
	private String fullName;
	private int stars;
	private String comment;
	private LocalDateTime createdAt;

	public FilmReviewDto() {
	}

	public FilmReviewDto(Integer reviewId, int filmId, String userName, String fullName, int stars, String comment,
			LocalDateTime createdAt) {
		this.reviewId = reviewId;
		this.filmId = filmId;
		this.userName = userName;
		this.fullName = fullName;
		this.stars = stars;
		this.comment = comment;
		this.createdAt = createdAt;
	}

	public Integer getReviewId() {
		return reviewId;
	}

	public void setReviewId(Integer reviewId) {
		this.reviewId = reviewId;
	}

	public int getFilmId() {
		return filmId;
	}

	public void setFilmId(int filmId) {
		this.filmId = filmId;
	}

	public String getUserName() {
		return userName;
	}

	public void setUserName(String userName) {
		this.userName = userName;
	}

	public String getFullName() {
		return fullName;
	}

	public void setFullName(String fullName) {
		this.fullName = fullName;
	}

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

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}
}
