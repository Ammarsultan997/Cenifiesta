package com.simplilearn.capstone2.entity;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "film_review")
public class FilmReview {

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	private Integer reviewId;

	@ManyToOne(optional = false, fetch = FetchType.LAZY)
	@JoinColumn(name = "film_id", nullable = false)
	private Film film;

	@ManyToOne(optional = false, fetch = FetchType.LAZY)
	@JoinColumn(name = "user_name", nullable = false)
	private User user;

	@Column(nullable = false)
	private int stars;

	@Column(nullable = false, length = 2000)
	private String comment;

	@Column(nullable = false)
	private LocalDateTime createdAt;

	public FilmReview() {
	}

	public FilmReview(Film film, User user, int stars, String comment, LocalDateTime createdAt) {
		this.film = film;
		this.user = user;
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

	public Film getFilm() {
		return film;
	}

	public void setFilm(Film film) {
		this.film = film;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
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
