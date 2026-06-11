package com.simplilearn.capstone2.entity;

import java.util.List;

public class BulkShowtimeRequest {
	private int filmId;
	private int salleId;
	private double actualPrice;
	private double discountedPrice;
	private List<String> showTimes; // ISO date-time strings

	public int getFilmId() { return filmId; }
	public void setFilmId(int filmId) { this.filmId = filmId; }
	public int getSalleId() { return salleId; }
	public void setSalleId(int salleId) { this.salleId = salleId; }
	public double getActualPrice() { return actualPrice; }
	public void setActualPrice(double actualPrice) { this.actualPrice = actualPrice; }
	public double getDiscountedPrice() { return discountedPrice; }
	public void setDiscountedPrice(double discountedPrice) { this.discountedPrice = discountedPrice; }
	public List<String> getShowTimes() { return showTimes; }
	public void setShowTimes(List<String> showTimes) { this.showTimes = showTimes; }
}
