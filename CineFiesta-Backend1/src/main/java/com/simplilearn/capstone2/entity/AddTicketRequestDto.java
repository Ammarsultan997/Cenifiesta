package com.simplilearn.capstone2.entity;

/**
 * Request for adding one showtime with a new film (creates Film + one MovieTickets).
 * Used by POST /movieticket/add when creating a new film and one showtime.
 */
public class AddTicketRequestDto {
	private String movieName;
	private String genre;
	private String director;
	private String actors;
	private String language;
	private String description;
	private String duration; // e.g. "2h 10m" or "2 hours 10 min"
	private double actualPrice;
	private double discountedPrice;
	private String showTime; // ISO date-time
	private int salleId;
	private SalleRef salle; // optional: frontend may send salle: { salleId }

	public static class SalleRef {
		private int salleId;
		public int getSalleId() { return salleId; }
		public void setSalleId(int salleId) { this.salleId = salleId; }
	}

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
	public double getActualPrice() { return actualPrice; }
	public void setActualPrice(double actualPrice) { this.actualPrice = actualPrice; }
	public double getDiscountedPrice() { return discountedPrice; }
	public void setDiscountedPrice(double discountedPrice) { this.discountedPrice = discountedPrice; }
	public String getShowTime() { return showTime; }
	public void setShowTime(String showTime) { this.showTime = showTime; }
	public int getSalleId() {
		if (salleId != 0) return salleId;
		return salle != null ? salle.getSalleId() : 0;
	}
	public void setSalleId(int salleId) { this.salleId = salleId; }
	public SalleRef getSalle() { return salle; }
	public void setSalle(SalleRef salle) { this.salle = salle; }
}
