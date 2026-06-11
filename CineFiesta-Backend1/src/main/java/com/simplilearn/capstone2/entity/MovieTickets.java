package com.simplilearn.capstone2.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import javax.persistence.*;
import java.time.LocalDateTime;
import java.util.Set;

@Entity
@Table(name = "movie_tickets")
public class MovieTickets {

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	private int ticketId;
	private double actualPrice;
	private double discountedPrice;
	private LocalDateTime showTime;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "film_id")
	@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
	private Film film;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "salle_id")
	private Salle salle;

	public MovieTickets() {}

	public MovieTickets(int ticketId, double actualPrice, double discountedPrice,
						LocalDateTime showTime, Film film, Salle salle) {
		this.ticketId = ticketId;
		this.actualPrice = actualPrice;
		this.discountedPrice = discountedPrice;
		this.showTime = showTime;
		this.film = film;
		this.salle = salle;
	}

	public int getTicketId() { return ticketId; }
	public void setTicketId(int ticketId) { this.ticketId = ticketId; }
	public double getActualPrice() { return actualPrice; }
	public void setActualPrice(double actualPrice) { this.actualPrice = actualPrice; }
	public double getDiscountedPrice() { return discountedPrice; }
	public void setDiscountedPrice(double discountedPrice) { this.discountedPrice = discountedPrice; }
	public LocalDateTime getShowTime() { return showTime; }
	public void setShowTime(LocalDateTime showTime) { this.showTime = showTime; }
	public Film getFilm() { return film; }
	public void setFilm(Film film) { this.film = film; }
	public Salle getSalle() { return salle; }
	public void setSalle(Salle salle) { this.salle = salle; }

	/** For API compatibility: links showtime rows to film detail & reviews. */
	public Integer getFilmId() {
		return film != null ? film.getFilmId() : null;
	}

	/** For API compatibility: frontend expects movieName on ticket. */
	public String getMovieName() {
		return film != null ? film.getMovieName() : null;
	}

	/** For API compatibility: frontend expects moviePoster on ticket. */
	public Set<Posters> getMoviePoster() {
		return film != null ? film.getMoviePoster() : null;
	}

	/** For API compatibility: film detail view expects these on ticket. */
	public String getDescription() {
		return film != null ? film.getDescription() : null;
	}
	public String getGenre() {
		return film != null ? film.getGenre() : null;
	}
	public String getDirector() {
		return film != null ? film.getDirector() : null;
	}
	public String getActors() {
		return film != null ? film.getActors() : null;
	}
	public String getLanguage() {
		return film != null ? film.getLanguage() : null;
	}

	/** For API compatibility: film runtime (e.g. "2h 10m"). */
	public String getDuration() {
		return film != null ? film.getDuration() : null;
	}
}
