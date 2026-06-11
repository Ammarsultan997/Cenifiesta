package com.simplilearn.capstone2.entity;

/**
 * Live scores from OMDb (when configured). Audience score may be absent from OMDb.
 */
public class LiveRatingsDto {

	private boolean available;
	private String source;
	private String message;
	private Double imdbRating;
	private String rottenTomatoesCritics;
	private String rottenTomatoesAudience;
	private Integer metacriticScore;

	public static LiveRatingsDto disabled(String message) {
		LiveRatingsDto d = new LiveRatingsDto();
		d.available = false;
		d.source = "none";
		d.message = message;
		return d;
	}

	public static LiveRatingsDto ok(String source, Double imdb, String rtCritics, String rtAudience, Integer mc) {
		LiveRatingsDto d = new LiveRatingsDto();
		d.available = true;
		d.source = source;
		d.imdbRating = imdb;
		d.rottenTomatoesCritics = rtCritics;
		d.rottenTomatoesAudience = rtAudience;
		d.metacriticScore = mc;
		return d;
	}

	public boolean isAvailable() {
		return available;
	}

	public void setAvailable(boolean available) {
		this.available = available;
	}

	public String getSource() {
		return source;
	}

	public void setSource(String source) {
		this.source = source;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public Double getImdbRating() {
		return imdbRating;
	}

	public void setImdbRating(Double imdbRating) {
		this.imdbRating = imdbRating;
	}

	public String getRottenTomatoesCritics() {
		return rottenTomatoesCritics;
	}

	public void setRottenTomatoesCritics(String rottenTomatoesCritics) {
		this.rottenTomatoesCritics = rottenTomatoesCritics;
	}

	public String getRottenTomatoesAudience() {
		return rottenTomatoesAudience;
	}

	public void setRottenTomatoesAudience(String rottenTomatoesAudience) {
		this.rottenTomatoesAudience = rottenTomatoesAudience;
	}

	public Integer getMetacriticScore() {
		return metacriticScore;
	}

	public void setMetacriticScore(Integer metacriticScore) {
		this.metacriticScore = metacriticScore;
	}
}
