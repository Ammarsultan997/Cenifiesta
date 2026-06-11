package com.simplilearn.capstone2.entity;

/**
 * Public booking rules mirrored from configuration so the UI stays in sync with the server.
 */
public class BookingPolicyDto {

	private int cancelBeforeShowtimeHours;
	private int pendingExpiryMinutes;

	public BookingPolicyDto() {
	}

	public BookingPolicyDto(int cancelBeforeShowtimeHours, int pendingExpiryMinutes) {
		this.cancelBeforeShowtimeHours = cancelBeforeShowtimeHours;
		this.pendingExpiryMinutes = pendingExpiryMinutes;
	}

	public int getCancelBeforeShowtimeHours() {
		return cancelBeforeShowtimeHours;
	}

	public void setCancelBeforeShowtimeHours(int cancelBeforeShowtimeHours) {
		this.cancelBeforeShowtimeHours = cancelBeforeShowtimeHours;
	}

	public int getPendingExpiryMinutes() {
		return pendingExpiryMinutes;
	}

	public void setPendingExpiryMinutes(int pendingExpiryMinutes) {
		this.pendingExpiryMinutes = pendingExpiryMinutes;
	}
}
