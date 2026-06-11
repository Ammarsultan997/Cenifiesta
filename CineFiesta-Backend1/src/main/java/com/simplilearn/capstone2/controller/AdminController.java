package com.simplilearn.capstone2.controller;

import com.simplilearn.capstone2.security.SecurityRoles;
import com.simplilearn.capstone2.service.AdminDashboardService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/dashboard")
@PreAuthorize(SecurityRoles.IS_STAFF)
public class AdminController {

	@Autowired
	private AdminDashboardService adminDashboardService;

	@GetMapping("/stats")
	public Map<String, Object> getStats() {
		return adminDashboardService.getStats();
	}

	@GetMapping("/orders-by-status")
	public Map<String, Long> getOrdersByStatus() {
		return adminDashboardService.getOrdersByStatus();
	}

	@GetMapping("/movie-performance")
	public List<Map<String, Object>> getMoviePerformance() {
		return adminDashboardService.getMoviePerformance();
	}

	@GetMapping("/salle-performance")
	public List<Map<String, Object>> getSallePerformance(@RequestParam(required = false) String date) {
		LocalDate forDate = (date != null && !date.isEmpty()) ? LocalDate.parse(date) : LocalDate.now();
		return adminDashboardService.getSallePerformance(forDate);
	}

	@GetMapping("/revenue-by-period")
	public Map<String, Object> getRevenueByPeriod(@RequestParam String from, @RequestParam String to) {
		LocalDate fromDate = LocalDate.parse(from);
		LocalDate toDate = LocalDate.parse(to);
		double revenue = adminDashboardService.getRevenueByPeriod(fromDate, toDate);
		return Map.of("revenue", revenue, "from", from, "to", to);
	}

	@GetMapping("/review-insights")
	public Map<String, Object> getReviewInsights() {
		return adminDashboardService.getSubscriberReviewInsights();
	}
}
