package com.simplilearn.capstone2.controller;

import com.simplilearn.capstone2.entity.BookingPolicyDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookingPolicyController {

	@Value("${app.order.cancel-before-showtime-hours:2}")
	private int cancelBeforeShowtimeHours;

	@Value("${app.order.pending-expiry-minutes:5}")
	private int pendingExpiryMinutes;

	@GetMapping("/booking-policy")
	public BookingPolicyDto getBookingPolicy() {
		return new BookingPolicyDto(cancelBeforeShowtimeHours, pendingExpiryMinutes);
	}
}
