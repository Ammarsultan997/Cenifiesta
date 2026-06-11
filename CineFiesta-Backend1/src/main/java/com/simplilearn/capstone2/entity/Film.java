package com.simplilearn.capstone2.entity;

import javax.persistence.*;
import java.util.Set;

@Entity
@Table(name = "film")
public class Film {

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	private int filmId;
	private String movieName;
	private String genre;
	private String director;
	private String actors;
	private String language;
	private String description;
	private String duration; // e.g. "2h 10m" or "2 hours 10 min"

	/** IMDb user rating 0–10 (public score), curated for demo — not live API. */
	private Double imdbRating;
	/** Rotten Tomatoes Tomatometer (critics), e.g. "94%". */
	private String rottenTomatoesCritics;
	/** Rotten Tomatoes audience score, e.g. "91%". */
	private String rottenTomatoesAudience;
	/** Metacritic metascore 0–100. */
	private Integer metacriticScore;

	@ManyToMany(fetch = FetchType.EAGER, cascade = CascadeType.ALL)
	@JoinTable(name = "film_posters",
			joinColumns = { @JoinColumn(name = "film_id") },
			inverseJoinColumns = { @JoinColumn(name = "poster_id") })
	private Set<Posters> moviePoster;

	public Film() {}

	public Film(String movieName, String genre, String director, String actors, String language, String description, String duration) {
		this.movieName = movieName;
		this.genre = genre;
		this.director = director;
		this.actors = actors;
		this.language = language;
		this.description = description;
		this.duration = duration;
	}

	public int getFilmId() { return filmId; }
	public void setFilmId(int filmId) { this.filmId = filmId; }
	public String getMovieName() { return movieName; }
	public void setMovieName(String movieName) { this.movieName = movieName; }
	public String getGenre() { return genre; }
	public void setGenre(String genre) { this.genre = genre; }
	public String getDirector() { return director; }
	public void setDirector(String director) { this.director = director; }
	public String getActors() { return actors; }
	public void setActors(String actors) { this.actors = actors; }
	public String getLanguage() { return language; }
	public void setLanguage(String language) { this.language = language; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public String getDuration() { return duration; }
	public void setDuration(String duration) { this.duration = duration; }
	public Double getImdbRating() { return imdbRating; }
	public void setImdbRating(Double imdbRating) { this.imdbRating = imdbRating; }
	public String getRottenTomatoesCritics() { return rottenTomatoesCritics; }
	public void setRottenTomatoesCritics(String rottenTomatoesCritics) { this.rottenTomatoesCritics = rottenTomatoesCritics; }
	public String getRottenTomatoesAudience() { return rottenTomatoesAudience; }
	public void setRottenTomatoesAudience(String rottenTomatoesAudience) { this.rottenTomatoesAudience = rottenTomatoesAudience; }
	public Integer getMetacriticScore() { return metacriticScore; }
	public void setMetacriticScore(Integer metacriticScore) { this.metacriticScore = metacriticScore; }
	public Set<Posters> getMoviePoster() { return moviePoster; }
	public void setMoviePoster(Set<Posters> moviePoster) { this.moviePoster = moviePoster; }
}
